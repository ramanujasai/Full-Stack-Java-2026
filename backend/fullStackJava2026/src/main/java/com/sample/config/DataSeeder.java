package com.sample.config;

import com.sample.entity.*;
import com.sample.repos.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final LearningResourceRepository resourceRepository;
    private final LearningPathRepository pathRepository;
    private final AccessibilityReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;
    private final String reviewerPassword;
    private final String contributorPassword;
    private final String learnerPassword;

    public DataSeeder(UserRepository userRepository,
                      LearningResourceRepository resourceRepository,
                      LearningPathRepository pathRepository,
                      AccessibilityReviewRepository reviewRepository,
                      PasswordEncoder passwordEncoder,
                      @Value("${app.seed.admin-password:}") String adminPassword,
                      @Value("${app.seed.reviewer-password:}") String reviewerPassword,
                      @Value("${app.seed.contributor-password:}") String contributorPassword,
                      @Value("${app.seed.learner-password:}") String learnerPassword) {
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
        this.pathRepository = pathRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.reviewerPassword = reviewerPassword;
        this.contributorPassword = contributorPassword;
        this.learnerPassword = learnerPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        if (adminPassword == null || adminPassword.length() < 12
                || reviewerPassword == null || reviewerPassword.length() < 12
                || contributorPassword == null || contributorPassword.length() < 12
                || learnerPassword == null || learnerPassword.length() < 12) {
            throw new IllegalStateException("All APP_SEED_*_PASSWORD values must be set to at least 12 characters when APP_SEED_ENABLED=true.");
        }

        User admin = userRepository.save(User.builder()
                .name("OpenPath Admin")
                .email("admin@openpath.edu")
                .password(passwordEncoder.encode(adminPassword))
                .role(Role.ADMIN)
                .preferredLanguage("en")
                .active(true)
                .build());

        User reviewer = userRepository.save(User.builder()
                .name("Maya Accessibility")
                .email("reviewer@openpath.edu")
                .password(passwordEncoder.encode(reviewerPassword))
                .role(Role.REVIEWER)
                .preferredLanguage("en")
                .active(true)
                .build());

        User contributor = userRepository.save(User.builder()
                .name("Arjun Contributor")
                .email("contributor@openpath.edu")
                .password(passwordEncoder.encode(contributorPassword))
                .role(Role.CONTRIBUTOR)
                .preferredLanguage("en")
                .active(true)
                .build());

        userRepository.save(User.builder()
                .name("Priya Learner")
                .email("learner@openpath.edu")
                .password(passwordEncoder.encode(learnerPassword))
                .role(Role.LEARNER)
                .preferredLanguage("en")
                .active(true)
                .build());

        AccessibilityChecklist fullChecklist = AccessibilityChecklist.builder()
                .captionsOrTranscript(true)
                .keyboardNavigation(true)
                .altText(true)
                .readableContrast(true)
                .accessibleFormat(true)
                .build();

        LearningResource r1 = resourceRepository.save(LearningResource.builder()
                .title("Spring Boot REST API Foundations")
                .topic("Spring Boot")
                .description("Step-by-step guide to building clean REST controllers, DTOs, and validation with Spring Boot.")
                .language("en")
                .level(ResourceLevel.BEGINNER)
                .format(ResourceFormat.ARTICLE)
                .durationMinutes(25)
                .url("https://spring.io/guides/gs/rest-service")
                .fileSizeMb(0.4)
                .lowBandwidth(true)
                .status(ResourceStatus.APPROVED)
                .accessibilityVerified(true)
                .selfReportedChecklist(fullChecklist)
                .viewCount(42)
                .createdBy(contributor)
                .build());

        LearningResource r2 = resourceRepository.save(LearningResource.builder()
                .title("React State & Effects Explained")
                .topic("React")
                .description("Interactive official React documentation covering state, effects, and accessible component design.")
                .language("en")
                .level(ResourceLevel.BEGINNER)
                .format(ResourceFormat.INTERACTIVE)
                .durationMinutes(35)
                .url("https://react.dev/learn/managing-state")
                .fileSizeMb(1.2)
                .lowBandwidth(true)
                .status(ResourceStatus.APPROVED)
                .accessibilityVerified(true)
                .selfReportedChecklist(fullChecklist)
                .viewCount(38)
                .createdBy(contributor)
                .build());

        LearningResource r3 = resourceRepository.save(LearningResource.builder()
                .title("Spring Security & JWT Architecture")
                .topic("Security")
                .description("Understand stateless JWT authentication, role-based authorization, and password hashing in Spring Security.")
                .language("en")
                .level(ResourceLevel.INTERMEDIATE)
                .format(ResourceFormat.ARTICLE)
                .durationMinutes(30)
                .url("https://spring.io/projects/spring-security")
                .fileSizeMb(0.6)
                .lowBandwidth(true)
                .status(ResourceStatus.APPROVED)
                .accessibilityVerified(true)
                .selfReportedChecklist(fullChecklist)
                .viewCount(27)
                .createdBy(contributor)
                .build());

        LearningResource r4 = resourceRepository.save(LearningResource.builder()
                .title("Web Accessibility Basics (MDN)")
                .topic("Accessibility")
                .description("Practical techniques for keyboard navigation, ARIA semantics, and screen-reader friendly interfaces.")
                .language("en")
                .level(ResourceLevel.BEGINNER)
                .format(ResourceFormat.TEXT)
                .durationMinutes(20)
                .url("https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Accessibility")
                .fileSizeMb(0.3)
                .lowBandwidth(true)
                .status(ResourceStatus.APPROVED)
                .accessibilityVerified(true)
                .selfReportedChecklist(fullChecklist)
                .viewCount(54)
                .createdBy(contributor)
                .build());

        resourceRepository.save(LearningResource.builder()
                .title("MySQL Indexing for Beginners")
                .topic("Databases")
                .description("Lightweight notes on relational schemas, foreign keys, and query performance.")
                .language("hi")
                .level(ResourceLevel.BEGINNER)
                .format(ResourceFormat.PDF)
                .durationMinutes(18)
                .url("https://dev.mysql.com/doc/")
                .fileSizeMb(0.8)
                .lowBandwidth(true)
                .status(ResourceStatus.SUBMITTED)
                .accessibilityVerified(false)
                .selfReportedChecklist(AccessibilityChecklist.builder()
                        .captionsOrTranscript(false)
                        .keyboardNavigation(true)
                        .altText(true)
                        .readableContrast(true)
                        .accessibleFormat(true)
                        .build())
                .createdBy(contributor)
                .build());

        for (LearningResource approved : List.of(r1, r2, r3, r4)) {
            reviewRepository.save(AccessibilityReview.builder()
                    .resource(approved)
                    .reviewer(reviewer)
                    .decision(ReviewDecision.APPROVED)
                    .verifiedChecklist(fullChecklist)
                    .comments("Verified captions/text alternatives, keyboard navigation, and contrast.")
                    .build());
        }

        LearningPath starterPath = LearningPath.builder()
                .title("Full-Stack Accessible Web Foundations")
                .description("Start with web accessibility, build Spring Boot REST APIs, secure them with JWT, and connect a React UI.")
                .topic("Full-Stack")
                .language("en")
                .level(ResourceLevel.BEGINNER)
                .status(PathStatus.PUBLISHED)
                .creator(admin)
                .build();

        starterPath.getItems().add(PathItem.builder()
                .learningPath(starterPath).resource(r4).sequenceNo(1).build());
        starterPath.getItems().add(PathItem.builder()
                .learningPath(starterPath).resource(r1).sequenceNo(2).prerequisiteSequenceNo(1).build());
        starterPath.getItems().add(PathItem.builder()
                .learningPath(starterPath).resource(r3).sequenceNo(3).prerequisiteSequenceNo(2).build());
        starterPath.getItems().add(PathItem.builder()
                .learningPath(starterPath).resource(r2).sequenceNo(4).prerequisiteSequenceNo(3).build());

        pathRepository.save(starterPath);
    }
}
