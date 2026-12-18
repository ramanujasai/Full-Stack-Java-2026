package com.sample.service;

import com.sample.dto.LearningPathDto;
import com.sample.dto.LearningPathRequest;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.EnrollmentRepository;
import com.sample.repos.LearningPathRepository;
import com.sample.repos.LearningResourceRepository;
import com.sample.repos.ProgressRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class LearningPathService {

    private final LearningPathRepository pathRepository;
    private final LearningResourceRepository resourceRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ProgressRepository progressRepository;

    public LearningPathService(LearningPathRepository pathRepository,
                               LearningResourceRepository resourceRepository,
                               EnrollmentRepository enrollmentRepository,
                               ProgressRepository progressRepository) {
        this.pathRepository = pathRepository;
        this.resourceRepository = resourceRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.progressRepository = progressRepository;
    }

    @Transactional(readOnly = true)
    public Page<LearningPathDto> searchPaths(String q, String language, String level, String topic,
                                             int page, int size, User currentUser) {
        Specification<LearningPath> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), PathStatus.PUBLISHED));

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
                predicates.add(cb.equal(root.get("level"), parseLevel(level)));
            }
            if (topic != null && !topic.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("topic")), "%" + topic.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<LearningPath> paths = pathRepository.findAll(spec, pageable);

        Map<Long, Enrollment> enrollmentByPath = loadEnrollmentsByPath(currentUser);
        return paths.map(path -> toDto(path, enrollmentByPath.get(path.getId())));
    }

    @Transactional(readOnly = true)
    public LearningPathDto getPathById(Long id, User currentUser) {
        LearningPath path = pathRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning path not found."));
        boolean privileged = currentUser != null
                && (currentUser.hasRole(Role.ADMIN) || path.getCreator().getId() == currentUser.getId());
        if (path.getStatus() != PathStatus.PUBLISHED && !privileged) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This learning path is not published.");
        }
        Enrollment enrollment = currentUser == null ? null
                : enrollmentRepository.findByUserIdAndLearningPathId(currentUser.getId(), id).orElse(null);
        return toDto(path, enrollment);
    }

    @Transactional(readOnly = true)
    public Page<LearningPathDto> getMyPaths(User creator, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100));
        return pathRepository.findByCreatorIdOrderByCreatedAtDesc(creator.getId(), pageable)
                .map(path -> toDto(path, null));
    }

    @Transactional
    public LearningPathDto createPath(User creator, LearningPathRequest req) {
        LearningPath path = LearningPath.builder()
                .title(req.getTitle().trim())
                .description(req.getDescription().trim())
                .topic(req.getTopic() != null ? req.getTopic().trim() : "")
                .language(req.getLanguage() != null && !req.getLanguage().isBlank()
                        ? req.getLanguage().trim().toLowerCase(Locale.ROOT) : "en")
                .level(req.getLevel() != null && !req.getLevel().isBlank()
                        ? parseLevel(req.getLevel()) : ResourceLevel.BEGINNER)
                .status(PathStatus.PUBLISHED)
                .creator(creator)
                .build();

        applyPathItems(path, req.getItems());
        return toDto(pathRepository.save(path), null);
    }

    @Transactional
    public LearningPathDto updatePath(User actor, Long id, LearningPathRequest req) {
        LearningPath path = pathRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning path not found."));
        if (!actor.hasRole(Role.ADMIN) && path.getCreator().getId() != actor.getId()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only edit your own learning paths.");
        }

        path.setTitle(req.getTitle().trim());
        path.setDescription(req.getDescription().trim());
        path.setTopic(req.getTopic() != null ? req.getTopic().trim() : "");
        if (req.getLanguage() != null && !req.getLanguage().isBlank()) {
            path.setLanguage(req.getLanguage().trim().toLowerCase(Locale.ROOT));
        }
        if (req.getLevel() != null && !req.getLevel().isBlank()) {
            path.setLevel(parseLevel(req.getLevel()));
        }
        path.getItems().clear();
        applyPathItems(path, req.getItems());
        return toDto(pathRepository.save(path), null);
    }

    @Transactional
    public void deletePath(User actor, Long id) {
        LearningPath path = pathRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning path not found."));
        if (!actor.hasRole(Role.ADMIN) && path.getCreator().getId() != actor.getId()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only delete your own learning paths.");
        }
        pathRepository.delete(path);
    }

    private void applyPathItems(LearningPath path, List<LearningPathRequest.PathItemRequest> itemRequests) {
        List<LearningPathRequest.PathItemRequest> sorted = itemRequests.stream()
                .sorted(Comparator.comparingInt(LearningPathRequest.PathItemRequest::getSequenceNo))
                .toList();

        Set<Integer> seenSeq = new HashSet<>();
        for (LearningPathRequest.PathItemRequest itemReq : sorted) {
            if (!seenSeq.add(itemReq.getSequenceNo())) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Duplicate sequence number: " + itemReq.getSequenceNo());
            }
            if (itemReq.getPrerequisiteSequenceNo() != null
                    && (itemReq.getPrerequisiteSequenceNo() >= itemReq.getSequenceNo()
                    || !seenSeq.contains(itemReq.getPrerequisiteSequenceNo()))) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Prerequisite step must exist and come before step " + itemReq.getSequenceNo());
            }
            LearningResource resource = resourceRepository.findById(itemReq.getResourceId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                            "Referenced resource not found: " + itemReq.getResourceId()));
            if (resource.getStatus() != ResourceStatus.APPROVED) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Only APPROVED resources can be added to a learning path (" + resource.getTitle() + ").");
            }
            PathItem item = PathItem.builder()
                    .learningPath(path)
                    .resource(resource)
                    .sequenceNo(itemReq.getSequenceNo())
                    .prerequisiteSequenceNo(itemReq.getPrerequisiteSequenceNo())
                    .build();
            path.getItems().add(item);
        }
    }

    private LearningPathDto toDto(LearningPath path, Enrollment enrollment) {
        List<LearningPathDto.PathItemDto> itemDtos = path.getItems().stream()
                .sorted(Comparator.comparingInt(PathItem::getSequenceNo))
                .map(item -> {
                    LearningResource res = item.getResource();
                    ResourceLanguageVariant preferred = selectPreferredVariant(res, path.getLanguage());
                    return LearningPathDto.PathItemDto.builder()
                            .id(item.getId())
                            .resourceId(res.getId())
                            .resourceTitle(res.getTitle())
                            .resourceUrl(preferred != null ? preferred.getUrl() : null)
                            .resourceFormat(preferred != null ? preferred.getFormat().name() : "TEXT")
                            .durationMinutes(res.getDurationMinutes())
                            .sequenceNo(item.getSequenceNo())
                            .prerequisiteSequenceNo(item.getPrerequisiteSequenceNo())
                            .build();
                })
                .toList();

        int totalDuration = itemDtos.stream()
                .mapToInt(i -> i.getDurationMinutes() != null ? i.getDurationMinutes() : 0)
                .sum();

        Integer completionPercent = null;
        if (enrollment != null) {
            int total = itemDtos.size();
            long done = progressRepository.countByEnrollmentIdAndStatus(enrollment.getId(), ProgressStatus.COMPLETED);
            completionPercent = total == 0 ? 0 : (int) Math.round((done * 100.0) / total);
        }

        return LearningPathDto.builder()
                .id(path.getId())
                .title(path.getTitle())
                .description(path.getDescription())
                .topic(path.getTopic())
                .language(path.getLanguage())
                .level(path.getLevel().name())
                .status(path.getStatus().name())
                .creatorId(path.getCreator() != null ? path.getCreator().getId() : null)
                .creatorName(path.getCreator() != null ? path.getCreator().getName() : "OpenPath contributor")
                .totalItems(itemDtos.size())
                .totalDurationMinutes(totalDuration)
                .items(itemDtos)
                .currentUserEnrollmentId(enrollment != null ? enrollment.getId() : null)
                .currentUserEnrollmentStatus(enrollment != null ? enrollment.getStatus().name() : null)
                .completionPercent(completionPercent)
                .createdAt(path.getCreatedAt())
                .build();
    }

    private Map<Long, Enrollment> loadEnrollmentsByPath(User user) {
        if (user == null) return Collections.emptyMap();
        return enrollmentRepository.findByUserIdOrderByEnrolledAtDesc(user.getId())
                .stream()
                .collect(Collectors.toMap(e -> e.getLearningPath().getId(), e -> e, (a, b) -> a));
    }

    private ResourceLanguageVariant selectPreferredVariant(LearningResource resource, String preferredLang) {
        List<ResourceLanguageVariant> variants = resource.getVariants();
        if (variants == null || variants.isEmpty()) {
            return null;
        }
        if (preferredLang != null && !preferredLang.isBlank()) {
            for (ResourceLanguageVariant v : variants) {
                if (preferredLang.equalsIgnoreCase(v.getLanguageCode())) {
                    return v;
                }
            }
        }
        return variants.get(0);
    }

    private ResourceLevel parseLevel(String raw) {
        try {
            return ResourceLevel.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid level: " + raw);
        }
    }
}
