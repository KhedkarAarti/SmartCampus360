package com.smartcampus.backend.student.dto;

import com.smartcampus.backend.student.entity.StudentStatus;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record StudentRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @Size(min = 8, max = 128) String password,
        Long userId,
        @NotBlank @Size(max = 40) String enrollmentNumber,
        @NotNull LocalDate admissionDate,
        @NotNull @Min(1900) Integer admissionYear,
        @NotNull Long currentProgramId,
        Long currentSemesterId,
        StudentStatus academicStatus,
        LocalDate dateOfBirth,
        @Size(max = 20) String gender,
        @Size(max = 25) String phone,
        @Size(max = 200) String addressLine1,
        @Size(max = 200) String addressLine2,
        @Size(max = 80) String city,
        @Size(max = 80) String state,
        @Size(max = 20) String postalCode
) {}
