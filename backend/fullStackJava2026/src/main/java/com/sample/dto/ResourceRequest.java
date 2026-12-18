package com.sample.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResourceRequest {
    @NotBlank(message = "Resource title is required")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "Topic is required")
    @Size(max = 120)
    private String topic;

    private String description;

    @NotBlank(message = "Language is required")
    private String language;

    @NotBlank(message = "Level is required")
    private String level;

    @NotBlank(message = "Format is required")
    private String format;

    @NotNull(message = "Duration in minutes is required")
    @Min(value = 1, message = "Duration must be at least 1 minute")
    private Integer durationMinutes;

    @NotBlank(message = "Resource URL is required")
    @Size(max = 1000)
    private String url;

    @DecimalMin(value = "0.0", message = "File size cannot be negative")
    private Double fileSizeMb;

    private boolean lowBandwidth;
    private boolean saveAsDraft;
    private ChecklistDto checklist;
}
