package com.sample.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserStatusRequest {
    private boolean active;
}
