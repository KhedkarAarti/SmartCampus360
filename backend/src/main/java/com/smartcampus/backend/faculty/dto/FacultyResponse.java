package com.smartcampus.backend.faculty.dto;

import com.smartcampus.backend.faculty.entity.EmploymentStatus;
import java.time.LocalDate;

public record FacultyResponse(Long id, Long userId, String fullName, String email, boolean accountEnabled,
                              String employeeCode, Long departmentId, String departmentName,
                              String designation, String qualification, LocalDate joiningDate,
                              EmploymentStatus employmentStatus, String phone) {}
