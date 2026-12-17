package com.smartcampus.backend.academic.dto;

import com.smartcampus.backend.academic.entity.AcademicYearStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AcademicYearRequest(
        @NotBlank(message = "Academic year code is required.")
        @Size(max = 20, message = "Academic year code must not exceed 20 characters.")
        String yearCode,

        @NotNull(message = "Start date is required.")
        LocalDate startDate,

        @NotNull(message = "End date is required.")
        LocalDate endDate,

        Boolean current,

        @NotNull(message = "Status is required.")
        AcademicYearStatus status
) {
}
