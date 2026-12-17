package com.smartcampus.backend.attendance.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record AttendanceSessionRequest(
        @NotNull Long subjectId,
        @NotNull Long facultyId,
        @NotNull Long semesterId,
        Long classroomId,
        @NotNull LocalDate sessionDate,
        @NotNull LocalTime startTime
) {
}
