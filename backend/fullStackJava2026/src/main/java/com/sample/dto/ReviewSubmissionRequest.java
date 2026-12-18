package com.sample.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewSubmissionRequest {
    @NotBlank(message = "Review decision is required")
    private String decision;

    private ChecklistDto checklist;
    private String comments;
}
