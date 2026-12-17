package com.smartcampus.backend.dashboard.dto;

import java.time.LocalDate;
import java.util.List;

public record HodDashboardResponse(
        Long departmentId,
        String departmentCode,
        String departmentName,
        long totalStudents,
        long activeStudents,
        long totalFaculty,
        long activeFaculty,
        long totalPrograms,
        long totalSubjects,
        AcademicYearSummary currentAcademicYear,
        List<CurrentSemesterSummary> currentSemesters,
        List<ProgramStudentDistribution> studentsByProgram,
        List<SemesterStudentDistribution> studentsBySemester
) {
    public record AcademicYearSummary(Long id, String yearCode, LocalDate startDate, LocalDate endDate) {}

    public record CurrentSemesterSummary(
            Long id,
            Long programId,
            String programName,
            Integer semesterNumber,
            String name,
            String status,
            LocalDate startDate,
            LocalDate endDate
    ) {}

    public record ProgramStudentDistribution(Long programId, String programName, long studentCount) {}

    public record SemesterStudentDistribution(
            Long programId,
            String programName,
            Long semesterId,
            String semesterName,
            Integer semesterNumber,
            long studentCount
    ) {}
}
