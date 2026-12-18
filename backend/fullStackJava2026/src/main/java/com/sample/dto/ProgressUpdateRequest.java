package com.sample.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProgressUpdateRequest {
    @NotBlank(message = "Progress status is required")
    private String status;
}
