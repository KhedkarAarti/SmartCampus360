package com.smartcampus.backend.academic.dto;

import com.smartcampus.backend.academic.entity.SubjectType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SubjectRequest(
        @NotNull(message = "Department is required.")
        Long departmentId,

        @NotBlank(message = "Subject code is required.")
        @Size(max = 30, message = "Subject code must not exceed 30 characters.")
        String code,

        @NotBlank(message = "Subject name is required.")
        @Size(max = 150, message = "Subject name must not exceed 150 characters.")
        String name,

        @NotNull(message = "Credits are required.")
        @DecimalMin(value = "0.50", message = "Credits must be at least 0.50.")
        @DecimalMax(value = "20.00", message = "Credits must not exceed 20.00.")
        BigDecimal credits,

        @NotNull(message = "Subject type is required.")
        SubjectType subjectType,

        Boolean active
) {
}
