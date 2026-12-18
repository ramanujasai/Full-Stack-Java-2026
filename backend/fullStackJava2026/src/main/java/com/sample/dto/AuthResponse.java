package com.sample.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {
    private String token;
    private int id;
    private String name;
    private String email;
    private String role;
    private String preferredLanguage;
    private String message;

    public AuthResponse(String token, int id, String email, String role, String message) {
        this.token = token;
        this.id = id;
        this.email = email;
        this.role = role;
        this.message = message;
    }
}
