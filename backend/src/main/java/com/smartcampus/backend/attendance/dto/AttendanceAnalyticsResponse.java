package com.smartcampus.backend.attendance.dto;

import java.util.List;

public record AttendanceAnalyticsResponse(
        double requiredThresholdPercentage,
        long totalClassesConducted,
        long presentCount,
        long absentCount,
        double overallAttendancePercentage,
        List<SubjectAttendanceSummary> subjects,
        List<StudentAttendanceSummary> students,
        List<DepartmentAttendanceSummary> departments
) {
}
