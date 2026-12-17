package com.smartcampus.backend.attendance.dto;

public record SubjectAttendanceSummary(
        Long subjectId,
        String subjectName,
        long classesConducted,
        long presentRecords,
        long absentRecords,
        double attendancePercentage
) {
}
