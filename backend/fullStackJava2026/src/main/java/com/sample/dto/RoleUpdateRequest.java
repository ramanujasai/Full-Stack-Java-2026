package com.sample.dto;

import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoleUpdateRequest {
    private String role;
    private List<String> roles;

    public RoleUpdateRequest(String role) {
        this.role = role;
    }
}
