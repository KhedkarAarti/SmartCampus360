package com.smartcampus.backend.user.dto;

import com.smartcampus.backend.user.entity.RoleName;

import java.time.Instant;

public record SuperAdminUserResponse(
        Long id,
        String fullName,
        String email,
        RoleName role,
        boolean enabled,
        boolean accountNonLocked,
        Instant createdAt
) {}
