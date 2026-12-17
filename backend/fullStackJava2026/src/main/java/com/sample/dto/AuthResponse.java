package com.sample.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private int id;
    private String email;
    private String role;
    private String message;
}