package com.sample.service;

import com.sample.dto.ResourceDto;
import com.sample.entity.*;
import com.sample.repos.BookmarkRepository;
import com.sample.repos.EnrollmentRepository;
import com.sample.repos.LearningResourceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    private final LearningResourceRepository resourceRepository;
    private final BookmarkRepository bookmarkRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ResourceService resourceService;

    public RecommendationService(LearningResourceRepository resourceRepository,
                                 BookmarkRepository bookmarkRepository,
                                 EnrollmentRepository enrollmentRepository,
                                 ResourceService resourceService) {
        this.resourceRepository = resourceRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.resourceService = resourceService;
    }

    @Transactional(readOnly = true)
    public List<ResourceDto> getRecommendations(User user) {
        List<LearningResource> approved = resourceRepository.findWithVariantsByStatus(ResourceStatus.APPROVED);
        if (approved.isEmpty()) {
            return Collections.emptyList();
        }

        List<Bookmark> bookmarks = bookmarkRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        Set<Long> bookmarkedIds = bookmarks.stream()
                .map(b -> b.getResource().getId())
                .collect(Collectors.toSet());

        Set<String> preferredTopics = new HashSet<>();
        for (Bookmark b : bookmarks) {
            if (b.getResource().getTopic() != null) {
                preferredTopics.add(b.getResource().getTopic().toLowerCase(Locale.ROOT));
            }
        }
        for (Enrollment e : enrollmentRepository.findByUserIdOrderByEnrolledAtDesc(user.getId())) {
            if (e.getLearningPath().getTopic() != null) {
                preferredTopics.add(e.getLearningPath().getTopic().toLowerCase(Locale.ROOT));
            }
        }

        String userLang = user.getPreferredLanguage() != null
                ? user.getPreferredLanguage().toLowerCase(Locale.ROOT)
                : "en";
        double maxMb = resourceService.getLowBandwidthMaxMb();

        return approved.stream()
                .sorted((a, b) -> Integer.compare(
                        score(b, userLang, preferredTopics, bookmarkedIds, maxMb),
                        score(a, userLang, preferredTopics, bookmarkedIds, maxMb)
                ))
                .limit(6)
                .map(r -> resourceService.toDto(r, bookmarkedIds, null))
                .toList();
    }

    private int score(LearningResource r, String userLang, Set<String> preferredTopics, Set<Long> bookmarkedIds, double maxMb) {
        int s = 0;
        boolean matchesLang = r.getVariants() != null && r.getVariants().stream()
                .anyMatch(v -> v.getLanguageCode() != null && v.getLanguageCode().equalsIgnoreCase(userLang));
        if (matchesLang) s += 5;
        if (r.getTopic() != null && preferredTopics.contains(r.getTopic().toLowerCase(Locale.ROOT))) s += 4;
        if (r.isAccessibilityVerified()) s += 3;
        if (r.isLowBandwidth(maxMb)) s += 2;
        if (!bookmarkedIds.contains(r.getId())) s += 2;
        if (r.getViewCount() > 0) s += 1;
        return s;
    }
}
