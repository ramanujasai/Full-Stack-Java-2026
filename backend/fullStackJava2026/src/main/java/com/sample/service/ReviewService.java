package com.sample.service;

import com.sample.dto.ResourceDto;
import com.sample.dto.ReviewDto;
import com.sample.dto.ReviewSubmissionRequest;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.AccessibilityReviewRepository;
import com.sample.repos.LearningResourceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Locale;

@Service
public class ReviewService {

    private final LearningResourceRepository resourceRepository;
    private final AccessibilityReviewRepository reviewRepository;
    private final ResourceService resourceService;
    private final NotificationService notificationService;

    public ReviewService(LearningResourceRepository resourceRepository,
                         AccessibilityReviewRepository reviewRepository,
                         ResourceService resourceService,
                         NotificationService notificationService) {
        this.resourceRepository = resourceRepository;
        this.reviewRepository = reviewRepository;
        this.resourceService = resourceService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public Page<ResourceDto> getReviewQueue(int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
        return resourceRepository.findByStatusOrderByCreatedAtAsc(ResourceStatus.SUBMITTED, pageable)
                .map(resource -> resourceService.toDto(resource, Collections.emptySet(), null));
    }

    @Transactional(readOnly = true)
    public Page<ReviewDto> getReviewerHistory(User reviewer, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
        return reviewRepository.findByReviewerIdOrderByReviewedAtDesc(reviewer.getId(), pageable)
                .map(resourceService::toReviewDto);
    }

    @Transactional
    public ResourceDto submitReview(User reviewer, Long resourceId, ReviewSubmissionRequest request) {
        LearningResource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resource not found."));

        if (resource.getStatus() != ResourceStatus.SUBMITTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only SUBMITTED resources can be reviewed.");
        }

        ReviewDecision decision;
        try {
            decision = ReviewDecision.valueOf(request.getDecision().trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid review decision: " + request.getDecision());
        }

        AccessibilityChecklist checklist = request.getChecklist() != null
                ? request.getChecklist().toEntity()
                : new AccessibilityChecklist();
        String comments = request.getComments() != null ? request.getComments().trim() : "";

        if (decision == ReviewDecision.APPROVED && !checklist.allVerified()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "All five accessibility criteria must be verified before approving.");
        }
        if (decision == ReviewDecision.CHANGES_REQUESTED && comments.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Reviewer feedback comments are required when requesting changes.");
        }

        if (decision == ReviewDecision.APPROVED) {
            resource.setStatus(ResourceStatus.APPROVED);
            resource.setAccessibilityVerified(true);
        } else {
            resource.setStatus(ResourceStatus.CHANGES_REQUESTED);
            resource.setAccessibilityVerified(false);
        }
        resourceRepository.save(resource);

        AccessibilityReview review = AccessibilityReview.builder()
                .resource(resource)
                .reviewer(reviewer)
                .decision(decision)
                .verifiedChecklist(checklist)
                .comments(comments)
                .build();
        AccessibilityReview savedReview = reviewRepository.save(review);

        String noticeTitle = decision == ReviewDecision.APPROVED
                ? "Resource approved"
                : "Changes requested on resource";
        String noticeMessage = decision == ReviewDecision.APPROVED
                ? "\"" + resource.getTitle() + "\" passed accessibility verification and is now published."
                : "\"" + resource.getTitle() + "\" needs updates: " + comments;
        notificationService.notify(resource.getCreatedBy(), noticeTitle, noticeMessage,
                decision == ReviewDecision.APPROVED ? "REVIEW_APPROVED" : "REVIEW_CHANGES");

        return resourceService.toDto(resource, Collections.emptySet(), savedReview);
    }
}
