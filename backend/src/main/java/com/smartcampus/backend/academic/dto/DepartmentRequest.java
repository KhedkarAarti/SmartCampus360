package com.smartcampus.backend.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DepartmentRequest(
        @NotBlank(message = "Department code is required.")
        @Size(max = 20, message = "Department code must not exceed 20 characters.")
        String code,

        @NotBlank(message = "Department name is required.")
        @Size(max = 120, message = "Department name must not exceed 120 characters.")
        String name,

        @Size(max = 500, message = "Description must not exceed 500 characters.")
        String description,

        Long headUserId,

        Boolean active
) {
}
