package com.smartcampus.backend.placement;

import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.placement.dto.PlacementDtos.ApplicationRequest;
import com.smartcampus.backend.placement.dto.PlacementDtos.ApplicationStatusRequest;
import com.smartcampus.backend.placement.dto.PlacementDtos.CompanyRequest;
import com.smartcampus.backend.placement.dto.PlacementDtos.PlacementResultRequest;
import com.smartcampus.backend.placement.entity.*;
import com.smartcampus.backend.placement.repository.*;
import com.smartcampus.backend.placement.service.PlacementAccessService;
import com.smartcampus.backend.placement.service.PlacementService;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PlacementServiceTest {

    private CompanyRepository companies;
    private JobPostingRepository jobs;
    private PlacementDriveRepository drives;
    private PlacementApplicationRepository applications;
    private PlacementResultRepository results;
    private PlacementApplicationHistoryRepository history;
    private StudentPlacementProfileRepository profiles;
    private StudentRepository students;
    private DepartmentRepository departments;
    private AcademicProgramRepository programs;
    private AcademicYearRepository years;
    private UserRepository users;
    private PlacementAccessService access;
    private PlacementService service;

    @BeforeEach
    void setUp() {
        companies = mock(CompanyRepository.class);
        jobs = mock(JobPostingRepository.class);
        drives = mock(PlacementDriveRepository.class);
        applications = mock(PlacementApplicationRepository.class);
        results = mock(PlacementResultRepository.class);
        history = mock(PlacementApplicationHistoryRepository.class);
        profiles = mock(StudentPlacementProfileRepository.class);
        students = mock(StudentRepository.class);
        departments = mock(DepartmentRepository.class);
        programs = mock(AcademicProgramRepository.class);
        years = mock(AcademicYearRepository.class);
        users = mock(UserRepository.class);
        access = mock(PlacementAccessService.class);
        service = new PlacementService(companies, jobs, drives, applications, results, history,
                profiles, students, departments, programs, years, users, access);
    }

    @Test
    void duplicateCompanyNameIsRejectedBeforeInsert() {
        when(access.isManager()).thenReturn(true);
        when(companies.existsByNameIgnoreCase("Example Labs")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createCompany(new CompanyRequest(
                "Example Labs", null, "Technology", null, null, null, null, null)));
        verify(companies, never()).save(any());
    }

    @Test
    void nonPlacementRoleCannotManageCompanies() {
        doThrow(new ForbiddenOperationException("Not a placement manager."))
                .when(access).requireManager();

        assertThrows(ForbiddenOperationException.class,
                () -> service.listCompanies(null, null, org.springframework.data.domain.Pageable.unpaged()));
        verifyNoInteractions(companies);
    }

    @Test
    void duplicateStudentApplicationIsRejected() {
        prepareEligibleStudent(8.0, 7.0);
        when(applications.existsByJobPostingIdAndStudentId(4L, 10L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.apply(new ApplicationRequest(4L, null)));
        verify(applications, never()).save(any());
    }

    @Test
    void studentBelowMinimumGpaCannotApply() {
        prepareEligibleStudent(6.5, 7.0);
        when(applications.existsByJobPostingIdAndStudentId(4L, 10L)).thenReturn(false);

        assertThrows(ForbiddenOperationException.class, () -> service.apply(new ApplicationRequest(4L, null)));
        verify(applications, never()).save(any());
    }

    @Test
    void expiredDeadlineRejectsApplication() {
        prepareEligibleStudent(8.0, 7.0);
        when(jobs.findById(4L)).thenReturn(Optional.of(job(Instant.now().minusSeconds(1))));

        assertThrows(ConflictException.class, () -> service.apply(new ApplicationRequest(4L, null)));
        verify(applications, never()).save(any());
    }

    @Test
    void invalidApplicationTransitionIsRejected() {
        when(access.isManager()).thenReturn(true);
        PlacementApplication application = new PlacementApplication();
        application.setId(12L);
        application.setStage(ApplicationStage.APPLIED);
        when(applications.findById(12L)).thenReturn(Optional.of(application));

        assertThrows(ConflictException.class, () -> service.updateApplicationStatus(
                12L, new ApplicationStatusRequest(ApplicationStage.SELECTED, null, "Skip stages")));
        verify(applications, never()).save(any());
        verify(history, never()).save(any());
    }

    @Test
    void studentCannotReadAnotherStudentsApplication() {
        when(access.role()).thenReturn(RoleName.STUDENT);
        when(access.studentId()).thenReturn(11L);
        Student owner = new Student();
        owner.setId(10L);
        PlacementApplication application = new PlacementApplication();
        application.setId(12L);
        application.setStudent(owner);
        when(applications.findById(12L)).thenReturn(Optional.of(application));

        assertThrows(ForbiddenOperationException.class, () -> service.getApplication(12L));
    }

    @Test
    void resultCannotBeRecordedBeforeStudentIsSelected() {
        when(access.isManager()).thenReturn(true);
        PlacementApplication application = new PlacementApplication();
        application.setId(12L);
        application.setStage(ApplicationStage.INTERVIEW);
        when(applications.findById(12L)).thenReturn(Optional.of(application));

        assertThrows(ConflictException.class, () -> service.saveResult(new PlacementResultRequest(
                12L, null, new BigDecimal("8.50"), OfferStatus.OFFERED,
                LocalDate.of(2026, 12, 14), null)));
        verify(results, never()).save(any());
    }

    @Test
    void terminalDriveCannotBeReopened() {
        when(access.isManager()).thenReturn(true);
        PlacementDrive drive = new PlacementDrive();
        drive.setId(6L);
        drive.setStatus(PlacementDriveStatus.COMPLETED);
        when(drives.findById(6L)).thenReturn(Optional.of(drive));

        assertThrows(ConflictException.class,
                () -> service.setDriveStatus(6L, PlacementDriveStatus.IN_PROGRESS));
        verify(drives, never()).save(any());
    }

    private void prepareEligibleStudent(double gpa, double minimumGpa) {
        when(access.role()).thenReturn(RoleName.STUDENT);
        when(access.userId()).thenReturn(90L);
        Student student = new Student();
        student.setId(10L);
        student.setAcademicStatus(StudentStatus.ACTIVE);
        AcademicProgram program = new AcademicProgram();
        program.setId(20L);
        program.setActive(true);
        Department department = new Department();
        department.setId(30L);
        program.setDepartment(department);
        student.setCurrentProgram(program);
        when(students.findByUserId(90L)).thenReturn(Optional.of(student));
        Company company = new Company();
        company.setId(3L);
        company.setActive(true);
        JobPosting job = job(Instant.now().plusSeconds(3600));
        job.setCompany(company);
        job.setMinCgpa(BigDecimal.valueOf(minimumGpa));
        when(jobs.findById(4L)).thenReturn(Optional.of(job));
        StudentPlacementProfile profile = new StudentPlacementProfile();
        profile.setStudentId(10L);
        profile.setCumulativeGpa(BigDecimal.valueOf(gpa));
        profile.setActiveBacklogs(0);
        when(profiles.findById(10L)).thenReturn(Optional.of(profile));
    }

    private JobPosting job(Instant deadline) {
        JobPosting job = new JobPosting();
        job.setId(4L);
        job.setStatus(JobPostingStatus.OPEN);
        job.setApplicationDeadline(deadline);
        job.setEligibleDepartments(new java.util.HashSet<>());
        job.setEligiblePrograms(new java.util.HashSet<>());
        job.setMaxActiveBacklogs(0);
        Company company = new Company();
        company.setId(3L);
        company.setActive(true);
        job.setCompany(company);
        return job;
    }
}
