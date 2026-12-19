package com.sample.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileUpdateRequest {
    @NotBlank(message = "Full name is required")
    @Size(max = 120, message = "Name must be 120 characters or fewer")
    private String name;

    @Size(max = 16, message = "Preferred language must be 16 characters or fewer")
    private String preferredLanguage;
}
