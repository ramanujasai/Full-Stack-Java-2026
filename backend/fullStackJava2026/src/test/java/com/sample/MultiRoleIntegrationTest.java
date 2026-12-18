package com.sample;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sample.entity.*;
import com.sample.repos.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class MultiRoleIntegrationTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private LearningResourceRepository resourceRepository;
    @Autowired
    private LearningPathRepository pathRepository;
    @Autowired
    private BookmarkRepository bookmarkRepository;
    @Autowired
    private EnrollmentRepository enrollmentRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    private User admin;
    private User learner;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        admin = userRepository.save(User.builder()
                .name("Test Admin")
                .email("test-admin-mr@openpath.edu")
                .password(passwordEncoder.encode("Admin@123"))
                .role("ADMIN")
                .active(true)
                .build());

        learner = userRepository.save(User.builder()
                .name("Test Learner")
                .email("test-learner-mr@openpath.edu")
                .password(passwordEncoder.encode("Learner@123"))
                .role("LEARNER")
                .active(true)
                .build());

        LearningResource approvedResource = resourceRepository.findByStatus(ResourceStatus.APPROVED).stream()
                .findFirst()
                .orElseGet(() -> {
                    LearningResource r = LearningResource.builder()
                            .title("MR Approved Resource")
                            .topic("Testing")
                            .level(ResourceLevel.BEGINNER)
                            .durationMinutes(15)
                            .status(ResourceStatus.APPROVED)
                            .accessibilityVerified(true)
                            .createdBy(admin)
                            .build();
                    r.addVariant(ResourceLanguageVariant.builder()
                            .languageCode("en")
                            .url("https://example.org/mr")
                            .fileSizeMb(1.0)
                            .format(ResourceFormat.TEXT)
                            .lowBandwidth(true)
                            .build());
                    return resourceRepository.save(r);
                });

        bookmarkRepository.save(Bookmark.builder()
                .user(learner)
                .resource(approvedResource)
                .build());

        LearningPath path = pathRepository.findAll().stream().findFirst().orElseGet(() ->
                pathRepository.save(LearningPath.builder()
                        .title("MR Path")
                        .description("Path")
                        .topic("Testing")
                        .language("en")
                        .level(ResourceLevel.BEGINNER)
                        .status(PathStatus.PUBLISHED)
                        .creator(admin)
                        .build()));

        enrollmentRepository.save(Enrollment.builder()
                .user(learner)
                .learningPath(path)
                .status(EnrollmentStatus.ENROLLED)
                .build());
    }

    @Test
    void promoteLearnerToLearnerAndContributorPreservesDataAndUnlocksContributorEndpointsOnRelogin() throws Exception {
        String learnerTokenBefore = loginAndGetToken("test-learner-mr@openpath.edu", "Learner@123");
        String adminToken = loginAndGetToken("test-admin-mr@openpath.edu", "Admin@123");

        // Before promotion: LEARNER gets 403 on contributor endpoint
        mockMvc.perform(get("/api/resources/mine")
                        .header("Authorization", "Bearer " + learnerTokenBefore))
                .andExpect(status().isForbidden());

        // Reject empty roles array and invalid enum role
        mockMvc.perform(patch("/api/admin/users/" + learner.getId() + "/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/admin/users/" + learner.getId() + "/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"LEARNER\",\"UNKNOWN_ROLE\"]}"))
                .andExpect(status().isBadRequest());

        // Admin promotes LEARNER to LEARNER + CONTRIBUTOR
        mockMvc.perform(patch("/api/admin/users/" + learner.getId() + "/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"LEARNER\",\"CONTRIBUTOR\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("LEARNER,CONTRIBUTOR"));

        // Bookmarks & enrollments persist unchanged
        assertEquals(1, bookmarkRepository.findByUserIdOrderByCreatedAtDesc(learner.getId()).size());
        assertEquals(1, enrollmentRepository.findByUserIdOrderByEnrolledAtDesc(learner.getId()).size());

        // User logs in again -> fresh JWT & updated roles
        MvcResult reloginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test-learner-mr@openpath.edu\",\"password\":\"Learner@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("LEARNER,CONTRIBUTOR"))
                .andReturn();

        JsonNode reloginJson = objectMapper.readTree(reloginRes.getResponse().getContentAsString());
        String learnerTokenAfter = reloginJson.get("token").asText();

        // With new token, contributor endpoint returns 200 OK (no 403), and learner endpoints keep returning data
        mockMvc.perform(get("/api/resources/mine")
                        .header("Authorization", "Bearer " + learnerTokenAfter))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/bookmarks/me")
                        .header("Authorization", "Bearer " + learnerTokenAfter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/enrollments/me")
                        .header("Authorization", "Bearer " + learnerTokenAfter))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
}
