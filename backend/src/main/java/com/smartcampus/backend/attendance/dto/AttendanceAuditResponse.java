package com.smartcampus.backend.attendance.dto;

import com.smartcampus.backend.attendance.entity.AttendanceStatus;

import java.time.Instant;

public record AttendanceAuditResponse(
        Long id,
        AttendanceStatus previousStatus,
        AttendanceStatus newStatus,
        Long changedByUserId,
        Instant changedAt,
        String reason
) {
}
