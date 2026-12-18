package com.sample.service;

import com.sample.dto.ChecklistDto;
import com.sample.dto.ResourceDto;
import com.sample.dto.ResourceRequest;
import com.sample.dto.ReviewDto;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.AccessibilityReviewRepository;
import com.sample.repos.BookmarkRepository;
import com.sample.repos.LearningResourceRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ResourceService {

    private final LearningResourceRepository resourceRepository;
    private final BookmarkRepository bookmarkRepository;
    private final AccessibilityReviewRepository reviewRepository;

    public ResourceService(LearningResourceRepository resourceRepository,
                           BookmarkRepository bookmarkRepository,
                           AccessibilityReviewRepository reviewRepository) {
        this.resourceRepository = resourceRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.reviewRepository = reviewRepository;
    }

    public Page<ResourceDto> searchResources(String q, String language, String level, String format,
                                             String topic, Boolean lowBandwidth, String statusParam,
                                             int page, int size, User currentUser) {
        ResourceStatus effectiveStatus = resolveCatalogStatus(statusParam, currentUser);
        Specification<LearningResource> spec = buildSpec(q, language, level, format, topic, lowBandwidth, effectiveStatus);

        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<LearningResource> resultPage = resourceRepository.findAll(spec, pageable);

        Set<Long> bookmarkedIds = loadBookmarkedIds(currentUser);
        return resultPage.map(resource -> toDto(resource, bookmarkedIds, null));
    }

    @Transactional(readOnly = true)
    public ResourceDto getResourceById(Long id, User currentUser) {
        LearningResource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning resource not found."));
        if (resource.getStatus() != ResourceStatus.APPROVED && !canViewUnpublished(resource, currentUser)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This resource is not publicly available.");
        }
        Set<Long> bookmarkedIds = loadBookmarkedIds(currentUser);
        AccessibilityReview latestReview = reviewRepository.findTopByResourceIdOrderByReviewedAtDesc(id).orElse(null);
        return toDto(resource, bookmarkedIds, latestReview);
    }

    @Transactional
    public ResourceDto incrementView(Long id) {
        LearningResource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning resource not found."));
        resource.setViewCount(resource.getViewCount() + 1);
        return toDto(resourceRepository.save(resource), Collections.emptySet(), null);
    }

    @Transactional(readOnly = true)
    public Page<ResourceDto> getMyResources(User contributor, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
        Page<LearningResource> resources = resourceRepository.findByCreatedByIdOrderByUpdatedAtDesc(contributor.getId(), pageable);

        List<Long> ids = resources.getContent().stream().map(LearningResource::getId).toList();
        Map<Long, AccessibilityReview> latestReviews = new HashMap<>();
        if (!ids.isEmpty()) {
            for (AccessibilityReview review : reviewRepository.findByResourceIdInOrderByReviewedAtDesc(ids)) {
                latestReviews.putIfAbsent(review.getResource().getId(), review);
            }
        }
        Set<Long> bookmarkedIds = loadBookmarkedIds(contributor);
        return resources.map(r -> toDto(r, bookmarkedIds, latestReviews.get(r.getId())));
    }

    @Transactional
    public ResourceDto createResource(User contributor, ResourceRequest req) {
        validateSafeUrl(req.getUrl());
        LearningResource resource = LearningResource.builder()
                .title(req.getTitle().trim())
                .topic(req.getTopic().trim())
                .description(req.getDescription() != null ? req.getDescription().trim() : "")
                .language(req.getLanguage().trim().toLowerCase(Locale.ROOT))
                .level(parseEnum(ResourceLevel.class, req.getLevel(), "level"))
                .format(parseEnum(ResourceFormat.class, req.getFormat(), "format"))
                .durationMinutes(req.getDurationMinutes())
                .url(req.getUrl().trim())
                .fileSizeMb(req.getFileSizeMb() != null ? req.getFileSizeMb() : 0.0)
                .lowBandwidth(req.isLowBandwidth())
                .status(req.isSaveAsDraft() ? ResourceStatus.DRAFT : ResourceStatus.SUBMITTED)
                .accessibilityVerified(false)
                .selfReportedChecklist(req.getChecklist() != null ? req.getChecklist().toEntity() : new AccessibilityChecklist())
                .createdBy(contributor)
                .build();

        return toDto(resourceRepository.save(resource), Collections.emptySet(), null);
    }

    @Transactional
    public ResourceDto updateResource(User actor, Long id, ResourceRequest req) {
        LearningResource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning resource not found."));

        boolean isOwner = resource.getCreatedBy().getId() == actor.getId();
        boolean isAdmin = actor.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only edit your own resources.");
        }
        if (!isAdmin && resource.getStatus() != ResourceStatus.DRAFT && resource.getStatus() != ResourceStatus.CHANGES_REQUESTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Only DRAFT or CHANGES_REQUESTED resources can be edited.");
        }

        validateSafeUrl(req.getUrl());
        resource.setTitle(req.getTitle().trim());
        resource.setTopic(req.getTopic().trim());
        resource.setDescription(req.getDescription() != null ? req.getDescription().trim() : "");
        resource.setLanguage(req.getLanguage().trim().toLowerCase(Locale.ROOT));
        resource.setLevel(parseEnum(ResourceLevel.class, req.getLevel(), "level"));
        resource.setFormat(parseEnum(ResourceFormat.class, req.getFormat(), "format"));
        resource.setDurationMinutes(req.getDurationMinutes());
        resource.setUrl(req.getUrl().trim());
        resource.setFileSizeMb(req.getFileSizeMb() != null ? req.getFileSizeMb() : 0.0);
        resource.setLowBandwidth(req.isLowBandwidth());
        resource.setSelfReportedChecklist(req.getChecklist() != null ? req.getChecklist().toEntity() : new AccessibilityChecklist());
        resource.setAccessibilityVerified(false);
        resource.setStatus(req.isSaveAsDraft() ? ResourceStatus.DRAFT : ResourceStatus.SUBMITTED);

        return toDto(resourceRepository.save(resource), Collections.emptySet(), null);
    }

    @Transactional
    public void deleteResource(User actor, Long id) {
        LearningResource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning resource not found."));
        boolean isOwner = resource.getCreatedBy().getId() == actor.getId();
        boolean isAdmin = actor.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to delete this resource.");
        }
        if (!isAdmin && resource.getStatus() != ResourceStatus.DRAFT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Contributors can only delete DRAFT resources.");
        }
        resourceRepository.delete(resource);
    }

    public ResourceDto toDto(LearningResource r, Set<Long> bookmarkedIds, AccessibilityReview review) {
        return ResourceDto.builder()
                .id(r.getId())
                .title(r.getTitle())
                .topic(r.getTopic())
                .description(r.getDescription())
                .language(r.getLanguage())
                .level(r.getLevel().name())
                .format(r.getFormat().name())
                .durationMinutes(r.getDurationMinutes())
                .url(r.getUrl())
                .fileSizeMb(r.getFileSizeMb())
                .lowBandwidth(r.isLowBandwidth())
                .status(r.getStatus().name())
                .accessibilityVerified(r.isAccessibilityVerified())
                .selfReportedChecklist(ChecklistDto.fromEntity(r.getSelfReportedChecklist()))
                .viewCount(r.getViewCount())
                .bookmarkedByCurrentUser(bookmarkedIds != null && bookmarkedIds.contains(r.getId()))
                .creatorId(r.getCreatedBy() != null ? r.getCreatedBy().getId() : null)
                .creatorName(r.getCreatedBy() != null ? r.getCreatedBy().getName() : "OpenPath contributor")
                .review(review != null ? toReviewDto(review) : null)
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }

    public ReviewDto toReviewDto(AccessibilityReview review) {
        return ReviewDto.builder()
                .id(review.getId())
                .resourceId(review.getResource().getId())
                .resourceTitle(review.getResource().getTitle())
                .reviewerId(review.getReviewer() != null ? review.getReviewer().getId() : null)
                .reviewerName(review.getReviewer() != null ? review.getReviewer().getName() : null)
                .decision(review.getDecision().name())
                .verifiedChecklist(ChecklistDto.fromEntity(review.getVerifiedChecklist()))
                .comments(review.getComments())
                .reviewedAt(review.getReviewedAt())
                .build();
    }

    private Specification<LearningResource> buildSpec(String q, String language, String level, String format,
                                                      String topic, Boolean lowBandwidth, ResourceStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), status));

            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("topic")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            if (language != null && !language.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("language")), language.trim().toLowerCase(Locale.ROOT)));
            }
            if (level != null && !level.isBlank()) {
                predicates.add(cb.equal(root.get("level"), parseEnum(ResourceLevel.class, level, "level")));
            }
            if (format != null && !format.isBlank()) {
                predicates.add(cb.equal(root.get("format"), parseEnum(ResourceFormat.class, format, "format")));
            }
            if (topic != null && !topic.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("topic")), "%" + topic.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (Boolean.TRUE.equals(lowBandwidth)) {
                predicates.add(cb.isTrue(root.get("lowBandwidth")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private ResourceStatus resolveCatalogStatus(String statusParam, User currentUser) {
        if (statusParam == null || statusParam.isBlank()) {
            return ResourceStatus.APPROVED;
        }
        ResourceStatus parsed = parseEnum(ResourceStatus.class, statusParam, "status");
        if (parsed != ResourceStatus.APPROVED) {
            boolean privileged = currentUser != null
                    && (currentUser.getRole() == Role.ADMIN || currentUser.getRole() == Role.REVIEWER);
            if (!privileged) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Only reviewers or admins can query non-approved resources.");
            }
        }
        return parsed;
    }

    private boolean canViewUnpublished(LearningResource resource, User user) {
        if (user == null) return false;
        return user.getRole() == Role.ADMIN
                || user.getRole() == Role.REVIEWER
                || resource.getCreatedBy().getId() == user.getId();
    }

    private Set<Long> loadBookmarkedIds(User user) {
        if (user == null) return Collections.emptySet();
        return bookmarkRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(b -> b.getResource().getId())
                .collect(Collectors.toSet());
    }

    private void validateSafeUrl(String rawUrl) {
        try {
            URI uri = URI.create(rawUrl.trim());
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Resource URL must start with http:// or https://");
            }
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid resource URL.");
        }
    }

    private <E extends Enum<E>> E parseEnum(Class<E> enumType, String raw, String field) {
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid " + field + ": " + raw);
        }
    }
}
