package com.smartcampus.backend.faculty.dto;

import com.smartcampus.backend.faculty.entity.EmploymentStatus;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record FacultyRequest(
        @NotBlank @Size(max=120) String fullName,
        @NotBlank @Email @Size(max=150) String email,
        @Size(min=8,max=128) String password,
        Long userId,
        @NotBlank @Size(max=40) String employeeCode,
        @NotNull Long departmentId,
        @NotBlank @Size(max=80) String designation,
        @Size(max=120) String qualification,
        @NotNull LocalDate joiningDate,
        EmploymentStatus employmentStatus,
        @Size(max=25) String phone
) {}
