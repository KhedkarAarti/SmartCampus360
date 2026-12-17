package com.smartcampus.backend.academic.dto;

import java.time.Instant;

public record DepartmentResponse(
        Long id,
        String code,
        String name,
        String description,
        Long headUserId,
        String headUserName,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
