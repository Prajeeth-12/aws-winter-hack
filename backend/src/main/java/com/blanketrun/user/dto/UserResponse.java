package com.blanketrun.user.dto;

import com.blanketrun.user.entity.Role;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String fullName,
        String phone,
        Role role,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
