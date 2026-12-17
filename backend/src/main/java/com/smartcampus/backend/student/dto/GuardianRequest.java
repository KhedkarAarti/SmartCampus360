package com.smartcampus.backend.student.dto;

import jakarta.validation.constraints.*;

public record GuardianRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Size(max = 50) String relationship,
        @NotBlank @Size(max = 25) String phone,
        @Email @Size(max = 150) String email,
        @Size(max = 100) String occupation,
        boolean primary
) {}
