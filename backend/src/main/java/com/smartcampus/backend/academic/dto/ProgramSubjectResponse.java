package com.smartcampus.backend.academic.dto;

import com.smartcampus.backend.academic.entity.SubjectType;

import java.math.BigDecimal;
import java.time.Instant;

public record ProgramSubjectResponse(
        Long id,
        Long programId,
        String programCode,
        String programName,
        Long subjectId,
        String subjectCode,
        String subjectName,
        BigDecimal credits,
        SubjectType subjectType,
        Integer semesterNumber,
        boolean mandatory,
        Instant createdAt
) {
}
