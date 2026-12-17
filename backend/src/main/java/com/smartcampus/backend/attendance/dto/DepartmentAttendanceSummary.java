package com.smartcampus.backend.attendance.dto;

public record DepartmentAttendanceSummary(
        Long departmentId,
        String departmentName,
        long sessionsConducted,
        long presentRecords,
        long absentRecords,
        double attendancePercentage
) {
}
