package com.sample.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResourceDto {
    private Long id;
    private String title;
    private String topic;
    private String description;
    private String level;
    private Integer durationMinutes;
    private boolean lowBandwidth;
    private String status;
    private boolean accessibilityVerified;
    private ChecklistDto selfReportedChecklist;
    private long viewCount;
    private boolean bookmarkedByCurrentUser;
    private Integer creatorId;
    private String creatorName;
    private List<String> availableLanguages;
    private List<VariantDto> variants;
    private ReviewDto review;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
