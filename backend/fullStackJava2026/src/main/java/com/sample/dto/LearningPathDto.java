package com.sample.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningPathDto {
    private Long id;
    private String title;
    private String description;
    private String topic;
    private String language;
    private String level;
    private String status;
    private Integer creatorId;
    private String creatorName;
    private int totalItems;
    private int totalDurationMinutes;
    private List<PathItemDto> items;
    private Long currentUserEnrollmentId;
    private String currentUserEnrollmentStatus;
    private Integer completionPercent;
    private LocalDateTime createdAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PathItemDto {
        private Long id;
        private Long resourceId;
        private String resourceTitle;
        private String resourceUrl;
        private String resourceFormat;
        private Integer durationMinutes;
        private int sequenceNo;
        private Integer prerequisiteSequenceNo;
    }
}
