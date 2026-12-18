package com.sample.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoleUpdateRequest {
    @NotBlank(message = "Role is required")
    private String role;
}
