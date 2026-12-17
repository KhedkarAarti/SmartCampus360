package com.smartcampus.backend.attendance.dto;

import com.smartcampus.backend.attendance.entity.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ManualAttendanceRequest(
        @NotNull Long studentId,
        @NotNull AttendanceStatus status,
        @Size(max = 255) String remarks
) {
}
