package com.smartcampus.backend.student.dto;

import com.smartcampus.backend.student.entity.EnrollmentStatus;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record EnrollmentRequest(
        @NotNull Long programId,
        @NotNull Long academicYearId,
        @NotNull Long semesterId,
        @NotNull LocalDate enrollmentDate,
        @NotNull EnrollmentStatus status,
        @Size(max = 255) String remarks
) {}
