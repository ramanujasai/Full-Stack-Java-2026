package com.sample.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResourceRequest {
    @NotBlank(message = "Resource title is required")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "Topic is required")
    @Size(max = 120)
    private String topic;

    private String description;

    @NotBlank(message = "Level is required")
    private String level;

    @Min(value = 1, message = "Duration must be at least 1 minute")
    @JsonAlias("duration_minutes")
    private Integer durationMinutes;

    @JsonAlias("low_bandwidth")
    private Boolean lowBandwidth;

    @JsonAlias("save_as_draft")
    private Boolean saveAsDraft;

    private ChecklistDto checklist;

    @NotEmpty(message = "At least one language variant is required")
    private List<@Valid VariantRequest> variants;

    public boolean isLowBandwidth() {
        return Boolean.TRUE.equals(lowBandwidth);
    }

    public boolean isSaveAsDraft() {
        return Boolean.TRUE.equals(saveAsDraft);
    }
}
