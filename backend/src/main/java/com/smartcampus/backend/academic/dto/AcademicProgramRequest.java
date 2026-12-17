package com.smartcampus.backend.academic.dto;

import com.smartcampus.backend.academic.entity.DegreeLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AcademicProgramRequest(
        @NotNull(message = "Department is required.")
        Long departmentId,

        @NotBlank(message = "Program code is required.")
        @Size(max = 30, message = "Program code must not exceed 30 characters.")
        String code,

        @NotBlank(message = "Program name is required.")
        @Size(max = 150, message = "Program name must not exceed 150 characters.")
        String name,

        @NotNull(message = "Degree level is required.")
        DegreeLevel degreeLevel,

        @NotNull(message = "Duration in years is required.")
        @Min(value = 1, message = "Duration must be at least 1 year.")
        @Max(value = 8, message = "Duration must not exceed 8 years.")
        Integer durationYears,

        @NotNull(message = "Total semesters is required.")
        @Min(value = 1, message = "Total semesters must be at least 1.")
        @Max(value = 16, message = "Total semesters must not exceed 16.")
        Integer totalSemesters,

        Boolean active
) {
}
