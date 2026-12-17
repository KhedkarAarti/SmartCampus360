package com.smartcampus.backend.attendance.dto;

import jakarta.validation.constraints.NotBlank;

public record MarkAttendanceRequest(
        @NotBlank String qrPayload
) {
}
