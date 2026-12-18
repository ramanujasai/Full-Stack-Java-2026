package com.sample.dto;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResourceDto {
    private Long id;
    private String title;
    private String topic;
    private String description;
    private String language;
    private String level;
    private String format;
    private Integer durationMinutes;
    private String url;
    private Double fileSizeMb;
    private boolean lowBandwidth;
    private String status;
    private boolean accessibilityVerified;
    private ChecklistDto selfReportedChecklist;
    private long viewCount;
    private boolean bookmarkedByCurrentUser;
    private Integer creatorId;
    private String creatorName;
    private ReviewDto review;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
