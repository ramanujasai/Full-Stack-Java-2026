package com.sample.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminUserDto {
    private int id;
    private String name;
    private String email;
    private String role;
    private List<String> roles;
    private String preferredLanguage;
    private boolean active;
    private LocalDateTime createdAt;
}
