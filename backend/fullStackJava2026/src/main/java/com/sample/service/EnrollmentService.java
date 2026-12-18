package com.sample.service;

import com.sample.dto.EnrollmentDto;
import com.sample.dto.ProgressUpdateRequest;
import com.sample.entity.*;
import com.sample.exception.ApiException;
import com.sample.repos.EnrollmentRepository;
import com.sample.repos.LearningPathRepository;
import com.sample.repos.PathItemRepository;
import com.sample.repos.ProgressRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final LearningPathRepository pathRepository;
    private final PathItemRepository pathItemRepository;
    private final ProgressRepository progressRepository;
    private final NotificationService notificationService;

    public EnrollmentService(EnrollmentRepository enrollmentRepository,
                             LearningPathRepository pathRepository,
                             PathItemRepository pathItemRepository,
                             ProgressRepository progressRepository,
                             NotificationService notificationService) {
        this.enrollmentRepository = enrollmentRepository;
        this.pathRepository = pathRepository;
        this.pathItemRepository = pathItemRepository;
        this.progressRepository = progressRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public EnrollmentDto enroll(User learner, Long pathId) {
        LearningPath path = pathRepository.findById(pathId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Learning path not found."));
        if (path.getStatus() != PathStatus.PUBLISHED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot enroll in an unpublished learning path.");
        }

        if (enrollmentRepository.existsByUserIdAndLearningPathId(learner.getId(), pathId)) {
            throw new ApiException(HttpStatus.CONFLICT, "You are already enrolled in this learning path.");
        }

        Enrollment enrollment = enrollmentRepository.save(Enrollment.builder()
                .user(learner)
                .learningPath(path)
                .status(EnrollmentStatus.ENROLLED)
                .build());

        List<Progress> items = new ArrayList<>();
        for (PathItem item : path.getItems()) {
            items.add(Progress.builder()
                    .enrollment(enrollment)
                    .learner(learner)
                    .pathItem(item)
                    .status(ProgressStatus.NOT_STARTED)
                    .build());
        }
        progressRepository.saveAll(items);

        notificationService.notify(
                learner,
                "Enrolled in learning path",
                "You enrolled in \"" + path.getTitle() + "\". Start with step 1 whenever you're ready!",
                "ENROLLMENT"
        );

        return toDto(enrollment);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentDto> getMyEnrollments(User learner) {
        return enrollmentRepository.findByUserIdOrderByEnrolledAtDesc(learner.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public EnrollmentDto updateProgress(User learner, Long enrollmentId, Long pathItemId, ProgressUpdateRequest req) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enrollment not found."));
        if (enrollment.getUser().getId() != learner.getId()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only update your own learning progress.");
        }

        PathItem pathItem = pathItemRepository.findById(pathItemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Path item not found."));
        if (!pathItem.getLearningPath().getId().equals(enrollment.getLearningPath().getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Path item does not belong to this enrollment.");
        }

        ProgressStatus nextStatus;
        try {
            nextStatus = ProgressStatus.valueOf(req.getStatus().trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid progress status: " + req.getStatus());
        }

        List<Progress> allProgress = ensureProgressRows(enrollment);
        if (nextStatus == ProgressStatus.COMPLETED && pathItem.getPrerequisiteSequenceNo() != null) {
            int prereqSeq = pathItem.getPrerequisiteSequenceNo();
            boolean prereqDone = allProgress.stream()
                    .anyMatch(p -> p.getPathItem().getSequenceNo() == prereqSeq
                            && p.getStatus() == ProgressStatus.COMPLETED);
            if (!prereqDone) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Complete step " + prereqSeq + " before completing step " + pathItem.getSequenceNo() + ".");
            }
        }

        Progress target = allProgress.stream()
                .filter(p -> p.getPathItem().getId().equals(pathItemId))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Progress record not found."));

        target.setStatus(nextStatus);
        target.setCompletedAt(nextStatus == ProgressStatus.COMPLETED ? LocalDateTime.now() : null);
        progressRepository.save(target);

        long completedCount = allProgress.stream()
                .filter(p -> p.getStatus() == ProgressStatus.COMPLETED)
                .count();
        int totalCount = allProgress.size();

        EnrollmentStatus previousEnrollmentStatus = enrollment.getStatus();
        if (totalCount > 0 && completedCount == totalCount) {
            enrollment.setStatus(EnrollmentStatus.COMPLETED);
            enrollment.setCompletedAt(LocalDateTime.now());
            if (previousEnrollmentStatus != EnrollmentStatus.COMPLETED) {
                notificationService.notify(
                        learner,
                        "Learning path completed!",
                        "Congratulations — you completed all " + totalCount + " steps of \""
                                + enrollment.getLearningPath().getTitle() + "\".",
                        "PATH_COMPLETED"
                );
            }
        } else if (completedCount > 0) {
            enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
            enrollment.setCompletedAt(null);
        } else {
            enrollment.setStatus(EnrollmentStatus.ENROLLED);
            enrollment.setCompletedAt(null);
        }
        enrollmentRepository.save(enrollment);

        return toDto(enrollment);
    }

    private List<Progress> ensureProgressRows(Enrollment enrollment) {
        List<Progress> existing = progressRepository.findByEnrollmentIdOrderByPathItemSequenceNoAsc(enrollment.getId());
        Set<Long> existingItemIds = new HashSet<>();
        for (Progress p : existing) {
            existingItemIds.add(p.getPathItem().getId());
        }
        List<Progress> missing = new ArrayList<>();
        for (PathItem item : enrollment.getLearningPath().getItems()) {
            if (!existingItemIds.contains(item.getId())) {
                missing.add(Progress.builder()
                        .enrollment(enrollment)
                        .learner(enrollment.getUser())
                        .pathItem(item)
                        .status(ProgressStatus.NOT_STARTED)
                        .build());
            }
        }
        if (!missing.isEmpty()) {
            progressRepository.saveAll(missing);
            return progressRepository.findByEnrollmentIdOrderByPathItemSequenceNoAsc(enrollment.getId());
        }
        return existing;
    }

    private EnrollmentDto toDto(Enrollment enrollment) {
        List<Progress> progressList = ensureProgressRows(enrollment);
        List<EnrollmentDto.EnrollmentItemDto> itemDtos = progressList.stream()
                .sorted(Comparator.comparingInt(p -> p.getPathItem().getSequenceNo()))
                .map(p -> {
                    PathItem item = p.getPathItem();
                    LearningResource res = item.getResource();
                    String pathLang = enrollment.getLearningPath() != null ? enrollment.getLearningPath().getLanguage() : "en";
                    ResourceLanguageVariant preferred = selectPreferredVariant(res, pathLang);
                    return EnrollmentDto.EnrollmentItemDto.builder()
                            .pathItemId(item.getId())
                            .resourceId(res.getId())
                            .resourceTitle(res.getTitle())
                            .resourceUrl(preferred != null ? preferred.getUrl() : null)
                            .resourceFormat(preferred != null ? preferred.getFormat().name() : "TEXT")
                            .durationMinutes(res.getDurationMinutes())
                            .sequenceNo(item.getSequenceNo())
                            .prerequisiteSequenceNo(item.getPrerequisiteSequenceNo())
                            .status(p.getStatus().name())
                            .completedAt(p.getCompletedAt())
                            .build();
                })
                .toList();

        int total = itemDtos.size();
        int completed = (int) itemDtos.stream().filter(i -> "COMPLETED".equals(i.getStatus())).count();
        int percent = total == 0 ? 0 : (int) Math.round((completed * 100.0) / total);

        LearningPath path = enrollment.getLearningPath();
        return EnrollmentDto.builder()
                .id(enrollment.getId())
                .pathId(path.getId())
                .pathTitle(path.getTitle())
                .pathTopic(path.getTopic())
                .pathLevel(path.getLevel().name())
                .status(enrollment.getStatus().name())
                .totalItems(total)
                .completedItems(completed)
                .completionPercent(percent)
                .enrolledAt(enrollment.getEnrolledAt())
                .completedAt(enrollment.getCompletedAt())
                .items(itemDtos)
                .build();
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
}
