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
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final LearningResourceRepository resourceRepository;
    private final LearningPathRepository pathRepository;
    private final AccessibilityReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.resource.low-bandwidth-max-mb:10.0}")
    private double lowBandwidthMaxMb = 10.0;

    public DataSeeder(UserRepository userRepository,
                      LearningResourceRepository resourceRepository,
                      LearningPathRepository pathRepository,
                      AccessibilityReviewRepository reviewRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
        this.pathRepository = pathRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            ensureStarterMultiLanguageVariants();
            return;
        }

        User admin = User.builder()
                .name("OpenPath Admin")
                .email("admin@openpath.edu")
                .password(passwordEncoder.encode("Admin@123"))
                .preferredLanguage("en")
                .active(true)
                .build();
        admin.setRoleSet(List.of(Role.LEARNER, Role.CONTRIBUTOR, Role.REVIEWER, Role.ADMIN));
        admin = userRepository.save(admin);

        User reviewer = User.builder()
                .name("Maya Accessibility")
                .email("reviewer@openpath.edu")
                .password(passwordEncoder.encode("Reviewer@123"))
                .preferredLanguage("en")
                .active(true)
                .build();
        reviewer.setRoleSet(List.of(Role.REVIEWER));
        reviewer = userRepository.save(reviewer);

        User contributor = User.builder()
                .name("Arjun Contributor")
                .email("contributor@openpath.edu")
                .password(passwordEncoder.encode("Contributor@123"))
                .preferredLanguage("en")
                .active(true)
                .build();
        contributor.setRoleSet(List.of(Role.LEARNER, Role.CONTRIBUTOR));
        contributor = userRepository.save(contributor);

        User learner = User.builder()
                .name("Priya Learner")
                .email("learner@openpath.edu")
                .password(passwordEncoder.encode("Learner@123"))
                .preferredLanguage("te")
                .active(true)
                .build();
        learner.setRoleSet(List.of(Role.LEARNER));
        userRepository.save(learner);

        AccessibilityChecklist fullChecklist = AccessibilityChecklist.builder()
                .captionsOrTranscript(true)
                .keyboardNavigation(true)
                .altText(true)
                .readableContrast(true)
                .accessibleFormat(true)
                .build();

        LearningResource r1 = saveWithVariants(LearningResource.builder()
                        .title("Spring Boot REST API Foundations")
                        .topic("Spring Boot")
                        .description("Step-by-step guide to building clean REST controllers, DTOs, and validation with Spring Boot.")
                        .level(ResourceLevel.BEGINNER)
                        .durationMinutes(25)
                        .status(ResourceStatus.APPROVED)
                        .accessibilityVerified(true)
                        .selfReportedChecklist(fullChecklist)
                        .viewCount(42)
                        .createdBy(contributor)
                        .build(),
                List.of(
                        variant("en", "https://spring.io/guides/gs/rest-service", 0.4, ResourceFormat.ARTICLE),
                        variant("te", "https://spring.io/guides/gs/rest-service?lang=te", 1.2, ResourceFormat.PDF),
                        variant("hi", "https://spring.io/guides/gs/rest-service?lang=hi", 1.8, ResourceFormat.TEXT)
                ));

        LearningResource r2 = saveWithVariants(LearningResource.builder()
                        .title("React State & Effects Explained")
                        .topic("React")
                        .description("Interactive official React documentation covering state, effects, and accessible component design.")
                        .level(ResourceLevel.BEGINNER)
                        .durationMinutes(35)
                        .status(ResourceStatus.APPROVED)
                        .accessibilityVerified(true)
                        .selfReportedChecklist(fullChecklist)
                        .viewCount(38)
                        .createdBy(contributor)
                        .build(),
                List.of(
                        variant("en", "https://react.dev/learn/managing-state", 1.2, ResourceFormat.INTERACTIVE),
                        variant("te", "https://react.dev/learn/managing-state?lang=te", 18.5, ResourceFormat.VIDEO)
                ));

        LearningResource r3 = saveWithVariants(LearningResource.builder()
                        .title("Spring Security & JWT Architecture")
                        .topic("Security")
                        .description("Understand stateless JWT authentication, role-based authorization, and password hashing in Spring Security.")
                        .level(ResourceLevel.INTERMEDIATE)
                        .durationMinutes(30)
                        .status(ResourceStatus.APPROVED)
                        .accessibilityVerified(true)
                        .selfReportedChecklist(fullChecklist)
                        .viewCount(27)
                        .createdBy(contributor)
                        .build(),
                List.of(
                        variant("en", "https://spring.io/projects/spring-security", 0.6, ResourceFormat.ARTICLE),
                        variant("hi", "https://spring.io/projects/spring-security?lang=hi", 7.5, ResourceFormat.AUDIO)
                ));

        LearningResource r4 = saveWithVariants(LearningResource.builder()
                        .title("Web Accessibility Basics (MDN)")
                        .topic("Accessibility")
                        .description("Practical techniques for keyboard navigation, ARIA semantics, and screen-reader friendly interfaces.")
                        .level(ResourceLevel.BEGINNER)
                        .durationMinutes(20)
                        .status(ResourceStatus.APPROVED)
                        .accessibilityVerified(true)
                        .selfReportedChecklist(fullChecklist)
                        .viewCount(54)
                        .createdBy(contributor)
                        .build(),
                List.of(
                        variant("en", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Accessibility", 0.3, ResourceFormat.TEXT),
                        variant("te", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Accessibility?lang=te", 0.9, ResourceFormat.PDF),
                        variant("ta", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Accessibility?lang=ta", 0.4, ResourceFormat.TEXT)
                ));

        LearningResource r5 = saveWithVariants(LearningResource.builder()
                        .title("MySQL Indexing for Beginners")
                        .topic("Databases")
                        .description("Lightweight notes on relational schemas, foreign keys, and query performance.")
                        .level(ResourceLevel.BEGINNER)
                        .durationMinutes(18)
                        .status(ResourceStatus.PENDING_REVIEW)
                        .accessibilityVerified(false)
                        .selfReportedChecklist(AccessibilityChecklist.builder()
                                .captionsOrTranscript(false)
                                .keyboardNavigation(true)
                                .altText(true)
                                .readableContrast(true)
                                .accessibleFormat(true)
                                .build())
                        .createdBy(contributor)
                        .build(),
                List.of(
                        variant("hi", "https://dev.mysql.com/doc/?lang=hi", 0.8, ResourceFormat.PDF),
                        variant("te", "https://dev.mysql.com/doc/?lang=te", 14.2, ResourceFormat.VIDEO)
                ));

        for (LearningResource approved : List.of(r1, r2, r3, r4)) {
            reviewRepository.save(AccessibilityReview.builder()
                    .resource(approved)
                    .reviewer(reviewer)
                    .decision(ReviewDecision.APPROVED)
                    .verifiedChecklist(fullChecklist)
                    .comments("Verified captions/text alternatives, keyboard navigation, and contrast across all variants.")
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

    /**
     * When upgrading an existing database, keep all existing resources untouched
     * and enrich only the original seeded resources that still have a single
     * variant so multi-language discovery works immediately.
     */
    private void ensureStarterMultiLanguageVariants() {
        List<LearningResource> existing = resourceRepository.findWithVariantsByStatus(ResourceStatus.APPROVED);
        for (LearningResource resource : existing) {
            Set<String> langs = resource.getVariants().stream()
                    .map(v -> v.getLanguageCode().toLowerCase(Locale.ROOT))
                    .collect(Collectors.toSet());
            if (langs.size() > 1) {
                continue;
            }
            String title = resource.getTitle();
            boolean changed = false;
            if ("Spring Boot REST API Foundations".equals(title)) {
                changed |= addIfMissing(resource, langs, variant("te", "https://spring.io/guides/gs/rest-service?lang=te", 1.2, ResourceFormat.PDF));
                changed |= addIfMissing(resource, langs, variant("hi", "https://spring.io/guides/gs/rest-service?lang=hi", 1.8, ResourceFormat.TEXT));
            } else if ("React State & Effects Explained".equals(title)) {
                changed |= addIfMissing(resource, langs, variant("te", "https://react.dev/learn/managing-state?lang=te", 18.5, ResourceFormat.VIDEO));
            } else if ("Spring Security & JWT Architecture".equals(title)) {
                changed |= addIfMissing(resource, langs, variant("hi", "https://spring.io/projects/spring-security?lang=hi", 7.5, ResourceFormat.AUDIO));
            } else if ("Web Accessibility Basics (MDN)".equals(title)) {
                changed |= addIfMissing(resource, langs, variant("te", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Accessibility?lang=te", 0.9, ResourceFormat.PDF));
                changed |= addIfMissing(resource, langs, variant("ta", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Accessibility?lang=ta", 0.4, ResourceFormat.TEXT));
            } else if ("MySQL Indexing for Beginners".equals(title)) {
                changed |= addIfMissing(resource, langs, variant("te", "https://dev.mysql.com/doc/?lang=te", 14.2, ResourceFormat.VIDEO));
            }
            if (changed) {
                resourceRepository.save(resource);
            }
        }
    }

    private boolean addIfMissing(LearningResource resource, Set<String> existingLangs, ResourceLanguageVariant candidate) {
        if (existingLangs.contains(candidate.getLanguageCode().toLowerCase(Locale.ROOT))) {
            return false;
        }
        resource.addVariant(candidate);
        existingLangs.add(candidate.getLanguageCode().toLowerCase(Locale.ROOT));
        return true;
    }

    private LearningResource saveWithVariants(LearningResource resource, List<ResourceLanguageVariant> variants) {
        for (ResourceLanguageVariant v : variants) {
            resource.addVariant(v);
        }
        return resourceRepository.save(resource);
    }

    private ResourceLanguageVariant variant(String lang, String url, double sizeMb, ResourceFormat format) {
        return ResourceLanguageVariant.builder()
                .languageCode(lang)
                .url(url)
                .fileSizeMb(sizeMb)
                .format(format)
                .lowBandwidth(sizeMb <= lowBandwidthMaxMb)
                .build();
    }
}
