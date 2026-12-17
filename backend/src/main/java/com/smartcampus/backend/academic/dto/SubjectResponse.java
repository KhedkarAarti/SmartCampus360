package com.smartcampus.backend.academic.dto;

import com.smartcampus.backend.academic.entity.SubjectType;

import java.math.BigDecimal;
import java.time.Instant;

public record SubjectResponse(
        Long id,
        Long departmentId,
        String departmentCode,
        String departmentName,
        String code,
        String name,
        BigDecimal credits,
        SubjectType subjectType,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
