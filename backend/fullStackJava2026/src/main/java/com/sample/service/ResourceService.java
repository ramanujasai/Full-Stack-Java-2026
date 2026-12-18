package com.sample.service;

import com.sample.dto.*;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.AccessibilityReviewRepository;
import com.sample.repos.BookmarkRepository;
import com.sample.repos.LearningResourceRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ResourceService {

    private final LearningResourceRepository resourceRepository;
    private final BookmarkRepository bookmarkRepository;
    private final AccessibilityReviewRepository reviewRepository;

    @Value("${app.resource.low-bandwidth-max-mb:10.0}")
    private double lowBandwidthMaxMb = 10.0;

    public ResourceService(LearningResourceRepository resourceRepository,
                           BookmarkRepository bookmarkRepository,
                           AccessibilityReviewRepository reviewRepository) {
        this.resourceRepository = resourceRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.reviewRepository = reviewRepository;
    }

    public double getLowBandwidthMaxMb() {
        return lowBandwidthMaxMb;
    }

    public void setLowBandwidthMaxMb(double lowBandwidthMaxMb) {
        this.lowBandwidthMaxMb = lowBandwidthMaxMb;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ResourceDto> searchResources(String q,
                                                      List<String> languageParams,
                                                      String level,
                                                      List<String> formatParams,
                                                      String topic,
                                                      Boolean lowBandwidth,
                                                      Integer minDuration,
                                                      Integer maxDuration,
                                                      String durationRange,
                                                      String statusParam,
                                                      int page,
                                                      int size,
                                                      User currentUser) {
        if (page < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page index must be 0 or greater.");
        }
        if (size < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page size must be at least 1.");
        }

        int boundedSize = Math.min(size, 100);
        ResourceStatus effectiveStatus = resolveCatalogStatus(statusParam, currentUser);
        Set<String> filterLanguages = parseLanguageList(languageParams);
        Set<ResourceFormat> filterFormats = parseFormatFilter(formatParams);
        ResourceLevel filterLevel = (level != null && !level.isBlank())
                ? parseEnum(ResourceLevel.class, level, "level")
                : null;

        int[] durationBounds = resolveDurationBounds(minDuration, maxDuration, durationRange);
        Integer effectiveMinDur = durationBounds[0] >= 0 ? durationBounds[0] : null;
        Integer effectiveMaxDur = durationBounds[1] >= 0 ? durationBounds[1] : null;

        Specification<LearningResource> spec = buildSpec(
                q, filterLanguages, filterLevel, filterFormats, topic,
                lowBandwidth, effectiveMinDur, effectiveMaxDur, effectiveStatus
        );

        PageRequest pageable = PageRequest.of(page, boundedSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<LearningResource> idPage = resourceRepository.findAll(spec, pageable);

        List<ResourceDto> dtos;
        if (idPage.isEmpty()) {
            dtos = Collections.emptyList();
        } else {
            List<Long> orderedIds = idPage.getContent().stream().map(LearningResource::getId).toList();
            Map<Long, LearningResource> hydratedById = resourceRepository.findWithVariantsByIdIn(orderedIds).stream()
                    .collect(Collectors.toMap(LearningResource::getId, Function.identity()));
            Set<Long> bookmarkedIds = loadBookmarkedIds(currentUser);
            dtos = orderedIds.stream()
                    .map(hydratedById::get)
                    .filter(Objects::nonNull)
                    .map(r -> toDto(r, bookmarkedIds, null, filterLanguages, filterFormats))
                    .toList();
        }

        Page<ResourceDto> dtoPage = new PageImpl<>(dtos, pageable, idPage.getTotalElements());
        return PagedResponse.from(dtoPage);
    }

    @Transactional(readOnly = true)
    public ResourceDto getResourceById(Long id, User currentUser) {
        LearningResource resource = resourceRepository.findDetailedById(id)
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
        LearningResource resource = resourceRepository.findDetailedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning resource not found."));
        resource.setViewCount(resource.getViewCount() + 1);
        return toDto(resourceRepository.save(resource), Collections.emptySet(), null);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ResourceDto> getMyResources(User contributor, int page, int size) {
        if (page < 0 || size < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid pagination parameters.");
        }
        PageRequest pageable = PageRequest.of(page, Math.min(size, 100));
        Page<LearningResource> resources = resourceRepository.findByCreatedByIdOrderByUpdatedAtDesc(contributor.getId(), pageable);

        List<Long> ids = resources.getContent().stream().map(LearningResource::getId).toList();
        Map<Long, AccessibilityReview> latestReviews = new HashMap<>();
        Map<Long, LearningResource> hydratedById = new HashMap<>();
        if (!ids.isEmpty()) {
            for (LearningResource hydrated : resourceRepository.findWithVariantsByIdIn(ids)) {
                hydratedById.put(hydrated.getId(), hydrated);
            }
            for (AccessibilityReview review : reviewRepository.findByResourceIdInOrderByReviewedAtDesc(ids)) {
                latestReviews.putIfAbsent(review.getResource().getId(), review);
            }
        }
        Set<Long> bookmarkedIds = loadBookmarkedIds(contributor);
        List<ResourceDto> dtos = ids.stream()
                .map(hydratedById::get)
                .filter(Objects::nonNull)
                .map(r -> toDto(r, bookmarkedIds, latestReviews.get(r.getId())))
                .toList();
        return PagedResponse.from(new PageImpl<>(dtos, pageable, resources.getTotalElements()));
    }

    @Transactional
    public ResourceDto createResource(User contributor, ResourceRequest req) {
        List<ResourceLanguageVariant> validatedVariants = validateAndBuildVariants(req.getVariants());

        LearningResource resource = LearningResource.builder()
                .title(req.getTitle().trim())
                .topic(req.getTopic().trim())
                .description(req.getDescription() != null ? req.getDescription().trim() : "")
                .level(parseEnum(ResourceLevel.class, req.getLevel(), "level"))
                .durationMinutes(req.getDurationMinutes() != null ? req.getDurationMinutes() : 15)
                .status(req.isSaveAsDraft() ? ResourceStatus.DRAFT : ResourceStatus.PENDING_REVIEW)
                .accessibilityVerified(false)
                .selfReportedChecklist(req.getChecklist() != null ? req.getChecklist().toEntity() : new AccessibilityChecklist())
                .createdBy(contributor)
                .build();

        for (ResourceLanguageVariant variant : validatedVariants) {
            resource.addVariant(variant);
        }

        LearningResource saved = resourceRepository.save(resource);
        return toDto(saved, Collections.emptySet(), null);
    }

    @Transactional
    public ResourceDto updateResource(User actor, Long id, ResourceRequest req) {
        LearningResource resource = resourceRepository.findDetailedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning resource not found."));

        boolean isOwner = resource.getCreatedBy().getId() == actor.getId();
        boolean isAdmin = actor.hasRole(Role.ADMIN);
        if (!isOwner && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only edit your own resources.");
        }
        if (!isAdmin && resource.getStatus() != ResourceStatus.DRAFT && resource.getStatus() != ResourceStatus.REJECTED) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Only DRAFT or REJECTED resources can be edited.");
        }

        List<ResourceLanguageVariant> nextVariants = validateAndBuildVariants(req.getVariants());

        resource.setTitle(req.getTitle().trim());
        resource.setTopic(req.getTopic().trim());
        resource.setDescription(req.getDescription() != null ? req.getDescription().trim() : "");
        resource.setLevel(parseEnum(ResourceLevel.class, req.getLevel(), "level"));
        if (req.getDurationMinutes() != null) {
            resource.setDurationMinutes(req.getDurationMinutes());
        }
        resource.setSelfReportedChecklist(req.getChecklist() != null ? req.getChecklist().toEntity() : new AccessibilityChecklist());
        resource.setAccessibilityVerified(false);
        resource.setStatus(req.isSaveAsDraft() ? ResourceStatus.DRAFT : ResourceStatus.PENDING_REVIEW);

        syncVariants(resource, nextVariants);

        return toDto(resourceRepository.save(resource), Collections.emptySet(), null);
    }

    @Transactional
    public void deleteResource(User actor, Long id) {
        LearningResource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning resource not found."));
        boolean isOwner = resource.getCreatedBy().getId() == actor.getId();
        boolean isAdmin = actor.hasRole(Role.ADMIN);
        if (!isOwner && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to delete this resource.");
        }
        if (!isAdmin && resource.getStatus() != ResourceStatus.DRAFT) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Contributors can only delete DRAFT resources.");
        }
        resourceRepository.delete(resource);
    }

    public void validateCompletenessForPublication(LearningResource resource) {
        if (resource.getTitle() == null || resource.getTitle().isBlank()
                || resource.getTopic() == null || resource.getTopic().isBlank()
                || resource.getLevel() == null
                || resource.getDurationMinutes() == null || resource.getDurationMinutes() < 1) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Resource metadata must be complete before publication.");
        }
        List<ResourceLanguageVariant> variants = resource.getVariants();
        if (variants == null || variants.isEmpty()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Resource must have at least one complete language variant before publication.");
        }
        Set<String> seen = new HashSet<>();
        for (ResourceLanguageVariant variant : variants) {
            if (variant.getLanguageCode() == null || variant.getLanguageCode().isBlank()
                    || variant.getFormat() == null
                    || variant.getUrl() == null || variant.getUrl().isBlank()
                    || variant.getFileSizeMb() == null || variant.getFileSizeMb() < 0) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "All language variants must have complete metadata before publication.");
            }
            validateSafeUrl(variant.getUrl());
            String code = variant.getLanguageCode().trim().toLowerCase(Locale.ROOT);
            if (!seen.add(code)) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Duplicate language variant found: " + code);
            }
        }
    }

    public ResourceDto toDto(LearningResource r, Set<Long> bookmarkedIds, AccessibilityReview review) {
        return toDto(r, bookmarkedIds, review, Collections.emptySet(), Collections.emptySet());
    }

    public ResourceDto toDto(LearningResource r,
                             Set<Long> bookmarkedIds,
                             AccessibilityReview review,
                             Set<String> filterLanguages,
                             Set<ResourceFormat> filterFormats) {
        List<ResourceLanguageVariant> allVariants = r.getVariants() != null ? r.getVariants() : Collections.emptyList();

        List<String> availableLanguages = allVariants.stream()
                .map(ResourceLanguageVariant::getLanguageCode)
                .filter(Objects::nonNull)
                .map(c -> c.toLowerCase(Locale.ROOT))
                .distinct()
                .toList();

        boolean hasLanguageFilter = filterLanguages != null && !filterLanguages.isEmpty();
        boolean hasFormatFilter = filterFormats != null && !filterFormats.isEmpty();

        List<VariantDto> variantDtos = allVariants.stream()
                .filter(v -> !hasLanguageFilter || filterLanguages.contains(v.getLanguageCode().toLowerCase(Locale.ROOT)))
                .filter(v -> !hasFormatFilter || filterFormats.contains(v.getFormat()))
                .map(this::toVariantDto)
                .toList();

        boolean computedLowBandwidth = r.isLowBandwidth(lowBandwidthMaxMb);

        return ResourceDto.builder()
                .id(r.getId())
                .title(r.getTitle())
                .topic(r.getTopic())
                .description(r.getDescription())
                .level(r.getLevel().name())
                .durationMinutes(r.getDurationMinutes())
                .lowBandwidth(computedLowBandwidth)
                .status(r.getStatus().name())
                .accessibilityVerified(r.isAccessibilityVerified())
                .selfReportedChecklist(ChecklistDto.fromEntity(r.getSelfReportedChecklist()))
                .viewCount(r.getViewCount())
                .bookmarkedByCurrentUser(bookmarkedIds != null && bookmarkedIds.contains(r.getId()))
                .creatorId(r.getCreatedBy() != null ? r.getCreatedBy().getId() : null)
                .creatorName(r.getCreatedBy() != null ? r.getCreatedBy().getName() : "OpenPath contributor")
                .availableLanguages(availableLanguages)
                .variants(variantDtos)
                .review(review != null ? toReviewDto(review) : null)
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }

    public VariantDto toVariantDto(ResourceLanguageVariant v) {
        return VariantDto.builder()
                .id(v.getId())
                .languageCode(v.getLanguageCode())
                .url(v.getUrl())
                .fileSizeMb(v.getFileSizeMb())
                .format(v.getFormat().name())
                .formatGroup(mapFormatGroup(v.getFormat()))
                .lowBandwidth(v.isLowBandwidth(lowBandwidthMaxMb))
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

    public static String mapFormatGroup(ResourceFormat format) {
        if (format == null) return "TEXT";
        return switch (format) {
            case TEXT, ARTICLE, PDF -> "TEXT";
            case AUDIO -> "AUDIO";
            case VIDEO, INTERACTIVE -> "VIDEO";
        };
    }

    private List<ResourceLanguageVariant> validateAndBuildVariants(List<VariantRequest> variantRequests) {
        if (variantRequests == null || variantRequests.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "At least one language variant is required.",
                    Map.of("variants", "At least one language variant is required."));
        }

        List<ResourceLanguageVariant> built = new ArrayList<>();
        Set<String> seenLanguages = new HashSet<>();

        for (int i = 0; i < variantRequests.size(); i++) {
            VariantRequest vr = variantRequests.get(i);
            if (vr == null || vr.getLanguageCode() == null || vr.getLanguageCode().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Language code is required for every variant.",
                        Map.of("variants[" + i + "].languageCode", "Language code is required"));
            }
            String lang = vr.getLanguageCode().trim().toLowerCase(Locale.ROOT);
            if (!lang.matches("^[a-z]{2,8}(-[a-z0-9]{2,8})?$")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid language_code: " + vr.getLanguageCode(),
                        Map.of("variants[" + i + "].languageCode", "Invalid ISO language code"));
            }
            if (!seenLanguages.add(lang)) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Duplicate language code in submission: " + lang,
                        Map.of("variants", "All variants must have distinct language codes (duplicate: " + lang + ")"));
            }
            if (vr.getUrl() == null || vr.getUrl().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "URL is required for language variant " + lang,
                        Map.of("variants[" + i + "].url", "URL is required"));
            }
            validateSafeUrl(vr.getUrl());

            Double sizeMb = vr.getFileSizeMb() != null ? vr.getFileSizeMb() : 0.0;
            if (sizeMb < 0.0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "File size cannot be negative.",
                        Map.of("variants[" + i + "].fileSizeMb", "File size cannot be negative"));
            }

            ResourceFormat format = parseEnum(ResourceFormat.class, vr.getFormat(), "format");

            built.add(ResourceLanguageVariant.builder()
                    .languageCode(lang)
                    .url(vr.getUrl().trim())
                    .fileSizeMb(sizeMb)
                    .format(format)
                    .lowBandwidth(sizeMb <= lowBandwidthMaxMb)
                    .build());
        }
        return built;
    }

    private void syncVariants(LearningResource resource, List<ResourceLanguageVariant> nextVariants) {
        Map<String, ResourceLanguageVariant> existingByLang = new LinkedHashMap<>();
        for (ResourceLanguageVariant existing : resource.getVariants()) {
            existingByLang.put(existing.getLanguageCode().toLowerCase(Locale.ROOT), existing);
        }

        Set<String> nextLangs = nextVariants.stream()
                .map(v -> v.getLanguageCode().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        resource.getVariants().removeIf(existing -> !nextLangs.contains(existing.getLanguageCode().toLowerCase(Locale.ROOT)));

        for (ResourceLanguageVariant incoming : nextVariants) {
            String lang = incoming.getLanguageCode().toLowerCase(Locale.ROOT);
            ResourceLanguageVariant existing = existingByLang.get(lang);
            if (existing != null) {
                existing.setUrl(incoming.getUrl());
                existing.setFileSizeMb(incoming.getFileSizeMb());
                existing.setFormat(incoming.getFormat());
                existing.setLowBandwidth(incoming.isLowBandwidth());
            } else {
                resource.addVariant(incoming);
            }
        }
    }

    private Specification<LearningResource> buildSpec(String q,
                                                      Set<String> filterLanguages,
                                                      ResourceLevel filterLevel,
                                                      Set<ResourceFormat> filterFormats,
                                                      String topic,
                                                      Boolean lowBandwidth,
                                                      Integer minDuration,
                                                      Integer maxDuration,
                                                      ResourceStatus status) {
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
            if (filterLevel != null) {
                predicates.add(cb.equal(root.get("level"), filterLevel));
            }
            if (topic != null && !topic.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("topic")), "%" + topic.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (minDuration != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("durationMinutes"), minDuration));
            }
            if (maxDuration != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("durationMinutes"), maxDuration));
            }

            if ((filterLanguages != null && !filterLanguages.isEmpty())
                    || (filterFormats != null && !filterFormats.isEmpty())) {
                Subquery<Long> variantSubquery = query.subquery(Long.class);
                Root<ResourceLanguageVariant> vRoot = variantSubquery.from(ResourceLanguageVariant.class);
                List<Predicate> subPreds = new ArrayList<>();
                subPreds.add(cb.equal(vRoot.get("resource"), root));
                if (filterLanguages != null && !filterLanguages.isEmpty()) {
                    subPreds.add(cb.lower(vRoot.get("languageCode")).in(filterLanguages));
                }
                if (filterFormats != null && !filterFormats.isEmpty()) {
                    subPreds.add(vRoot.get("format").in(filterFormats));
                }
                variantSubquery.select(vRoot.get("id")).where(subPreds.toArray(new Predicate[0]));
                predicates.add(cb.exists(variantSubquery));
            }

            if (Boolean.TRUE.equals(lowBandwidth)) {
                Subquery<Long> lbSubquery = query.subquery(Long.class);
                Root<ResourceLanguageVariant> lbRoot = lbSubquery.from(ResourceLanguageVariant.class);
                lbSubquery.select(lbRoot.get("id")).where(
                        cb.equal(lbRoot.get("resource"), root),
                        cb.lessThanOrEqualTo(lbRoot.get("fileSizeMb"), lowBandwidthMaxMb)
                );
                predicates.add(cb.exists(lbSubquery));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Set<String> parseLanguageList(List<String> rawParams) {
        if (rawParams == null || rawParams.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> result = new LinkedHashSet<>();
        for (String param : rawParams) {
            if (param == null) continue;
            for (String part : param.split(",")) {
                String trimmed = part.trim().toLowerCase(Locale.ROOT);
                if (!trimmed.isEmpty()) {
                    if (!trimmed.matches("^[a-z]{2,8}(-[a-z0-9]{2,8})?$")) {
                        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid language filter: " + part);
                    }
                    result.add(trimmed);
                }
            }
        }
        return result;
    }

    private Set<ResourceFormat> parseFormatFilter(List<String> rawParams) {
        if (rawParams == null || rawParams.isEmpty()) {
            return Collections.emptySet();
        }
        Set<ResourceFormat> formats = EnumSet.noneOf(ResourceFormat.class);
        for (String param : rawParams) {
            if (param == null) continue;
            for (String part : param.split(",")) {
                String token = part.trim().toUpperCase(Locale.ROOT);
                if (token.isEmpty()) continue;
                switch (token) {
                    case "TEXT" -> {
                        formats.add(ResourceFormat.TEXT);
                        formats.add(ResourceFormat.ARTICLE);
                        formats.add(ResourceFormat.PDF);
                    }
                    case "AUDIO" -> formats.add(ResourceFormat.AUDIO);
                    case "VIDEO" -> formats.add(ResourceFormat.VIDEO);
                    case "PDF" -> formats.add(ResourceFormat.PDF);
                    case "ARTICLE" -> formats.add(ResourceFormat.ARTICLE);
                    case "INTERACTIVE" -> formats.add(ResourceFormat.INTERACTIVE);
                    default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid format filter: " + part);
                }
            }
        }
        return formats;
    }

    private int[] resolveDurationBounds(Integer minDuration, Integer maxDuration, String durationRange) {
        int min = minDuration != null ? minDuration : -1;
        int max = maxDuration != null ? maxDuration : -1;
        if (minDuration != null && minDuration < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "minDuration cannot be negative.");
        }
        if (maxDuration != null && maxDuration < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "maxDuration cannot be negative.");
        }
        if (durationRange != null && !durationRange.isBlank()) {
            switch (durationRange.trim().toUpperCase(Locale.ROOT)) {
                case "SHORT" -> {
                    min = min >= 0 ? min : 0;
                    max = max >= 0 ? max : 15;
                }
                case "MEDIUM" -> {
                    min = min >= 0 ? min : 16;
                    max = max >= 0 ? max : 30;
                }
                case "LONG" -> min = min >= 0 ? min : 31;
                default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid durationRange: " + durationRange);
            }
        }
        if (min >= 0 && max >= 0 && min > max) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "minDuration cannot exceed maxDuration.");
        }
        return new int[]{min, max};
    }

    private ResourceStatus resolveCatalogStatus(String statusParam, User currentUser) {
        if (statusParam == null || statusParam.isBlank()) {
            return ResourceStatus.APPROVED;
        }
        ResourceStatus parsed = parseStatus(statusParam);
        if (parsed != ResourceStatus.APPROVED) {
            boolean privileged = currentUser != null
                    && (currentUser.hasRole(Role.ADMIN) || currentUser.hasRole(Role.REVIEWER));
            if (!privileged) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Only reviewers or admins can query non-approved resources.");
            }
        }
        return parsed;
    }

    public ResourceStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Resource status is required.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if ("SUBMITTED".equals(normalized)) {
            return ResourceStatus.PENDING_REVIEW;
        }
        if ("CHANGES_REQUESTED".equals(normalized)) {
            return ResourceStatus.REJECTED;
        }
        return parseEnum(ResourceStatus.class, normalized, "status");
    }

    private boolean canViewUnpublished(LearningResource resource, User user) {
        if (user == null) return false;
        return user.hasRole(Role.ADMIN)
                || user.hasRole(Role.REVIEWER)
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
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Resource URL is required.");
        }
        try {
            URI uri = URI.create(rawUrl.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))
                    || host == null || host.isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Resource URL must be a valid http:// or https:// URL.");
            }
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid resource URL: " + rawUrl);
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
