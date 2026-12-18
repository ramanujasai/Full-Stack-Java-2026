package com.sample.service;

import com.sample.dto.ResourceDto;
import com.sample.dto.ReviewDto;
import com.sample.dto.ReviewSubmissionRequest;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.AccessibilityReviewRepository;
import com.sample.repos.LearningResourceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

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
        Page<LearningResource> queuePage = resourceRepository.findByStatusOrderByCreatedAtAsc(ResourceStatus.PENDING_REVIEW, pageable);
        if (queuePage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0);
        }
        List<Long> ids = queuePage.getContent().stream().map(LearningResource::getId).toList();
        Map<Long, LearningResource> hydratedById = resourceRepository.findWithVariantsByIdIn(ids).stream()
                .collect(Collectors.toMap(LearningResource::getId, Function.identity()));
        List<ResourceDto> dtos = ids.stream()
                .map(hydratedById::get)
                .filter(Objects::nonNull)
                .map(resource -> resourceService.toDto(resource, Collections.emptySet(), null))
                .toList();
        return new PageImpl<>(dtos, pageable, queuePage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Page<ReviewDto> getReviewerHistory(User reviewer, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
        return reviewRepository.findByReviewerIdOrderByReviewedAtDesc(reviewer.getId(), pageable)
                .map(resourceService::toReviewDto);
    }

    @Transactional
    public ResourceDto submitReview(User reviewer, Long resourceId, ReviewSubmissionRequest request) {
        LearningResource resource = resourceRepository.findDetailedById(resourceId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resource not found."));

        if (resource.getStatus() != ResourceStatus.PENDING_REVIEW) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Only PENDING_REVIEW resources can be reviewed.");
        }

        ReviewDecision decision = parseDecision(request.getDecision());

        AccessibilityChecklist checklist = request.getChecklist() != null
                ? request.getChecklist().toEntity()
                : new AccessibilityChecklist();
        String comments = request.getComments() != null ? request.getComments().trim() : "";

        if (decision == ReviewDecision.APPROVED) {
            resourceService.validateCompletenessForPublication(resource);
            if (!checklist.allVerified()) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "All five accessibility criteria must be verified before approving.");
            }
            resource.setStatus(ResourceStatus.APPROVED);
            resource.setAccessibilityVerified(true);
        } else {
            if (comments.isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Reviewer feedback comments are required when rejecting a resource.");
            }
            resource.setStatus(ResourceStatus.REJECTED);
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
                : "Resource review rejected";
        String noticeMessage = decision == ReviewDecision.APPROVED
                ? "\"" + resource.getTitle() + "\" passed accessibility verification and is now published across all language variants."
                : "\"" + resource.getTitle() + "\" was rejected and needs updates: " + comments;
        notificationService.notify(resource.getCreatedBy(), noticeTitle, noticeMessage,
                decision == ReviewDecision.APPROVED ? "REVIEW_APPROVED" : "REVIEW_REJECTED");

        return resourceService.toDto(resource, Collections.emptySet(), savedReview);
    }

    private ReviewDecision parseDecision(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Review decision is required.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if ("CHANGES_REQUESTED".equals(normalized)) {
            return ReviewDecision.REJECTED;
        }
        try {
            return ReviewDecision.valueOf(normalized);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid review decision: " + raw);
        }
    }
}
