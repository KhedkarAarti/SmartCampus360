package com.smartcampus.backend.academic.dto;

import com.smartcampus.backend.academic.entity.DegreeLevel;

import java.time.Instant;

public record AcademicProgramResponse(
        Long id,
        Long departmentId,
        String departmentCode,
        String departmentName,
        String code,
        String name,
        DegreeLevel degreeLevel,
        Integer durationYears,
        Integer totalSemesters,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
