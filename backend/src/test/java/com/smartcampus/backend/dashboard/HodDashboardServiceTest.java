package com.smartcampus.backend.dashboard;

import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.academic.repository.SubjectRepository;
import com.smartcampus.backend.dashboard.dto.HodStudentDistributionRow;
import com.smartcampus.backend.dashboard.service.HodDashboardService;
import com.smartcampus.backend.faculty.entity.EmploymentStatus;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HodDashboardServiceTest {
    @Mock private CurrentUserService currentUser;
    @Mock private DepartmentRepository departments;
    @Mock private StudentRepository students;
    @Mock private FacultyRepository faculty;
    @Mock private AcademicProgramRepository programs;
    @Mock private SubjectRepository subjects;
    @Mock private AcademicYearRepository academicYears;
    @Mock private SemesterRepository semesters;

    private HodDashboardService service;

    @BeforeEach
    void setUp() {
        service = new HodDashboardService(
                currentUser, departments, students, faculty, programs, subjects, academicYears, semesters);
    }

    @Test
    void dashboardQueriesOnlyTheAuthenticatedHodsDepartment() {
        Long departmentId = 42L;
        Department department = new Department();
        department.setId(departmentId);
        department.setCode("CSE");
        department.setName("Computer Engineering");
        when(currentUser.requireHodDepartmentId()).thenReturn(departmentId);
        when(departments.findById(departmentId)).thenReturn(Optional.of(department));
        when(academicYears.findByCurrentTrue()).thenReturn(Optional.empty());
        when(students.findDashboardDistributionByDepartmentId(departmentId)).thenReturn(List.of(
                new HodStudentDistributionRow(3L, "Computer Engineering", 12L, "Semester 1", 1, 15L),
                new HodStudentDistributionRow(3L, "Computer Engineering", 13L, "Semester 2", 2, 10L),
                new HodStudentDistributionRow(8L, "Computer Engineering (Data)", null, null, null, 4L)
        ));
        when(students.countByCurrentProgram_Department_Id(departmentId)).thenReturn(29L);
        when(students.countByAcademicStatusAndCurrentProgram_Department_Id(StudentStatus.ACTIVE, departmentId))
                .thenReturn(27L);
        when(faculty.countByDepartmentId(departmentId)).thenReturn(6L);
        when(faculty.countByDepartmentIdAndEmploymentStatus(departmentId, EmploymentStatus.ACTIVE)).thenReturn(5L);
        when(programs.countByDepartmentId(departmentId)).thenReturn(2L);
        when(subjects.countByDepartmentId(departmentId)).thenReturn(11L);

        var result = service.getDashboard();

        assertThat(result.departmentId()).isEqualTo(departmentId);
        assertThat(result.totalStudents()).isEqualTo(29L);
        assertThat(result.activeStudents()).isEqualTo(27L);
        assertThat(result.totalFaculty()).isEqualTo(6L);
        assertThat(result.totalPrograms()).isEqualTo(2L);
        assertThat(result.totalSubjects()).isEqualTo(11L);
        assertThat(result.studentsByProgram())
                .extracting(com.smartcampus.backend.dashboard.dto.HodDashboardResponse.ProgramStudentDistribution::studentCount)
                .containsExactly(25L, 4L);
        assertThat(result.studentsBySemester()).hasSize(3);

        verify(currentUser).requireHodDepartmentId();
        verify(students).findDashboardDistributionByDepartmentId(departmentId);
        verify(students).countByCurrentProgram_Department_Id(departmentId);
        verify(students).countByAcademicStatusAndCurrentProgram_Department_Id(StudentStatus.ACTIVE, departmentId);
        verify(faculty).countByDepartmentId(departmentId);
        verify(faculty).countByDepartmentIdAndEmploymentStatus(departmentId, EmploymentStatus.ACTIVE);
        verify(programs).countByDepartmentId(departmentId);
        verify(subjects).countByDepartmentId(departmentId);
    }
}
