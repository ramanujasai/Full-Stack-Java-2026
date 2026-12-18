package com.sample.controllers;

import com.sample.dto.PagedResponse;
import com.sample.dto.ResourceDto;
import com.sample.dto.VariantDto;
import com.sample.entity.Role;
import com.sample.entity.User;
import com.sample.exception.ApiException;
import com.sample.exception.GlobalExceptionHandler;
import com.sample.service.BookmarkService;
import com.sample.service.CurrentUserService;
import com.sample.service.ResourceService;
import com.sample.service.ReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ResourceControllerTest {

    @Mock
    private ResourceService resourceService;
    @Mock
    private ReviewService reviewService;
    @Mock
    private BookmarkService bookmarkService;
    @Mock
    private CurrentUserService currentUserService;

    private MockMvc mockMvc;
    private User contributor;
    private User reviewer;

    @BeforeEach
    void setUp() {
        ResourceController controller = new ResourceController(
                resourceService, reviewService, bookmarkService, currentUserService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        contributor = User.builder().id(1).name("Arjun").email("c@openpath.edu").role(Role.CONTRIBUTOR).build();
        reviewer = User.builder().id(2).name("Maya").email("r@openpath.edu").role(Role.REVIEWER).build();
    }

    @Test
    void postResourceAcceptsSnakeCaseVariantsPayloadAndReturns201() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(contributor);
        ResourceDto response = ResourceDto.builder()
                .id(10L)
                .title("Multi-lang Spring")
                .topic("Spring")
                .level("BEGINNER")
                .lowBandwidth(true)
                .status("PENDING_REVIEW")
                .availableLanguages(List.of("te", "hi"))
                .variants(List.of(
                        VariantDto.builder().id(1L).languageCode("te").url("https://a.org/te").fileSizeMb(2.0).format("PDF").lowBandwidth(true).build(),
                        VariantDto.builder().id(2L).languageCode("hi").url("https://a.org/hi").fileSizeMb(15.0).format("VIDEO").lowBandwidth(false).build()
                ))
                .build();
        when(resourceService.createResource(eq(contributor), any())).thenReturn(response);

        String body = """
                {
                  "title": "Multi-lang Spring",
                  "topic": "Spring",
                  "level": "BEGINNER",
                  "low_bandwidth": true,
                  "variants": [
                    { "language_code": "te", "url": "https://a.org/te", "file_size_mb": 2.0, "format": "PDF" },
                    { "language_code": "hi", "url": "https://a.org/hi", "file_size_mb": 15.0, "format": "VIDEO" }
                  ]
                }
                """;

        mockMvc.perform(post("/api/resources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.variants.length()").value(2));
    }

    @Test
    void postResourceMissingLanguageCodeReturns400() throws Exception {
        String invalidBody = """
                {
                  "title": "Missing Lang",
                  "topic": "Spring",
                  "level": "BEGINNER",
                  "variants": [
                    { "url": "https://a.org/te", "file_size_mb": 2.0, "format": "PDF" }
                  ]
                }
                """;

        mockMvc.perform(post("/api/resources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getResourcesReturnsPagedResponseWithMetadata() throws Exception {
        when(currentUserService.getOptionalCurrentUser()).thenReturn(Optional.empty());
        ResourceDto item = ResourceDto.builder()
                .id(1L)
                .title("React")
                .topic("Frontend")
                .level("BEGINNER")
                .lowBandwidth(true)
                .availableLanguages(List.of("en", "te"))
                .variants(List.of(VariantDto.builder().id(5L).languageCode("te").url("https://react.dev/te").fileSizeMb(1.0).format("TEXT").lowBandwidth(true).build()))
                .build();
        PagedResponse<ResourceDto> paged = PagedResponse.<ResourceDto>builder()
                .content(List.of(item))
                .totalElements(1)
                .totalPages(1)
                .currentPage(0)
                .number(0)
                .size(20)
                .first(true)
                .last(true)
                .build();
        when(resourceService.searchResources(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), eq(0), eq(20), any()))
                .thenReturn(paged);

        mockMvc.perform(get("/api/resources?language=te&lowBandwidth=true&page=0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.currentPage").value(0))
                .andExpect(jsonPath("$.content[0].variants[0].languageCode").value("te"));
    }

    @Test
    void getResourceByIdReturns404WhenMissing() throws Exception {
        when(currentUserService.getOptionalCurrentUser()).thenReturn(Optional.empty());
        when(resourceService.getResourceById(eq(999L), any()))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Learning resource not found."));

        mockMvc.perform(get("/api/resources/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void patchReviewApprovesEntireResource() throws Exception {
        when(currentUserService.getCurrentUser()).thenReturn(reviewer);
        ResourceDto approved = ResourceDto.builder()
                .id(10L)
                .status("APPROVED")
                .accessibilityVerified(true)
                .variants(List.of(
                        VariantDto.builder().languageCode("te").build(),
                        VariantDto.builder().languageCode("hi").build()
                ))
                .build();
        when(reviewService.submitReview(eq(reviewer), eq(10L), any())).thenReturn(approved);

        String reviewBody = """
                {
                  "decision": "APPROVED",
                  "checklist": {
                    "captionsOrTranscript": true,
                    "keyboardNavigation": true,
                    "altText": true,
                    "readableContrast": true,
                    "accessibleFormat": true
                  },
                  "comments": "Verified"
                }
                """;

        mockMvc.perform(patch("/api/resources/10/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.variants.length()").value(2));
    }
}
