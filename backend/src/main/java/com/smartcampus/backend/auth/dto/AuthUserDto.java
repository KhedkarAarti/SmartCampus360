package com.smartcampus.backend.auth.dto;

import com.smartcampus.backend.user.entity.RoleName;

/**
 * Safe authenticated user profile DTO (never exposes password hashes).
 */
public record AuthUserDto(
        Long id,
        String email,
        String fullName,
        RoleName role,
        String departmentName
) {
}
