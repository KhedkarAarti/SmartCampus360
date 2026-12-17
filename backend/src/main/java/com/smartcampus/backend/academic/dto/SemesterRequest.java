package com.smartcampus.backend.academic.dto;

import com.smartcampus.backend.academic.entity.SemesterStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record SemesterRequest(
        @NotNull(message = "Academic program is required.")
        Long programId,

        @NotNull(message = "Academic year is required.")
        Long academicYearId,

        @NotNull(message = "Semester number is required.")
        @Min(value = 1, message = "Semester number must be at least 1.")
        @Max(value = 16, message = "Semester number must not exceed 16.")
        Integer semesterNumber,

        @NotBlank(message = "Semester name is required.")
        @Size(max = 60, message = "Semester name must not exceed 60 characters.")
        String name,

        @NotNull(message = "Start date is required.")
        LocalDate startDate,

        @NotNull(message = "End date is required.")
        LocalDate endDate,

        @NotNull(message = "Status is required.")
        SemesterStatus status
) {
}
