package com.smartcampus.backend.academic.dto;

import com.smartcampus.backend.academic.entity.AcademicYearStatus;

import java.time.Instant;
import java.time.LocalDate;

public record AcademicYearResponse(
        Long id,
        String yearCode,
        LocalDate startDate,
        LocalDate endDate,
        boolean current,
        AcademicYearStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
