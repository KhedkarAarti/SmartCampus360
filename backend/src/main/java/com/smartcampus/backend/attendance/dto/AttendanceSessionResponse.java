package com.smartcampus.backend.attendance.dto;

import com.smartcampus.backend.attendance.entity.AttendanceSessionStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record AttendanceSessionResponse(
        Long id,
        String sessionCode,
        Long programId,
        String programName,
        Long semesterId,
        Integer semesterNumber,
        Long subjectId,
        String subjectCode,
        String subjectName,
        Long facultyId,
        String facultyName,
        Long classroomId,
        String classroomName,
        LocalDate sessionDate,
        LocalTime startTime,
        LocalTime endTime,
        AttendanceSessionStatus status,
        Instant qrExpiresAt,
        long presentCount,
        long absentCount
) {
}
