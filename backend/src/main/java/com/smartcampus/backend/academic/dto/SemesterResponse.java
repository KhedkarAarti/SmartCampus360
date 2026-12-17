package com.smartcampus.backend.academic.dto;

import com.smartcampus.backend.academic.entity.SemesterStatus;

import java.time.Instant;
import java.time.LocalDate;

public record SemesterResponse(
        Long id,
        Long programId,
        String programCode,
        String programName,
        Long departmentId,
        String departmentName,
        Long academicYearId,
        String academicYearCode,
        Integer semesterNumber,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        SemesterStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
