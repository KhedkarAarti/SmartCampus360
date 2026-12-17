package com.smartcampus.backend.placement.service;

import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.placement.dto.PlacementDtos.*;
import com.smartcampus.backend.placement.entity.*;
import com.smartcampus.backend.placement.repository.*;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class PlacementService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final Set<OfferStatus> PLACED_OFFER_STATUSES =
            Set.of(OfferStatus.OFFERED, OfferStatus.ACCEPTED);

    private final CompanyRepository companies;
    private final JobPostingRepository jobs;
    private final PlacementDriveRepository drives;
    private final PlacementApplicationRepository applications;
    private final PlacementResultRepository results;
    private final PlacementApplicationHistoryRepository history;
    private final StudentPlacementProfileRepository profiles;
    private final StudentRepository students;
    private final DepartmentRepository departments;
    private final AcademicProgramRepository programs;
    private final AcademicYearRepository academicYears;
    private final UserRepository users;
    private final PlacementAccessService access;

    public PlacementService(
            CompanyRepository companies,
            JobPostingRepository jobs,
            PlacementDriveRepository drives,
            PlacementApplicationRepository applications,
            PlacementResultRepository results,
            PlacementApplicationHistoryRepository history,
            StudentPlacementProfileRepository profiles,
            StudentRepository students,
            DepartmentRepository departments,
            AcademicProgramRepository programs,
            AcademicYearRepository academicYears,
            UserRepository users,
            PlacementAccessService access
    ) {
        this.companies = companies;
        this.jobs = jobs;
        this.drives = drives;
        this.applications = applications;
        this.results = results;
        this.history = history;
        this.profiles = profiles;
        this.students = students;
        this.departments = departments;
        this.programs = programs;
        this.academicYears = academicYears;
        this.users = users;
        this.access = access;
    }

    public PagedResponse<CompanyResponse> listCompanies(String search, Boolean active, Pageable pageable) {
        access.requireManager();
        List<CompanyResponse> filtered = companies.findAll().stream()
                .filter(company -> active == null || company.isActive() == active)
                .filter(company -> search == null || search.isBlank()
                        || company.getName().toLowerCase().contains(search.trim().toLowerCase())
                        || company.getIndustry().toLowerCase().contains(search.trim().toLowerCase()))
                .sorted(Comparator.comparing(Company::getName, String.CASE_INSENSITIVE_ORDER))
                .map(this::companyResponse)
                .toList();
        return PagedResponse.from(page(filtered, pageable));
    }

    public CompanyResponse getCompany(Long companyId) {
        access.requireManager();
        return companyResponse(company(companyId));
    }

    public CompanyProfileResponse companyProfile(Long companyId) {
        access.requireManager();
        Company company = company(companyId);
        List<JobPosting> companyJobs = jobs.findAll().stream()
                .filter(job -> job.getCompany().getId().equals(companyId))
                .sorted(Comparator.comparing(JobPosting::getCreatedAt).reversed())
                .toList();
        Set<Long> jobIds = companyJobs.stream().map(JobPosting::getId).collect(Collectors.toSet());
        List<PlacementApplication> companyApplications = applications.findAll().stream()
                .filter(application -> jobIds.contains(application.getJobPosting().getId()))
                .toList();
        Set<Long> applicationIds = companyApplications.stream()
                .map(PlacementApplication::getId).collect(Collectors.toSet());
        Set<Long> placedStudentIds = results.findAll().stream()
                .filter(result -> applicationIds.contains(result.getApplication().getId()))
                .filter(result -> PLACED_OFFER_STATUSES.contains(result.getOfferStatus()))
                .map(result -> result.getApplication().getStudent().getId())
                .collect(Collectors.toSet());
        List<JobResponse> recentJobs = companyJobs.stream().limit(10).map(this::jobResponse).toList();
        return new CompanyProfileResponse(
                companyResponse(company), companyJobs.size(), companyApplications.size(),
                placedStudentIds.size(), recentJobs);
    }

    public PlacementLookups lookups() {
        access.requireManager();
        return new PlacementLookups(
                companies.findAll().stream().filter(Company::isActive)
                        .sorted(Comparator.comparing(Company::getName, String.CASE_INSENSITIVE_ORDER))
                        .map(company -> new CompanyLookup(company.getId(), company.getName())).toList(),
                departments.findAll().stream().filter(Department::isActive)
                        .sorted(Comparator.comparing(Department::getName, String.CASE_INSENSITIVE_ORDER))
                        .map(department -> new DepartmentLookup(department.getId(), department.getName())).toList(),
                programs.findAll().stream().filter(AcademicProgram::isActive)
                        .sorted(Comparator.comparing(AcademicProgram::getName, String.CASE_INSENSITIVE_ORDER))
                        .map(program -> new ProgramLookup(program.getId(), program.getName(),
                                program.getDepartment().getId(), program.getDepartment().getName())).toList(),
                academicYears.findAll().stream()
                        .sorted(Comparator.comparing(AcademicYear::getStartDate).reversed())
                        .map(year -> new AcademicYearLookup(year.getId(), year.getYearCode())).toList());
    }

    public CompanyResponse createCompany(CompanyRequest request) {
        access.requireManager();
        validateWebsite(request.website());
        String normalizedName = request.name().trim();
        if (companies.existsByNameIgnoreCase(normalizedName)) {
            throw new ConflictException("A company with this name already exists.");
        }
        String registrationNumber = trimToNull(request.registrationNumber());
        if (registrationNumber != null && companies.existsByRegistrationNumberIgnoreCase(registrationNumber)) {
            throw new ConflictException("A company with this registration number already exists.");
        }
        Company company = new Company();
        copyCompany(request, company);
        return companyResponse(companies.save(company));
    }

    public CompanyResponse updateCompany(Long companyId, CompanyRequest request) {
        access.requireManager();
        validateWebsite(request.website());
        Company company = company(companyId);
        companies.findByNameIgnoreCase(request.name().trim())
                .filter(existing -> !existing.getId().equals(companyId))
                .ifPresent(existing -> { throw new ConflictException("A company with this name already exists."); });
        String registrationNumber = trimToNull(request.registrationNumber());
        if (registrationNumber != null && companies.existsByRegistrationNumberIgnoreCase(registrationNumber)
                && (company.getRegistrationNumber() == null
                || !company.getRegistrationNumber().equalsIgnoreCase(registrationNumber))) {
            throw new ConflictException("A company with this registration number already exists.");
        }
        copyCompany(request, company);
        return companyResponse(companies.save(company));
    }

    public CompanyResponse setCompanyActive(Long companyId, boolean active) {
        access.requireManager();
        Company company = company(companyId);
        company.setActive(active);
        if (!active) {
            jobs.findAll().stream()
                    .filter(job -> job.getCompany().getId().equals(companyId))
                    .filter(job -> job.getStatus() == JobPostingStatus.OPEN)
                    .forEach(job -> job.setStatus(JobPostingStatus.CLOSED));
        }
        return companyResponse(companies.save(company));
    }

    public PagedResponse<JobResponse> listJobs(String search, JobPostingStatus status, Pageable pageable) {
        access.requirePlacementReader();
        List<JobPosting> matching = jobs.findAllBy(Pageable.unpaged()).getContent().stream()
                .filter(job -> status == null || job.getStatus() == status)
                .filter(this::inDepartmentScope)
                .filter(job -> search == null || search.isBlank()
                        || job.getJobTitle().toLowerCase().contains(search.trim().toLowerCase())
                        || job.getCompany().getName().toLowerCase().contains(search.trim().toLowerCase()))
                .sorted(Comparator.comparing(JobPosting::getCreatedAt).reversed())
                .toList();
        return PagedResponse.from(page(matching, pageable).map(this::jobResponse));
    }

    public JobResponse getJob(Long jobId) {
        JobPosting job = job(jobId);
        if (access.isManager()) {
            return jobResponse(job);
        }
        access.requirePlacementReader();
        requireJobDepartmentAccess(job);
        return jobResponse(job);
    }

    public JobResponse createJob(JobRequest request) {
        access.requireManager();
        JobPosting job = new JobPosting();
        applyJobRequest(request, job);
        return jobResponse(jobs.save(job));
    }

    public JobResponse updateJob(Long jobId, JobRequest request) {
        access.requireManager();
        JobPosting job = job(jobId);
        applyJobRequest(request, job);
        return jobResponse(jobs.save(job));
    }

    public JobResponse setJobStatus(Long jobId, JobPostingStatus status) {
        access.requireManager();
        JobPosting job = job(jobId);
        if (status == JobPostingStatus.OPEN && !job.getCompany().isActive()) {
            throw new ConflictException("An inactive company cannot have open job postings.");
        }
        if (status == JobPostingStatus.OPEN && !job.getApplicationDeadline().isAfter(Instant.now())) {
            throw new ConflictException("The application deadline must be in the future to open this job.");
        }
        job.setStatus(status);
        return jobResponse(jobs.save(job));
    }

    public PagedResponse<EligibleJobResponse> eligibleJobs(Pageable pageable) {
        Student student = currentStudent();
        List<EligibleJobResponse> eligible = jobs.findAllBy(Pageable.unpaged()).getContent().stream()
                .filter(job -> job.getStatus() == JobPostingStatus.OPEN)
                .filter(job -> job.getCompany().isActive())
                .filter(job -> job.getApplicationDeadline().isAfter(Instant.now()))
                .filter(job -> !applications.existsByJobPostingIdAndStudentId(job.getId(), student.getId()))
                .map(job -> new Eligibility(job, student, profiles.findById(student.getId()).orElse(null)))
                .filter(eligibility -> eligibility.reasons().isEmpty())
                .sorted(Comparator.comparing(item -> item.job().getApplicationDeadline()))
                .map(eligibility -> new EligibleJobResponse(jobResponse(eligibility.job()), true, List.of()))
                .toList();
        return PagedResponse.from(page(eligible, pageable));
    }

    public EligibleJobResponse checkJobEligibility(Long jobId) {
        Student student = currentStudent();
        JobPosting job = job(jobId);
        if (job.getStatus() != JobPostingStatus.OPEN || !job.getCompany().isActive()
                || !job.getApplicationDeadline().isAfter(Instant.now())) {
            throw new ResourceNotFoundException("Active job opportunity was not found.");
        }
        Eligibility eligibility = new Eligibility(
                job, student, profiles.findById(student.getId()).orElse(null));
        List<String> reasons = new ArrayList<>(eligibility.reasons());
        if (applications.existsByJobPostingIdAndStudentId(jobId, student.getId())) {
            reasons.add("You have already applied for this job.");
        }
        return new EligibleJobResponse(jobResponse(job), reasons.isEmpty(), reasons);
    }

    public List<DriveResponse> drivesForEligibleStudentJob(Long jobId) {
        Student student = currentStudent();
        JobPosting job = job(jobId);
        Eligibility eligibility = new Eligibility(job, student, profiles.findById(student.getId()).orElse(null));
        if (!eligibility.reasons().isEmpty()) {
            throw new ResourceNotFoundException("Eligible job opportunity was not found.");
        }
        if (applications.existsByJobPostingIdAndStudentId(jobId, student.getId())) {
            throw new ResourceNotFoundException("Eligible job opportunity was not found.");
        }
        return drives.findByJobPostingId(jobId).stream()
                .filter(drive -> drive.getStatus() != PlacementDriveStatus.CANCELLED
                        && drive.getStatus() != PlacementDriveStatus.COMPLETED)
                .map(this::driveResponse)
                .toList();
    }

    public PagedResponse<DriveResponse> listDrives(PlacementDriveStatus status, Pageable pageable) {
        access.requirePlacementReader();
        List<PlacementDrive> matching = drives.findAll().stream()
                .filter(drive -> status == null || drive.getStatus() == status)
                .filter(drive -> inDepartmentScope(drive.getJobPosting()))
                .sorted(Comparator.comparing(PlacementDrive::getDriveDate).reversed())
                .toList();
        return PagedResponse.from(page(matching, pageable).map(this::driveResponse));
    }

    public DriveResponse getDrive(Long driveId) {
        access.requirePlacementReader();
        PlacementDrive drive = drive(driveId);
        requireJobDepartmentAccess(drive.getJobPosting());
        return driveResponse(drive);
    }

    public DriveResponse createDrive(DriveRequest request) {
        access.requireManager();
        validateDriveRequest(request);
        JobPosting job = job(request.jobPostingId());
        if (job.getStatus() == JobPostingStatus.CANCELLED || job.getStatus() == JobPostingStatus.CLOSED) {
            throw new ConflictException("A drive cannot be created for a closed or cancelled job.");
        }
        PlacementDrive drive = new PlacementDrive();
        copyDrive(request, drive, job);
        return driveResponse(drives.save(drive));
    }

    public DriveResponse updateDrive(Long driveId, DriveRequest request) {
        access.requireManager();
        validateDriveRequest(request);
        PlacementDrive drive = drive(driveId);
        JobPosting job = job(request.jobPostingId());
        if (applications.countByPlacementDriveId(driveId) > 0
                && !drive.getJobPosting().getId().equals(job.getId())) {
            throw new ConflictException("A drive with existing registrations cannot be moved to another job.");
        }
        copyDrive(request, drive, job);
        return driveResponse(drives.save(drive));
    }

    public DriveResponse setDriveStatus(Long driveId, PlacementDriveStatus nextStatus) {
        access.requireManager();
        PlacementDrive drive = drive(driveId);
        PlacementDriveStatus current = drive.getStatus();
        boolean valid = switch (current) {
            case SCHEDULED -> nextStatus == PlacementDriveStatus.IN_PROGRESS
                    || nextStatus == PlacementDriveStatus.CANCELLED;
            case IN_PROGRESS -> nextStatus == PlacementDriveStatus.COMPLETED
                    || nextStatus == PlacementDriveStatus.CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
        if (!valid) {
            throw new ConflictException("This placement drive status transition is not permitted.");
        }
        drive.setStatus(nextStatus);
        return driveResponse(drives.save(drive));
    }

    public PagedResponse<EligibleStudentResponse> eligibleStudents(Long driveId, Pageable pageable) {
        access.requirePlacementReader();
        PlacementDrive drive = drive(driveId);
        requireJobDepartmentAccess(drive.getJobPosting());
        Long scopedDepartmentId = access.scopedDepartmentId();
        List<EligibleStudentResponse> eligible = students.findAll().stream()
                .filter(student -> scopedDepartmentId == null
                        || student.getCurrentProgram().getDepartment().getId().equals(scopedDepartmentId))
                .filter(student -> new Eligibility(drive.getJobPosting(), student,
                        profiles.findById(student.getId()).orElse(null)).reasons().isEmpty())
                .sorted(Comparator.comparing(student -> student.getUser().getFullName(),
                        String.CASE_INSENSITIVE_ORDER))
                .map(this::eligibleStudentResponse)
                .toList();
        return PagedResponse.from(page(eligible, pageable));
    }

    public StudentEligibilityResponse getStudentEligibility(Long studentId) {
        access.requireManager();
        Student student = student(studentId);
        StudentPlacementProfile profile = profiles.findById(studentId).orElse(null);
        return eligibilityProfileResponse(student, profile);
    }

    public PagedResponse<StudentEligibilityResponse> listStudentEligibility(String search, Pageable pageable) {
        access.requireManager();
        List<StudentEligibilityResponse> matching = students.findAll().stream()
                .filter(student -> search == null || search.isBlank()
                        || student.getUser().getFullName().toLowerCase().contains(search.trim().toLowerCase())
                        || student.getEnrollmentNumber().toLowerCase().contains(search.trim().toLowerCase()))
                .sorted(Comparator.comparing(student -> student.getUser().getFullName(),
                        String.CASE_INSENSITIVE_ORDER))
                .map(student -> eligibilityProfileResponse(
                        student, profiles.findById(student.getId()).orElse(null)))
                .toList();
        return PagedResponse.from(page(matching, pageable));
    }

    public StudentEligibilityResponse updateStudentEligibility(
            Long studentId, StudentEligibilityRequest request
    ) {
        access.requireManager();
        Student student = student(studentId);
        StudentPlacementProfile profile = profiles.findById(studentId).orElseGet(StudentPlacementProfile::new);
        profile.setStudentId(studentId);
        profile.setCumulativeGpa(request.cumulativeGpa());
        profile.setActiveBacklogs(request.activeBacklogs());
        profile.setVerifiedBy(user(access.userId()));
        profile.setVerifiedAt(Instant.now());
        profiles.save(profile);
        return eligibilityProfileResponse(student, profile);
    }

    public PagedResponse<ApplicationResponse> listApplications(Long driveId, Pageable pageable) {
        access.requirePlacementReader();
        List<PlacementApplication> matching;
        if (driveId != null) {
            PlacementDrive drive = drive(driveId);
            requireJobDepartmentAccess(drive.getJobPosting());
            matching = applications.findByPlacementDriveId(driveId, Pageable.unpaged()).getContent().stream()
                    .filter(this::inDepartmentScope)
                    .toList();
        } else {
            matching = applications.findAllBy(Pageable.unpaged()).getContent().stream()
                    .filter(this::inDepartmentScope)
                    .toList();
        }
        matching = matching.stream()
                .sorted(Comparator.comparing(PlacementApplication::getAppliedAt).reversed())
                .toList();
        return PagedResponse.from(page(matching, pageable).map(this::applicationResponse));
    }

    public PagedResponse<ApplicationResponse> myApplications(Pageable pageable) {
        Long studentId = access.studentId();
        Page<PlacementApplication> page = applications.findByStudentId(studentId, pageable);
        return PagedResponse.from(page.map(this::applicationResponse));
    }

    public ApplicationResponse apply(ApplicationRequest request) {
        Student student = currentStudent();
        JobPosting job = job(request.jobPostingId());
        if (job.getStatus() != JobPostingStatus.OPEN || !job.getCompany().isActive()) {
            throw new ConflictException("This job is not currently accepting applications.");
        }
        if (!job.getApplicationDeadline().isAfter(Instant.now())) {
            throw new ConflictException("The application deadline has passed.");
        }
        if (applications.existsByJobPostingIdAndStudentId(job.getId(), student.getId())) {
            throw new ConflictException("You have already applied for this job.");
        }
        Eligibility eligibility = new Eligibility(job, student, profiles.findById(student.getId()).orElse(null));
        if (!eligibility.reasons().isEmpty()) {
            throw new ForbiddenOperationException("You are not eligible to apply for this job.");
        }
        PlacementDrive drive = selectApplicationDrive(job, request.placementDriveId());
        PlacementApplication application = new PlacementApplication();
        application.setJobPosting(job);
        application.setStudent(student);
        application.setPlacementDrive(drive);
        application.setStage(ApplicationStage.APPLIED);
        application.setAppliedAt(Instant.now());
        application.setRemarks(null);
        PlacementApplication saved = applications.save(application);
        appendHistory(saved, null, ApplicationStage.APPLIED, null, "Application submitted.");
        return applicationResponse(saved);
    }

    public ApplicationResponse getApplication(Long applicationId) {
        PlacementApplication application = application(applicationId);
        if (access.role() == com.smartcampus.backend.user.entity.RoleName.STUDENT) {
            assertOwner(application);
        } else {
            access.requirePlacementReader();
            access.requireDepartmentAccess(application.getStudent().getCurrentProgram().getDepartment().getId());
        }
        return applicationResponse(application);
    }

    public ApplicationResponse updateApplicationStatus(
            Long applicationId, ApplicationStatusRequest request
    ) {
        PlacementApplication application = application(applicationId);
        ApplicationStage previous = application.getStage();
        String selectionStage = trimToNull(request.selectionStage());

        if (!access.isManager()) {
            if (access.role() != com.smartcampus.backend.user.entity.RoleName.STUDENT) {
                throw new ForbiddenOperationException("Only placement managers or the applicant may change status.");
            }
            assertOwner(application);
            if (request.stage() != ApplicationStage.WITHDRAWN
                    || previous != ApplicationStage.APPLIED
                    || !canWithdraw(application)) {
                throw new ConflictException("This application can no longer be withdrawn.");
            }
            selectionStage = null;
        } else {
            validateManagerTransition(application, request.stage(), selectionStage);
        }

        application.setStage(request.stage());
        application.setCurrentSelectionStage(selectionStage);
        application.setRemarks(trimToNull(request.reason()));
        PlacementApplication saved = applications.save(application);
        appendHistory(saved, previous, request.stage(), selectionStage, request.reason());
        return applicationResponse(saved);
    }

    public List<ApplicationHistoryResponse> applicationHistory(Long applicationId) {
        PlacementApplication application = application(applicationId);
        if (access.role() == com.smartcampus.backend.user.entity.RoleName.STUDENT) {
            assertOwner(application);
        } else {
            access.requirePlacementReader();
            access.requireDepartmentAccess(application.getStudent().getCurrentProgram().getDepartment().getId());
        }
        return history.findByApplicationIdOrderByModifiedAtDesc(applicationId).stream()
                .map(entry -> new ApplicationHistoryResponse(
                        entry.getId(), entry.getPreviousStage(), entry.getNewStage(),
                        entry.getSelectionStage(), entry.getModifiedBy().getId(),
                        entry.getModifiedBy().getFullName(), entry.getModifiedAt(), entry.getReason()))
                .toList();
    }

    public PagedResponse<PlacementResultResponse> listResults(Pageable pageable) {
        Page<PlacementResult> resultPage;
        if (access.role() == com.smartcampus.backend.user.entity.RoleName.STUDENT) {
            resultPage = results.findByApplicationStudentId(access.studentId(), pageable);
        } else {
            access.requirePlacementReader();
            List<PlacementResult> matching = results.findAll().stream()
                    .filter(result -> inDepartmentScope(result.getApplication()))
                    .sorted(Comparator.comparing(PlacementResult::getOfferDate).reversed())
                    .toList();
            return PagedResponse.from(page(matching, pageable).map(this::resultResponse));
        }
        return PagedResponse.from(resultPage.map(this::resultResponse));
    }

    public PlacementResultResponse saveResult(PlacementResultRequest request) {
        access.requireManager();
        PlacementApplication application = application(request.applicationId());
        if (application.getStage() != ApplicationStage.SELECTED) {
            throw new ConflictException("A placement result can only be recorded for a selected application.");
        }
        if (request.joiningDate() != null && request.joiningDate().isBefore(request.offerDate())) {
            throw new ConflictException("Joining date cannot precede the offer date.");
        }
        PlacementDrive drive = request.placementDriveId() == null
                ? application.getPlacementDrive()
                : drive(request.placementDriveId());
        if (drive != null && !drive.getJobPosting().getId().equals(application.getJobPosting().getId())) {
            throw new ConflictException("The selected drive does not belong to this application's job.");
        }
        PlacementResult result = results.findByApplicationId(application.getId())
                .orElseGet(PlacementResult::new);
        result.setApplication(application);
        result.setPlacementDrive(drive);
        result.setOfferedCtcLpa(request.offeredCtcLpa());
        result.setOfferStatus(request.offerStatus());
        result.setOfferDate(request.offerDate());
        result.setJoiningDate(request.joiningDate());
        return resultResponse(results.save(result));
    }

    public PlacementAnalytics analytics() {
        access.requirePlacementReader();
        Long scopedDepartment = access.scopedDepartmentId();
        List<Student> scopeStudents = students.findAll().stream()
                .filter(student -> student.getAcademicStatus() == StudentStatus.ACTIVE)
                .filter(student -> scopedDepartment == null
                        || student.getCurrentProgram().getDepartment().getId().equals(scopedDepartment))
                .toList();
        Set<Long> studentIds = scopeStudents.stream().map(Student::getId).collect(Collectors.toSet());
        List<PlacementApplication> scopeApplications = applications.findAll().stream()
                .filter(application -> scopedDepartment == null
                        || application.getStudent().getCurrentProgram().getDepartment().getId()
                        .equals(scopedDepartment))
                .toList();
        Set<Long> applicationIds = scopeApplications.stream()
                .map(PlacementApplication::getId).collect(Collectors.toSet());
        List<PlacementResult> scopeResults = results.findAll().stream()
                .filter(result -> applicationIds.contains(result.getApplication().getId()))
                .filter(result -> PLACED_OFFER_STATUSES.contains(result.getOfferStatus()))
                .toList();
        Set<Long> placedStudentIds = scopeResults.stream()
                .map(result -> result.getApplication().getStudent().getId())
                .filter(studentIds::contains)
                .collect(Collectors.toSet());
        long denominator = scopeStudents.size();
        BigDecimal percentage = denominator == 0 ? ZERO
                : BigDecimal.valueOf(placedStudentIds.size())
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);

        List<Company> companyList = companies.findAll();
        long activeJobCount = jobs.findAll().stream()
                .filter(job -> job.getStatus() == JobPostingStatus.OPEN)
                .filter(job -> job.getCompany().isActive())
                .filter(job -> job.getApplicationDeadline().isAfter(Instant.now()))
                .filter(job -> scopedDepartment == null || inDepartmentScope(job))
                .count();

        Map<Long, Long> studentCounts = scopeStudents.stream().collect(Collectors.groupingBy(
                student -> student.getCurrentProgram().getDepartment().getId(), Collectors.counting()));
        Map<Long, Set<Long>> placedByDepartment = new HashMap<>();
        for (PlacementResult result : scopeResults) {
            Student student = result.getApplication().getStudent();
            Long departmentId = student.getCurrentProgram().getDepartment().getId();
            if (studentIds.contains(student.getId())) {
                placedByDepartment.computeIfAbsent(departmentId, ignored -> new HashSet<>()).add(student.getId());
            }
        }
        Map<Long, Department> departmentById = departments.findAll().stream()
                .collect(Collectors.toMap(Department::getId, Function.identity()));
        List<DepartmentPlacementCount> departmentCounts = studentCounts.entrySet().stream()
                .map(entry -> new DepartmentPlacementCount(
                        entry.getKey(),
                        departmentById.get(entry.getKey()).getName(),
                        entry.getValue(),
                        placedByDepartment.getOrDefault(entry.getKey(), Set.of()).size()))
                .sorted(Comparator.comparing(DepartmentPlacementCount::departmentName))
                .toList();

        Map<Long, Long> companyApplications = scopeApplications.stream().collect(Collectors.groupingBy(
                application -> application.getJobPosting().getCompany().getId(), Collectors.counting()));
        Map<Long, Set<Long>> companySelected = new HashMap<>();
        for (PlacementResult result : scopeResults) {
            Long companyId = result.getApplication().getJobPosting().getCompany().getId();
            companySelected.computeIfAbsent(companyId, ignored -> new HashSet<>())
                    .add(result.getApplication().getId());
        }
        Map<Long, Company> companyById = companyList.stream()
                .collect(Collectors.toMap(Company::getId, Function.identity()));
        List<CompanyPlacementCount> companyCounts = companyApplications.entrySet().stream()
                .map(entry -> new CompanyPlacementCount(
                        entry.getKey(), companyById.get(entry.getKey()).getName(),
                        entry.getValue(), companySelected.getOrDefault(entry.getKey(), Set.of()).size()))
                .sorted(Comparator.comparing(CompanyPlacementCount::selected).reversed())
                .toList();

        Map<Long, Set<Long>> selectedByDrive = new HashMap<>();
        for (PlacementResult result : scopeResults) {
            if (result.getPlacementDrive() != null) {
                selectedByDrive.computeIfAbsent(result.getPlacementDrive().getId(), ignored -> new HashSet<>())
                        .add(result.getApplication().getId());
            }
        }
        List<DrivePerformance> drivePerformance = drives.findAll().stream()
                .filter(drive -> scopedDepartment == null || inDepartmentScope(drive.getJobPosting()))
                .map(drive -> new DrivePerformance(
                        drive.getId(), drive.getDriveName(), drive.getJobPosting().getCompany().getName(),
                        drive.getDriveDate(), scopeApplications.stream()
                        .filter(application -> application.getPlacementDrive() != null
                                && application.getPlacementDrive().getId().equals(drive.getId())).count(),
                        selectedByDrive.getOrDefault(drive.getId(), Set.of()).size()))
                .sorted(Comparator.comparing(DrivePerformance::driveDate).reversed())
                .toList();

        List<BigDecimal> packages = scopeResults.stream()
                .map(PlacementResult::getOfferedCtcLpa).filter(Objects::nonNull).toList();
        BigDecimal averagePackage = packages.isEmpty() ? ZERO : packages.stream()
                .reduce(ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(packages.size()), 2, RoundingMode.HALF_UP);
        BigDecimal maximumPackage = packages.stream().max(BigDecimal::compareTo).orElse(ZERO);

        long registeredCompanyCount = scopedDepartment == null
                ? companyList.size()
                : jobs.findAll().stream().filter(this::inDepartmentScope)
                .map(job -> job.getCompany().getId()).distinct().count();
        return new PlacementAnalytics(
                registeredCompanyCount, activeJobCount, scopeApplications.size(), placedStudentIds.size(),
                denominator, percentage, averagePackage, maximumPackage,
                departmentCounts, companyCounts, drivePerformance,
                "Distinct students with an OFFERED or ACCEPTED result divided by active students in scope.");
    }

    private void copyCompany(CompanyRequest request, Company company) {
        company.setName(request.name().trim());
        company.setRegistrationNumber(trimToNull(request.registrationNumber()));
        company.setIndustry(request.industry().trim());
        company.setWebsite(trimToNull(request.website()));
        company.setLocation(trimToNull(request.location()));
        company.setContactName(trimToNull(request.contactName()));
        company.setContactEmail(trimToNull(request.contactEmail()));
        company.setContactPhone(trimToNull(request.contactPhone()));
    }

    private void applyJobRequest(JobRequest request, JobPosting job) {
        Company company = company(request.companyId());
        if (!company.isActive() && request.status() == JobPostingStatus.OPEN) {
            throw new ConflictException("An inactive company cannot have an open job posting.");
        }
        if (request.status() == JobPostingStatus.OPEN && !request.applicationDeadline().isAfter(Instant.now())) {
            throw new ConflictException("The application deadline must be in the future to open this job.");
        }
        if (request.salaryMinLpa() != null && request.salaryMaxLpa() != null
                && request.salaryMinLpa().compareTo(request.salaryMaxLpa()) > 0) {
            throw new ConflictException("Minimum salary cannot exceed maximum salary.");
        }
        AcademicYear year = academicYears.findById(request.academicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year was not found."));
        List<Department> departmentList = departments.findAllById(request.eligibleDepartmentIds());
        List<AcademicProgram> programList = programs.findAllById(request.eligibleProgramIds());
        if (departmentList.size() != Set.copyOf(request.eligibleDepartmentIds()).size()
                || programList.size() != Set.copyOf(request.eligibleProgramIds()).size()) {
            throw new ResourceNotFoundException("One or more eligible departments or programs were not found.");
        }
        for (AcademicProgram program : programList) {
            if (!departmentList.isEmpty()
                    && departmentList.stream().noneMatch(department ->
                    department.getId().equals(program.getDepartment().getId()))) {
                throw new ConflictException("Each eligible program must belong to an eligible department.");
            }
        }
        job.setCompany(company);
        job.setAcademicYear(year);
        job.setJobTitle(request.jobTitle().trim());
        job.setJobDescription(request.jobDescription().trim());
        job.setJobType(request.jobType());
        job.setRequiredSkills(trimToNull(request.requiredSkills()));
        job.setEligibilityCriteria(trimToNull(request.eligibilityCriteria()));
        job.setMinCgpa(request.minCgpa());
        job.setMaxActiveBacklogs(request.maxActiveBacklogs());
        job.setSalaryMinLpa(request.salaryMinLpa());
        job.setSalaryMaxLpa(request.salaryMaxLpa());
        job.setLocation(trimToNull(request.location()));
        job.setApplicationDeadline(request.applicationDeadline());
        job.setStatus(request.status());
        job.setEligibleDepartments(new HashSet<>(departmentList));
        job.setEligiblePrograms(new HashSet<>(programList));
    }

    private void validateDriveRequest(DriveRequest request) {
        if (!request.registrationOpensAt().isBefore(request.registrationClosesAt())) {
            throw new ConflictException("Registration opening time must be before closing time.");
        }
        if (request.registrationClosesAt().atZone(java.time.ZoneOffset.UTC).toLocalDate()
                .isAfter(request.driveDate())) {
            throw new ConflictException("Drive registration must close before or on the drive date.");
        }
        List<String> stages = request.selectionStages().stream().map(String::trim).toList();
        if (stages.stream().anyMatch(String::isBlank)
                || stages.stream().map(String::toLowerCase).distinct().count() != stages.size()) {
            throw new ConflictException("Selection stage names must be non-empty and unique.");
        }
    }

    private void copyDrive(DriveRequest request, PlacementDrive drive, JobPosting job) {
        drive.setJobPosting(job);
        drive.setDriveName(request.driveName().trim());
        drive.setDriveDate(request.driveDate());
        drive.setVenue(trimToNull(request.venue()));
        drive.setMode(request.mode());
        drive.setStatus(request.status());
        drive.setRegistrationOpensAt(request.registrationOpensAt());
        drive.setRegistrationClosesAt(request.registrationClosesAt());
        drive.setSelectionStages(request.selectionStages().stream().map(String::trim).toList());
    }

    private PlacementDrive selectApplicationDrive(JobPosting job, Long driveId) {
        List<PlacementDrive> jobDrives = drives.findByJobPostingId(job.getId()).stream()
                .filter(drive -> drive.getStatus() != PlacementDriveStatus.CANCELLED
                        && drive.getStatus() != PlacementDriveStatus.COMPLETED)
                .toList();
        PlacementDrive selected;
        if (driveId != null) {
            selected = drive(driveId);
            if (!selected.getJobPosting().getId().equals(job.getId())) {
                throw new ConflictException("The selected drive is not associated with this job.");
            }
        } else if (jobDrives.size() == 1) {
            selected = jobDrives.getFirst();
        } else if (jobDrives.size() > 1) {
            throw new ConflictException("Select which placement drive you are registering for.");
        } else {
            return null;
        }
        Instant now = Instant.now();
        if (selected.getRegistrationOpensAt() != null && now.isBefore(selected.getRegistrationOpensAt())) {
            throw new ConflictException("Registration for this placement drive has not opened.");
        }
        if (selected.getRegistrationClosesAt() != null && now.isAfter(selected.getRegistrationClosesAt())) {
            throw new ConflictException("Registration for this placement drive has closed.");
        }
        return selected;
    }

    private void validateManagerTransition(
            PlacementApplication application, ApplicationStage next, String selectionStage
    ) {
        ApplicationStage current = application.getStage();
        boolean valid = switch (current) {
            case APPLIED -> next == ApplicationStage.SHORTLISTED || next == ApplicationStage.REJECTED;
            case SHORTLISTED -> next == ApplicationStage.INTERVIEW || next == ApplicationStage.REJECTED;
            case INTERVIEW -> next == ApplicationStage.INTERVIEW
                    || next == ApplicationStage.SELECTED || next == ApplicationStage.REJECTED;
            case SELECTED, REJECTED, WITHDRAWN -> false;
        };
        if (!valid) {
            throw new ConflictException("This application status transition is not permitted.");
        }
        if (next == ApplicationStage.INTERVIEW) {
            PlacementDrive drive = application.getPlacementDrive();
            if (drive == null || selectionStage == null || drive.getSelectionStages().stream()
                    .noneMatch(stage -> stage.equalsIgnoreCase(selectionStage))) {
                throw new ConflictException("Select a configured interview stage for this placement drive.");
            }
            int nextIndex = indexOfIgnoreCase(drive.getSelectionStages(), selectionStage);
            if (current == ApplicationStage.INTERVIEW) {
                int currentIndex = indexOfIgnoreCase(drive.getSelectionStages(),
                        application.getCurrentSelectionStage());
                if (nextIndex <= currentIndex) {
                    throw new ConflictException("Interview stages must advance in their configured order.");
                }
            } else if (nextIndex != 0) {
                throw new ConflictException("The first configured selection stage must be used first.");
            }
        } else if (selectionStage != null) {
            throw new ConflictException("Selection stage is only valid for an interview status.");
        }
    }

    private boolean canWithdraw(PlacementApplication application) {
        if (application.getPlacementDrive() != null
                && application.getPlacementDrive().getRegistrationClosesAt() != null) {
            return !Instant.now().isAfter(application.getPlacementDrive().getRegistrationClosesAt());
        }
        return application.getJobPosting().getApplicationDeadline().isAfter(Instant.now());
    }

    private void appendHistory(
            PlacementApplication application, ApplicationStage previous, ApplicationStage next,
            String selectionStage, String reason
    ) {
        PlacementApplicationHistory entry = new PlacementApplicationHistory();
        entry.setApplication(application);
        entry.setPreviousStage(previous == null ? null : previous.name());
        entry.setNewStage(next.name());
        entry.setSelectionStage(selectionStage);
        entry.setModifiedBy(user(access.userId()));
        entry.setModifiedAt(Instant.now());
        entry.setReason(trimToNull(reason));
        history.save(entry);
    }

    private Eligibility eligibility(Student student, JobPosting job) {
        return new Eligibility(job, student, profiles.findById(student.getId()).orElse(null));
    }

    private boolean inDepartmentScope(JobPosting job) {
        Long departmentId = access.scopedDepartmentId();
        if (departmentId == null) {
            return true;
        }
        boolean hasExplicitScope = !job.getEligibleDepartments().isEmpty() || !job.getEligiblePrograms().isEmpty();
        return !hasExplicitScope || job.getEligibleDepartments().stream()
                .anyMatch(department -> department.getId().equals(departmentId))
                || job.getEligiblePrograms().stream()
                .anyMatch(program -> program.getDepartment().getId().equals(departmentId));
    }

    private boolean inDepartmentScope(PlacementApplication application) {
        Long departmentId = access.scopedDepartmentId();
        return departmentId == null || departmentId.equals(
                application.getStudent().getCurrentProgram().getDepartment().getId());
    }

    private void requireJobDepartmentAccess(JobPosting job) {
        if (!inDepartmentScope(job)) {
            throw new ForbiddenOperationException(
                    "Placement information is restricted to your assigned department.");
        }
    }

    private Long departmentId(JobPosting job) {
        return job.getEligibleDepartments().stream().findFirst().map(Department::getId)
                .orElseGet(() -> job.getEligiblePrograms().stream()
                        .findFirst().map(program -> program.getDepartment().getId()).orElse(null));
    }

    private JobResponse jobResponse(JobPosting job) {
        return new JobResponse(
                job.getId(), job.getCompany().getId(), job.getCompany().getName(),
                job.getCompany().getIndustry(), job.getAcademicYear().getId(),
                job.getAcademicYear().getYearCode(), job.getJobTitle(), job.getJobDescription(),
                job.getJobType(), job.getRequiredSkills(), job.getEligibilityCriteria(),
                job.getMinCgpa(), job.getMaxActiveBacklogs(), job.getSalaryMinLpa(),
                job.getSalaryMaxLpa(), job.getLocation(), job.getApplicationDeadline(),
                job.getStatus(), job.getEligibleDepartments().stream().map(Department::getId).sorted().toList(),
                job.getEligibleDepartments().stream().map(Department::getName).sorted().toList(),
                job.getEligiblePrograms().stream().map(AcademicProgram::getId).sorted().toList(),
                job.getEligiblePrograms().stream().map(AcademicProgram::getName).sorted().toList(),
                applications.countByJobPostingId(job.getId()));
    }

    private CompanyResponse companyResponse(Company company) {
        return new CompanyResponse(company.getId(), company.getName(), company.getRegistrationNumber(),
                company.getIndustry(), company.getWebsite(), company.getLocation(),
                company.getContactName(), company.getContactEmail(), company.getContactPhone(),
                company.isActive());
    }

    private DriveResponse driveResponse(PlacementDrive drive) {
        return new DriveResponse(
                drive.getId(), drive.getJobPosting().getId(), drive.getJobPosting().getJobTitle(),
                drive.getJobPosting().getCompany().getId(), drive.getJobPosting().getCompany().getName(),
                drive.getDriveName(), drive.getDriveDate(), drive.getVenue(), drive.getMode(),
                drive.getStatus(), drive.getRegistrationOpensAt(), drive.getRegistrationClosesAt(),
                List.copyOf(drive.getSelectionStages()), applications.countByPlacementDriveId(drive.getId()));
    }

    private ApplicationResponse applicationResponse(PlacementApplication application) {
        Student student = application.getStudent();
        Department department = student.getCurrentProgram().getDepartment();
        return new ApplicationResponse(
                application.getId(), application.getJobPosting().getId(),
                application.getJobPosting().getJobTitle(), application.getJobPosting().getCompany().getName(),
                student.getId(), student.getUser().getFullName(), student.getEnrollmentNumber(),
                department.getId(), department.getName(),
                application.getPlacementDrive() == null ? null : application.getPlacementDrive().getId(),
                application.getPlacementDrive() == null ? null : application.getPlacementDrive().getDriveName(),
                application.getStage(), application.getCurrentSelectionStage(),
                application.getAppliedAt(), application.getRemarks());
    }

    private StudentEligibilityResponse eligibilityProfileResponse(
            Student student, StudentPlacementProfile profile
    ) {
        return new StudentEligibilityResponse(
                student.getId(), student.getUser().getFullName(), student.getEnrollmentNumber(),
                profile == null ? null : profile.getCumulativeGpa(),
                profile == null ? null : profile.getActiveBacklogs(),
                profile == null ? null : profile.getVerifiedBy().getId(),
                profile == null ? null : profile.getVerifiedBy().getFullName(),
                profile == null ? null : profile.getVerifiedAt());
    }

    private EligibleStudentResponse eligibleStudentResponse(Student student) {
        StudentPlacementProfile profile = profiles.findById(student.getId()).orElse(null);
        return new EligibleStudentResponse(
                student.getId(), student.getUser().getFullName(), student.getEnrollmentNumber(),
                student.getCurrentProgram().getDepartment().getName(), student.getCurrentProgram().getName(),
                profile == null ? null : profile.getCumulativeGpa(),
                profile == null ? null : profile.getActiveBacklogs());
    }

    private PlacementResultResponse resultResponse(PlacementResult result) {
        PlacementApplication application = result.getApplication();
        Student student = application.getStudent();
        return new PlacementResultResponse(
                result.getId(), application.getId(), student.getId(), student.getUser().getFullName(),
                student.getEnrollmentNumber(), student.getCurrentProgram().getDepartment().getName(),
                application.getJobPosting().getCompany().getName(), application.getJobPosting().getJobTitle(),
                result.getPlacementDrive() == null ? null : result.getPlacementDrive().getId(),
                result.getOfferedCtcLpa(), result.getOfferStatus(), result.getOfferDate(), result.getJoiningDate());
    }

    private void assertOwner(PlacementApplication application) {
        if (!application.getStudent().getId().equals(access.studentId())) {
            throw new ForbiddenOperationException("You can only access your own placement application.");
        }
    }

    private Student currentStudent() {
        if (access.role() != com.smartcampus.backend.user.entity.RoleName.STUDENT) {
            throw new ForbiddenOperationException("Student placement access is required.");
        }
        Student student = students.findByUserId(access.userId())
                .orElseThrow(() -> new ForbiddenOperationException(
                        "Your account is not linked to a student profile."));
        if (student.getAcademicStatus() != StudentStatus.ACTIVE || !student.getCurrentProgram().isActive()) {
            throw new ForbiddenOperationException("Only active students may participate in placements.");
        }
        return student;
    }

    private void validateWebsite(String website) {
        if (website == null || website.isBlank()) {
            return;
        }
        try {
            URI uri = URI.create(website.trim());
            if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Website must be a valid HTTP or HTTPS URL.");
        }
    }

    private int indexOfIgnoreCase(List<String> values, String value) {
        if (value == null) {
            return -1;
        }
        for (int index = 0; index < values.size(); index++) {
            if (values.get(index).equalsIgnoreCase(value)) {
                return index;
            }
        }
        return -1;
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static <T> Page<T> page(List<T> values, Pageable pageable) {
        if (pageable.isUnpaged()) {
            return new PageImpl<>(values, pageable, values.size());
        }
        int start = (int) Math.min(pageable.getOffset(), values.size());
        int end = Math.min(start + pageable.getPageSize(), values.size());
        return new PageImpl<>(values.subList(start, end), pageable, values.size());
    }

    private Company company(Long id) {
        return companies.findById(id).orElseThrow(() -> new ResourceNotFoundException("Company was not found."));
    }

    private JobPosting job(Long id) {
        return jobs.findById(id).orElseThrow(() -> new ResourceNotFoundException("Job posting was not found."));
    }

    private PlacementDrive drive(Long id) {
        return drives.findById(id).orElseThrow(() -> new ResourceNotFoundException("Placement drive was not found."));
    }

    private PlacementApplication application(Long id) {
        return applications.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement application was not found."));
    }

    private Student student(Long id) {
        return students.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student was not found."));
    }

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User was not found."));
    }

    private final class Eligibility {
        private final JobPosting job;
        private final Student student;
        private final StudentPlacementProfile profile;

        private Eligibility(JobPosting job, Student student, StudentPlacementProfile profile) {
            this.job = job;
            this.student = student;
            this.profile = profile;
        }

        private JobPosting job() {
            return job;
        }

        private List<String> reasons() {
            List<String> reasons = new ArrayList<>();
            if (student.getAcademicStatus() != StudentStatus.ACTIVE || !student.getCurrentProgram().isActive()) {
                reasons.add("Student and program must be active.");
            }
            if (!job.getCompany().isActive()) {
                reasons.add("Company is inactive.");
            }
            if (job.getStatus() != JobPostingStatus.OPEN || !job.getApplicationDeadline().isAfter(Instant.now())) {
                reasons.add("Job is not currently accepting applications.");
            }
            if (!job.getEligibleDepartments().isEmpty()
                    && job.getEligibleDepartments().stream().noneMatch(department ->
                    department.getId().equals(student.getCurrentProgram().getDepartment().getId()))) {
                reasons.add("Student department is not eligible.");
            }
            if (!job.getEligiblePrograms().isEmpty()
                    && job.getEligiblePrograms().stream().noneMatch(program ->
                    program.getId().equals(student.getCurrentProgram().getId()))) {
                reasons.add("Student program is not eligible.");
            }
            if (profile == null) {
                reasons.add("Verified placement GPA and backlog information is unavailable.");
            } else {
                if (job.getMinCgpa() != null && (profile.getCumulativeGpa() == null
                        || profile.getCumulativeGpa().compareTo(job.getMinCgpa()) < 0)) {
                    reasons.add("Student does not meet the minimum CGPA requirement.");
                }
                if (profile.getActiveBacklogs() > job.getMaxActiveBacklogs()) {
                    reasons.add("Student exceeds the maximum active backlog requirement.");
                }
            }
            return reasons;
        }
    }
}
