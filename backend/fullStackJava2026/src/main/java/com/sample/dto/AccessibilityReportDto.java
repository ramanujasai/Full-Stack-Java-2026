package com.sample.dto;

import lombok.*;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccessibilityReportDto {
    private long totalResources;
    private long approvedResources;
    private long pendingReviewResources;
    private long rejectedResources;
    private long accessibilityVerifiedResources;
    private long totalVariants;
    private long lowBandwidthResources;
    private long lowBandwidthVariants;
    private long publishedPaths;
    private long totalEnrollments;
    private long completedEnrollments;
    private Map<String, Long> languageCounts;
    private Map<String, Long> formatCounts;
    private Map<String, Long> levelCounts;
}
