package com.smartcampus.backend.academic.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ProgramSubjectRequest(
        @NotNull(message = "Program is required.")
        Long programId,

        @NotNull(message = "Subject is required.")
        Long subjectId,

        @NotNull(message = "Semester number is required.")
        @Min(value = 1, message = "Semester number must be at least 1.")
        @Max(value = 16, message = "Semester number must not exceed 16.")
        Integer semesterNumber,

        Boolean mandatory
) {
}
