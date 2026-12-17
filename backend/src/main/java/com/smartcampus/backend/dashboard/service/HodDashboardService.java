package com.smartcampus.backend.dashboard.service;

import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.academic.repository.SubjectRepository;
import com.smartcampus.backend.dashboard.dto.HodDashboardResponse;
import com.smartcampus.backend.dashboard.dto.HodStudentDistributionRow;
import com.smartcampus.backend.faculty.entity.EmploymentStatus;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HodDashboardService {
    private final CurrentUserService currentUser;
    private final DepartmentRepository departments;
    private final StudentRepository students;
    private final FacultyRepository faculty;
    private final AcademicProgramRepository programs;
    private final SubjectRepository subjects;
    private final AcademicYearRepository academicYears;
    private final SemesterRepository semesters;

    public HodDashboardService(
            CurrentUserService currentUser,
            DepartmentRepository departments,
            StudentRepository students,
            FacultyRepository faculty,
            AcademicProgramRepository programs,
            SubjectRepository subjects,
            AcademicYearRepository academicYears,
            SemesterRepository semesters
    ) {
        this.currentUser = currentUser;
        this.departments = departments;
        this.students = students;
        this.faculty = faculty;
        this.programs = programs;
        this.subjects = subjects;
        this.academicYears = academicYears;
        this.semesters = semesters;
    }

    @Transactional(readOnly = true)
    public HodDashboardResponse getDashboard() {
        Long departmentId = currentUser.requireHodDepartmentId();
        Department department = departments.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assigned department was not found."));
        AcademicYear currentYear = academicYears.findByCurrentTrue().orElse(null);

        List<HodStudentDistributionRow> rows = students.findDashboardDistributionByDepartmentId(departmentId);
        Map<Long, ProgramCount> programCounts = new LinkedHashMap<>();
        List<HodDashboardResponse.SemesterStudentDistribution> semesterCounts = new ArrayList<>();
        for (HodStudentDistributionRow row : rows) {
            programCounts.computeIfAbsent(row.programId(), ignored -> new ProgramCount(row.programName()))
                    .add(row.studentCount());
            semesterCounts.add(new HodDashboardResponse.SemesterStudentDistribution(
                    row.programId(),
                    row.programName(),
                    row.semesterId(),
                    row.semesterName(),
                    row.semesterNumber(),
                    row.studentCount()
            ));
        }

        List<HodDashboardResponse.CurrentSemesterSummary> currentSemesters = currentYear == null
                ? List.of()
                : semesters.findByAcademicYearIdAndProgramDepartmentId(currentYear.getId(), departmentId).stream()
                .map(semester -> new HodDashboardResponse.CurrentSemesterSummary(
                        semester.getId(),
                        semester.getProgram().getId(),
                        semester.getProgram().getName(),
                        semester.getSemesterNumber(),
                        semester.getName(),
                        semester.getStatus().name(),
                        semester.getStartDate(),
                        semester.getEndDate()
                ))
                .toList();

        List<HodDashboardResponse.ProgramStudentDistribution> programDistribution = programCounts.entrySet().stream()
                .map(entry -> new HodDashboardResponse.ProgramStudentDistribution(
                        entry.getKey(), entry.getValue().name, entry.getValue().students))
                .toList();

        HodDashboardResponse.AcademicYearSummary yearSummary = currentYear == null
                ? null
                : new HodDashboardResponse.AcademicYearSummary(
                        currentYear.getId(), currentYear.getYearCode(),
                        currentYear.getStartDate(), currentYear.getEndDate());

        return new HodDashboardResponse(
                department.getId(),
                department.getCode(),
                department.getName(),
                students.countByCurrentProgram_Department_Id(departmentId),
                students.countByAcademicStatusAndCurrentProgram_Department_Id(StudentStatus.ACTIVE, departmentId),
                faculty.countByDepartmentId(departmentId),
                faculty.countByDepartmentIdAndEmploymentStatus(departmentId, EmploymentStatus.ACTIVE),
                programs.countByDepartmentId(departmentId),
                subjects.countByDepartmentId(departmentId),
                yearSummary,
                currentSemesters,
                programDistribution,
                semesterCounts
        );
    }

    private static final class ProgramCount {
        private final String name;
        private long students;

        private ProgramCount(String name) {
            this.name = name;
        }

        private void add(long count) {
            students += count;
        }
    }
}
