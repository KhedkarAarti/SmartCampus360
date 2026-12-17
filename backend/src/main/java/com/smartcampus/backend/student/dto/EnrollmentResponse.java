package com.smartcampus.backend.student.dto;

import com.smartcampus.backend.student.entity.EnrollmentStatus;
import java.time.LocalDate;

public record EnrollmentResponse(Long id, Long studentId, Long programId, String programName,
                                 Long academicYearId, String academicYearCode, Long semesterId,
                                 Integer semesterNumber, LocalDate enrollmentDate,
                                 EnrollmentStatus status, String remarks) {}
