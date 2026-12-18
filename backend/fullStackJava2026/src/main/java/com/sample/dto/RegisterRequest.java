package com.sample.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {
    @NotBlank(message = "Full name is required")
    @Size(max = 120, message = "Name must be 120 characters or fewer")
    private String name;

    @Email(message = "Please enter a valid email address")
    @NotBlank(message = "Email is required")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 120, message = "Password must be at least 6 characters")
    private String password;

    private String role;

    private List<String> roles;

    private String preferredLanguage;

    public RegisterRequest(String name, String email, String password, String role, String preferredLanguage) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.preferredLanguage = preferredLanguage;
    }
}
