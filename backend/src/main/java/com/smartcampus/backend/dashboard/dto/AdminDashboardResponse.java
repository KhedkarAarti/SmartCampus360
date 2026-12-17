package com.smartcampus.backend.dashboard.dto;

import com.smartcampus.backend.student.dto.DepartmentStudentCount;
import com.smartcampus.backend.student.dto.EnrollmentYearCount;

import java.util.List;

public record AdminDashboardResponse(
        long totalStudents,
        long activeStudents,
        long totalFaculty,
        long activeFaculty,
        long totalDepartments,
        long totalAcademicPrograms,
        long totalUsers,
        long activeUsers,
        List<DepartmentStudentCount> studentsByDepartment,
        List<EnrollmentYearCount> enrollmentsByAcademicYear,
        List<RecentAcademicActivity> recentActivities
) {}
