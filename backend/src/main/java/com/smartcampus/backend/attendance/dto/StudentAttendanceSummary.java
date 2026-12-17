package com.smartcampus.backend.attendance.dto;

public record StudentAttendanceSummary(
        Long studentId,
        String studentName,
        String enrollmentNumber,
        double requiredThresholdPercentage,
        long classesConducted,
        long classesAttended,
        double attendancePercentage,
        long additionalConsecutiveClassesToReachThreshold,
        boolean atRisk
) {
}
