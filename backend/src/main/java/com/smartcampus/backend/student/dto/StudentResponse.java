package com.smartcampus.backend.student.dto;

import com.smartcampus.backend.student.entity.StudentStatus;
import java.time.LocalDate;

public record StudentResponse(
        Long id,
        Long userId,
        String fullName,
        String email,
        boolean accountEnabled,
        String enrollmentNumber,
        LocalDate admissionDate,
        Integer admissionYear,
        Long programId,
        String programName,
        Long departmentId,
        String departmentName,
        Long semesterId,
        String semesterName,
        StudentStatus academicStatus,
        LocalDate dateOfBirth,
        String gender,
        String phone,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String postalCode
) {}
