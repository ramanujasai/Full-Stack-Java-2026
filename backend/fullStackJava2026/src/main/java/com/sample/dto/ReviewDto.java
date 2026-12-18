package com.sample.dto;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewDto {
    private Long id;
    private Long resourceId;
    private String resourceTitle;
    private Integer reviewerId;
    private String reviewerName;
    private String decision;
    private ChecklistDto verifiedChecklist;
    private String comments;
    private LocalDateTime reviewedAt;
}
