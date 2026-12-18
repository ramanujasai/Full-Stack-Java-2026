package com.sample.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LearningPathRequest {
    @NotBlank(message = "Path title is required")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "Description is required")
    private String description;

    private String topic;
    private String language;
    private String level;
    private String status;

    @NotEmpty(message = "At least one resource item is required")
    @Valid
    private List<PathItemRequest> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PathItemRequest {
        @NotNull(message = "Resource ID is required")
        private Long resourceId;

        @Min(value = 1, message = "Sequence number must be >= 1")
        private int sequenceNo;

        private Integer prerequisiteSequenceNo;
    }
}
