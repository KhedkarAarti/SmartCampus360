package com.smartcampus.backend.attendance.dto;

import java.time.Instant;

public record QrAttendanceResponse(String sessionCode, String token, String imageDataUrl, Instant expiresAt) {
}
