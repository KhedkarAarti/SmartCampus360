package com.smartcampus.backend.attendance.dto;

import com.smartcampus.backend.attendance.entity.AttendanceSource;
import com.smartcampus.backend.attendance.entity.AttendanceStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record AttendanceRecordResponse(
        Long id,
        Long sessionId,
        Long studentId,
        String studentName,
        String enrollmentNumber,
        Long subjectId,
        String subjectName,
        LocalDate sessionDate,
        LocalTime startTime,
        AttendanceStatus status,
        Instant markedAt,
        AttendanceSource source,
        String remarks
) {
}
