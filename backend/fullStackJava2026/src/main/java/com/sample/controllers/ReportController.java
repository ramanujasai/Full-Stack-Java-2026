package com.sample.controllers;

import com.sample.dto.AccessibilityReportDto;
import com.sample.entity.EnrollmentStatus;
import com.sample.entity.PathStatus;
import com.sample.entity.ResourceStatus;
import com.sample.repos.EnrollmentRepository;
import com.sample.repos.LearningPathRepository;
import com.sample.repos.LearningResourceRepository;
import com.sample.repos.ResourceLanguageVariantRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('REVIEWER', 'ADMIN')")
public class ReportController {

    private final LearningResourceRepository resourceRepository;
    private final ResourceLanguageVariantRepository variantRepository;
    private final LearningPathRepository pathRepository;
    private final EnrollmentRepository enrollmentRepository;

    @Value("${app.resource.low-bandwidth-max-mb:10.0}")
    private double lowBandwidthMaxMb = 10.0;

    public ReportController(LearningResourceRepository resourceRepository,
                            ResourceLanguageVariantRepository variantRepository,
                            LearningPathRepository pathRepository,
                            EnrollmentRepository enrollmentRepository) {
        this.resourceRepository = resourceRepository;
        this.variantRepository = variantRepository;
        this.pathRepository = pathRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @GetMapping("/accessibility")
    public ResponseEntity<AccessibilityReportDto> getAccessibilityReport() {
        Map<String, Long> languageCounts = new LinkedHashMap<>();
        for (Object[] row : variantRepository.countVariantsByLanguageForStatus(ResourceStatus.APPROVED)) {
            languageCounts.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        Map<String, Long> formatCounts = new LinkedHashMap<>();
        for (Object[] row : variantRepository.countVariantsByFormatForStatus(ResourceStatus.APPROVED)) {
            formatCounts.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        Map<String, Long> levelCounts = new LinkedHashMap<>();
        for (Object[] row : resourceRepository.countByLevelForStatus(ResourceStatus.APPROVED)) {
            levelCounts.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        AccessibilityReportDto report = AccessibilityReportDto.builder()
                .totalResources(resourceRepository.count())
                .approvedResources(resourceRepository.countByStatus(ResourceStatus.APPROVED))
                .pendingReviewResources(resourceRepository.countByStatus(ResourceStatus.PENDING_REVIEW))
                .rejectedResources(resourceRepository.countByStatus(ResourceStatus.REJECTED))
                .accessibilityVerifiedResources(resourceRepository.countByStatusAndAccessibilityVerifiedTrue(ResourceStatus.APPROVED))
                .totalVariants(variantRepository.countByResourceStatus(ResourceStatus.APPROVED))
                .lowBandwidthResources(variantRepository.countLowBandwidthResources(ResourceStatus.APPROVED, lowBandwidthMaxMb))
                .lowBandwidthVariants(variantRepository.countLowBandwidthVariants(ResourceStatus.APPROVED, lowBandwidthMaxMb))
                .publishedPaths(pathRepository.countByStatus(PathStatus.PUBLISHED))
                .totalEnrollments(enrollmentRepository.count())
                .completedEnrollments(enrollmentRepository.countByStatus(EnrollmentStatus.COMPLETED))
                .languageCounts(languageCounts)
                .formatCounts(formatCounts)
                .levelCounts(levelCounts)
                .build();

        return ResponseEntity.ok(report);
    }
}
