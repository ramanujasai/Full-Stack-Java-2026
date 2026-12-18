package com.sample.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrollmentDto {
    private Long id;
    private Long pathId;
    private String pathTitle;
    private String pathTopic;
    private String pathLevel;
    private String status;
    private int totalItems;
    private int completedItems;
    private int completionPercent;
    private LocalDateTime enrolledAt;
    private LocalDateTime completedAt;
    private List<EnrollmentItemDto> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EnrollmentItemDto {
        private Long pathItemId;
        private Long resourceId;
        private String resourceTitle;
        private String resourceUrl;
        private String resourceFormat;
        private Integer durationMinutes;
        private int sequenceNo;
        private Integer prerequisiteSequenceNo;
        private String status;
        private LocalDateTime completedAt;
    }
}
