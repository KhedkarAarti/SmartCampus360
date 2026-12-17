package com.smartcampus.backend.examination.service;

import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.academic.entity.Subject;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.academic.repository.ProgramSubjectRepository;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.academic.repository.SubjectRepository;
import com.smartcampus.backend.classroom.entity.Classroom;
import com.smartcampus.backend.classroom.repository.ClassroomRepository;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.common.security.Phase8AccessService;
import com.smartcampus.backend.examination.dto.ExaminationDtos.*;
import com.smartcampus.backend.examination.entity.*;
import com.smartcampus.backend.examination.repository.*;
import com.smartcampus.backend.faculty.entity.Faculty;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.faculty.repository.FacultySubjectRepository;
import com.smartcampus.backend.student.entity.EnrollmentStatus;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.repository.StudentEnrollmentRepository;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ExaminationService {

    private final ExaminationRepository examinations;
    private final ExamScheduleRepository schedules;
    private final ExamRegistrationRepository registrations;
    private final ExamResultRepository results;
    private final AcademicYearRepository years;
    private final SemesterRepository semesters;
    private final SubjectRepository subjects;
    private final ProgramSubjectRepository programSubjects;
    private final ClassroomRepository classrooms;
    private final StudentRepository students;
    private final StudentEnrollmentRepository enrollments;
    private final FacultyRepository faculty;
    private final FacultySubjectRepository facultySubjects;
    private final UserRepository users;
    private final Phase8AccessService access;

    public ExaminationService(
            ExaminationRepository examinations,
            ExamScheduleRepository schedules,
            ExamRegistrationRepository registrations,
            ExamResultRepository results,
            AcademicYearRepository years,
            SemesterRepository semesters,
            SubjectRepository subjects,
            ProgramSubjectRepository programSubjects,
            ClassroomRepository classrooms,
            StudentRepository students,
            StudentEnrollmentRepository enrollments,
            FacultyRepository faculty,
            FacultySubjectRepository facultySubjects,
            UserRepository users,
            Phase8AccessService access
    ) {
        this.examinations = examinations;
        this.schedules = schedules;
        this.registrations = registrations;
        this.results = results;
        this.years = years;
        this.semesters = semesters;
        this.subjects = subjects;
        this.programSubjects = programSubjects;
        this.classrooms = classrooms;
        this.students = students;
        this.enrollments = enrollments;
        this.faculty = faculty;
        this.facultySubjects = facultySubjects;
        this.users = users;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ExaminationResponse> list(Boolean active, Long semesterId, Pageable pageable) {
        access.require(com.smartcampus.backend.user.entity.RoleName.SUPER_ADMIN,
                com.smartcampus.backend.user.entity.RoleName.COLLEGE_ADMIN,
                com.smartcampus.backend.user.entity.RoleName.HOD,
                com.smartcampus.backend.user.entity.RoleName.FACULTY);
        Specification<Examination> specification = (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (active != null) predicates.add(cb.equal(root.get("active"), active));
            if (semesterId != null) predicates.add(cb.equal(root.get("semester").get("id"), semesterId));
            if (access.isHod()) {
                Long assignedDepartment = access.currentUserDepartmentId();
                predicates.add(cb.equal(root.get("semester").get("program").get("department").get("id"),
                        assignedDepartment));
            }
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        Page<Examination> page = examinations.findAll(specification, pageable);
        if (access.role() == com.smartcampus.backend.user.entity.RoleName.FACULTY) {
            List<Examination> assigned = examinations.findAll(specification).stream()
                    .filter(this::facultyHasScheduleAssignment).toList();
            return PagedResponse.from(pageOf(assigned, pageable).map(this::response));
        }
        return PagedResponse.from(page.map(this::response));
    }

    @Transactional(readOnly = true)
    public ExaminationResponse get(Long id) {
        Examination examination = requireExamination(id);
        authorizeRead(examination);
        return response(examination);
    }

    @Transactional
    public ExaminationResponse create(ExaminationRequest request) {
        Examination examination = new Examination();
        applyRequest(examination, request);
        checkManagerScope(examination);
        String code = request.examCode().trim().toUpperCase();
        if (examinations.findByExamCode(code).isPresent()) {
            throw new ConflictException("Examination code is already registered.");
        }
        examination.setExamCode(code);
        examination.setStatus(ExaminationStatus.PLANNED);
        examination.setActive(true);
        return response(examinations.save(examination));
    }

    @Transactional
    public ExaminationResponse update(Long id, ExaminationRequest request) {
        Examination examination = requireExamination(id);
        checkManagerScope(examination);
        if (results.findByExamScheduleExaminationId(id).stream().anyMatch(ExamResult::isPublished)) {
            throw new ConflictException("Published examination results prevent examination changes.");
        }
        applyRequest(examination, request);
        boolean invalidExistingSchedule = schedules.findByExaminationId(id).stream()
                .filter(schedule -> schedule.getStatus() != ExamScheduleStatus.CANCELLED)
                .anyMatch(schedule -> schedule.getExamDate().isBefore(examination.getStartDate())
                        || schedule.getExamDate().isAfter(examination.getEndDate()));
        if (invalidExistingSchedule) {
            throw new ConflictException("Examination dates cannot exclude an existing scheduled exam.");
        }
        String code = request.examCode().trim().toUpperCase();
        examinations.findByExamCode(code).filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> { throw new ConflictException("Examination code is already registered."); });
        examination.setExamCode(code);
        return response(examination);
    }

    @Transactional
    public ExaminationResponse setActive(Long id, boolean active) {
        Examination examination = requireExamination(id);
        checkManagerScope(examination);
        examination.setActive(active);
        return response(examination);
    }

    @Transactional(readOnly = true)
    public List<ScheduleResponse> listSchedules(Long examinationId) {
        Examination examination = requireExamination(examinationId);
        authorizeRead(examination);
        return schedules.findByExaminationId(examinationId).stream()
                .filter(schedule -> access.role() != com.smartcampus.backend.user.entity.RoleName.FACULTY
                        || isFacultyAssigned(schedule))
                .map(this::scheduleResponse).toList();
    }

    @Transactional
    public ScheduleResponse createSchedule(Long examinationId, ScheduleRequest request) {
        Examination examination = requireExamination(examinationId);
        checkManagerScope(examination);
        if (!examination.isActive()) throw new ConflictException("Inactive examinations cannot be scheduled.");
        Semester semester = semesters.findByIdForUpdate(examination.getSemester().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Semester was not found."));
        Classroom classroom = classrooms.findByIdForUpdate(request.classroomId())
                .orElseThrow(() -> new ResourceNotFoundException("Classroom was not found."));
        Subject subject = subjects.findById(request.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject was not found."));
        validateSchedule(examination, semester, classroom, subject, request, null);
        ExamSchedule schedule = schedules.findByExaminationId(examinationId).stream()
                .filter(existing -> existing.getSubject().getId().equals(subject.getId()))
                .findFirst().orElseGet(ExamSchedule::new);
        if (schedule.getId() != null && schedule.getStatus() != ExamScheduleStatus.CANCELLED) {
            throw new ConflictException("This subject is already scheduled for the examination.");
        }
        schedule.setExamination(examination);
        schedule.setSubject(subject);
        schedule.setClassroom(classroom);
        schedule.setExamDate(request.examDate());
        schedule.setStartTime(request.startTime());
        schedule.setDurationMinutes((int) Duration.between(request.startTime(), request.endTime()).toMinutes());
        schedule.setMaxMarks(request.maxMarks());
        schedule.setPassingMarks(request.passingMarks());
        schedule.setStatus(ExamScheduleStatus.SCHEDULED);
        examination.setStatus(ExaminationStatus.SCHEDULED);
        return scheduleResponse(schedules.save(schedule));
    }

    @Transactional
    public ScheduleResponse updateSchedule(Long examinationId, Long scheduleId, ScheduleRequest request) {
        Examination examination = requireExamination(examinationId);
        checkManagerScope(examination);
        ExamSchedule schedule = requireSchedule(scheduleId);
        if (!schedule.getExamination().getId().equals(examinationId)) {
            throw new ResourceNotFoundException("Examination schedule was not found.");
        }
        if (results.findByExamScheduleId(scheduleId).stream().anyMatch(ExamResult::isPublished)) {
            throw new ConflictException("Published results prevent schedule changes.");
        }
        semesters.findByIdForUpdate(examination.getSemester().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Semester was not found."));
        Classroom classroom = classrooms.findByIdForUpdate(request.classroomId())
                .orElseThrow(() -> new ResourceNotFoundException("Classroom was not found."));
        Subject subject = subjects.findById(request.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject was not found."));
        validateSchedule(examination, examination.getSemester(), classroom, subject, request, scheduleId);
        schedule.setSubject(subject);
        schedule.setClassroom(classroom);
        schedule.setExamDate(request.examDate());
        schedule.setStartTime(request.startTime());
        schedule.setDurationMinutes((int) Duration.between(request.startTime(), request.endTime()).toMinutes());
        schedule.setMaxMarks(request.maxMarks());
        schedule.setPassingMarks(request.passingMarks());
        schedule.setStatus(ExamScheduleStatus.SCHEDULED);
        return scheduleResponse(schedule);
    }

    @Transactional
    public void cancelSchedule(Long examinationId, Long scheduleId) {
        Examination examination = requireExamination(examinationId);
        checkManagerScope(examination);
        ExamSchedule schedule = requireSchedule(scheduleId);
        if (!schedule.getExamination().getId().equals(examinationId)) {
            throw new ResourceNotFoundException("Examination schedule was not found.");
        }
        if (results.findByExamScheduleId(scheduleId).stream().anyMatch(ExamResult::isPublished)) {
            throw new ConflictException("Published results prevent schedule cancellation.");
        }
        schedule.setStatus(ExamScheduleStatus.CANCELLED);
    }

    @Transactional(readOnly = true)
    public PagedResponse<RegistrationResponse> listRegistrations(Long examinationId, Pageable pageable) {
        Examination examination = requireExamination(examinationId);
        authorizeRead(examination);
        List<RegistrationResponse> all = registrations.findByExaminationId(examinationId).stream()
                .map(this::registrationResponse).toList();
        return PagedResponse.from(pageOf(all, pageable));
    }

    @Transactional
    public RegistrationResponse register(Long examinationId, RegistrationRequest request) {
        Examination examination = requireExamination(examinationId);
        checkManagerScope(examination);
        if (!examination.isActive()) throw new ConflictException("Inactive examinations cannot accept registrations.");
        Student student = students.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student was not found."));
        if (student.getAcademicStatus() != StudentStatus.ACTIVE
                || !student.getCurrentProgram().getId().equals(examination.getSemester().getProgram().getId())
                || !(enrollments.existsByStudentIdAndSemesterIdAndStatus(
                        student.getId(), examination.getSemester().getId(), EnrollmentStatus.ENROLLED)
                || enrollments.existsByStudentIdAndSemesterIdAndStatus(
                        student.getId(), examination.getSemester().getId(), EnrollmentStatus.PROMOTED))) {
            throw new ConflictException("Student is not academically eligible for this examination.");
        }
        if (registrations.existsByExaminationIdAndStudentId(examinationId, student.getId())) {
            throw new ConflictException("Student is already registered for this examination.");
        }
        long registeredCount = registrations.countByExaminationId(examinationId);
        for (ExamSchedule schedule : schedules.findByExaminationId(examinationId)) {
            if (schedule.getStatus() != ExamScheduleStatus.CANCELLED
                    && schedule.getClassroom() != null
                    && registeredCount >= schedule.getClassroom().getCapacity()) {
                throw new ConflictException("Exam registration would exceed a scheduled classroom's capacity.");
            }
        }
        ExamRegistration registration = new ExamRegistration();
        registration.setExamination(examination);
        registration.setStudent(student);
        registration.setRegisteredAt(java.time.Instant.now());
        registration.setStatus(ExamRegistrationStatus.REGISTERED);
        return registrationResponse(registrations.save(registration));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ResultResponse> listResults(Long examinationId, Pageable pageable) {
        Examination examination = requireExamination(examinationId);
        authorizeRead(examination);
        List<ResultResponse> all = results.findByExamScheduleExaminationId(examinationId).stream()
                .filter(result -> access.role() != com.smartcampus.backend.user.entity.RoleName.FACULTY
                        || isFacultyAssigned(result.getExamSchedule()))
                .map(this::resultResponse).toList();
        return PagedResponse.from(pageOf(all, pageable));
    }

    @Transactional
    public ResultResponse recordResult(Long examinationId, ResultRequest request) {
        Examination examination = requireExamination(examinationId);
        ExamSchedule schedule = requireSchedule(request.scheduleId());
        if (!schedule.getExamination().getId().equals(examinationId)) {
            throw new ResourceNotFoundException("Examination schedule was not found.");
        }
        requireResultEntryAccess(examination, schedule);
        if (schedule.getStatus() == ExamScheduleStatus.CANCELLED) {
            throw new ConflictException("Results cannot be entered for a cancelled schedule.");
        }
        if (request.marksObtained().compareTo(schedule.getMaxMarks()) > 0) {
            throw new ConflictException("Marks obtained cannot exceed the maximum marks.");
        }
        ExamRegistration registration = registrations.findByExaminationId(examinationId).stream()
                .filter(item -> item.getStudent().getId().equals(request.studentId()))
                .findFirst().orElseThrow(() -> new ConflictException("Student is not registered for this examination."));
        ExamResult result = results.findByExamScheduleIdAndStudentId(schedule.getId(), registration.getStudent().getId())
                .orElseGet(ExamResult::new);
        if (result.isPublished()) throw new ConflictException("Published results cannot be changed.");
        result.setExamSchedule(schedule);
        result.setStudent(registration.getStudent());
        result.setMarksObtained(request.marksObtained());
        result.setResultStatus(request.marksObtained().compareTo(schedule.getPassingMarks()) >= 0
                ? ExamResultStatus.PASS : ExamResultStatus.FAIL);
        result.setRemarks(request.remarks() == null || request.remarks().isBlank() ? null : request.remarks().trim());
        result.setEvaluatedByUser(users.findById(access.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Current user was not found.")));
        return resultResponse(results.save(result));
    }

    @Transactional
    public ExaminationResponse publish(Long examinationId) {
        Examination examination = requireExamination(examinationId);
        checkManagerScope(examination);
        List<ExamSchedule> examSchedules = schedules.findByExaminationId(examinationId).stream()
                .filter(schedule -> schedule.getStatus() != ExamScheduleStatus.CANCELLED).toList();
        if (examSchedules.isEmpty()) throw new ConflictException("Examination has no active schedules.");
        List<ExamRegistration> examRegistrations = registrations.findByExaminationId(examinationId);
        for (ExamSchedule schedule : examSchedules) {
            List<ExamResult> scheduleResults = results.findByExamScheduleId(schedule.getId());
            if (scheduleResults.size() < examRegistrations.size()
                    || scheduleResults.stream().anyMatch(result -> result.getMarksObtained().compareTo(schedule.getMaxMarks()) > 0)) {
                throw new ConflictException("Every registered student must have a valid result before publishing.");
            }
            scheduleResults.forEach(result -> {
                result.setPublished(true);
                result.setPublishedAt(java.time.Instant.now());
            });
        }
        examination.setStatus(ExaminationStatus.PUBLISHED);
        return response(examination);
    }

    @Transactional(readOnly = true)
    public PagedResponse<RegistrationResponse> myRegistrations(Pageable pageable) {
        access.require(com.smartcampus.backend.user.entity.RoleName.STUDENT);
        Student student = students.findByUserId(access.userId())
                .orElseThrow(() -> new ForbiddenOperationException("Student profile is not available."));
        List<RegistrationResponse> all = registrations.findByStudentId(student.getId()).stream()
                .map(this::registrationResponse).toList();
        return PagedResponse.from(pageOf(all, pageable));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ResultResponse> myResults(Pageable pageable) {
        access.require(com.smartcampus.backend.user.entity.RoleName.STUDENT);
        Student student = students.findByUserId(access.userId())
                .orElseThrow(() -> new ForbiddenOperationException("Student profile is not available."));
        List<ResultResponse> all = results.findByStudentIdAndPublishedTrue(student.getId()).stream()
                .map(this::resultResponse).toList();
        return PagedResponse.from(pageOf(all, pageable));
    }

    @Transactional(readOnly = true)
    public ExaminationReport report(Long examinationId) {
        access.require(com.smartcampus.backend.user.entity.RoleName.SUPER_ADMIN,
                com.smartcampus.backend.user.entity.RoleName.COLLEGE_ADMIN,
                com.smartcampus.backend.user.entity.RoleName.HOD);
        List<Examination> selected = examinationId == null
                ? examinations.findAll()
                : List.of(requireExamination(examinationId));
        if (access.isHod()) selected = selected.stream().filter(exam ->
                exam.getSemester().getProgram().getDepartment().getId()
                        .equals(access.currentUserDepartmentId())).toList();
        if (examinationId != null && selected.isEmpty()) {
            throw new ForbiddenOperationException("Examination is outside your department.");
        }
        List<Long> ids = selected.stream().map(Examination::getId).toList();
        List<ExamResult> reportResults = ids.stream()
                .flatMap(id -> results.findByExamScheduleExaminationId(id).stream()).toList();
        long totalRegistrations = ids.stream().mapToLong(registrations::countByExaminationId).sum();
        long passed = reportResults.stream().filter(result -> result.getResultStatus() == ExamResultStatus.PASS).count();
        long failed = reportResults.stream().filter(result -> result.getResultStatus() == ExamResultStatus.FAIL).count();
        BigDecimal average = averagePercentage(reportResults);
        Map<Long, List<ExamResult>> bySubject = reportResults.stream()
                .collect(Collectors.groupingBy(result -> result.getExamSchedule().getSubject().getId()));
        List<SubjectPerformance> subjectRows = bySubject.values().stream().map(rows -> {
            ExamSchedule first = rows.get(0).getExamSchedule();
            return new SubjectPerformance(first.getSubject().getId(), first.getSubject().getCode(),
                    first.getSubject().getName(), rows.size(),
                    rows.stream().filter(r -> r.getResultStatus() == ExamResultStatus.PASS).count(),
                    rows.stream().filter(r -> r.getResultStatus() == ExamResultStatus.FAIL).count(),
                    averagePercentage(rows));
        }).sorted(Comparator.comparing(SubjectPerformance::subjectName)).toList();
        Map<Long, List<ExamResult>> byStudent = reportResults.stream()
                .collect(Collectors.groupingBy(result -> result.getStudent().getId()));
        List<StudentPerformance> studentRows = byStudent.values().stream().map(rows -> {
            Student student = rows.get(0).getStudent();
            return new StudentPerformance(student.getId(), student.getUser().getFullName(),
                    student.getEnrollmentNumber(), rows.size(),
                    rows.stream().filter(r -> r.getResultStatus() == ExamResultStatus.PASS).count(),
                    averagePercentage(rows));
        }).sorted(Comparator.comparing(StudentPerformance::studentName)).toList();
        return new ExaminationReport(selected.size(), totalRegistrations, reportResults.size(), passed, failed,
                average, subjectRows, studentRows);
    }

    private void applyRequest(Examination examination, ExaminationRequest request) {
        AcademicYear year = years.findById(request.academicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year was not found."));
        Semester semester = semesters.findById(request.semesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Semester was not found."));
        if (!semester.getAcademicYear().getId().equals(year.getId())) {
            throw new ConflictException("Semester does not belong to the selected academic year.");
        }
        if (request.endDate().isBefore(request.startDate())
                || request.startDate().isBefore(semester.getStartDate())
                || request.endDate().isAfter(semester.getEndDate())) {
            throw new ConflictException("Examination dates must be valid and within the selected semester.");
        }
        examination.setName(request.name().trim());
        examination.setExamCode(request.examCode().trim().toUpperCase());
        examination.setExamType(request.examType());
        examination.setAcademicYear(year);
        examination.setSemester(semester);
        examination.setStartDate(request.startDate());
        examination.setEndDate(request.endDate());
    }

    private void validateSchedule(
            Examination examination,
            Semester semester,
            Classroom classroom,
            Subject subject,
            ScheduleRequest request,
            Long excludeScheduleId
    ) {
        if (request.endTime().isBefore(request.startTime()) || request.endTime().equals(request.startTime())) {
            throw new ConflictException("Exam end time must be after start time.");
        }
        if (request.examDate().isBefore(examination.getStartDate())
                || request.examDate().isAfter(examination.getEndDate())
                || request.examDate().isBefore(semester.getStartDate())
                || request.examDate().isAfter(semester.getEndDate())) {
            throw new ConflictException("Exam date must be within the examination and semester dates.");
        }
        if (request.passingMarks().compareTo(request.maxMarks()) > 0) {
            throw new ConflictException("Passing marks cannot exceed maximum marks.");
        }
        if (!classroom.isAvailable()) throw new ConflictException("Classroom is not available.");
        if (!subject.isActive()) throw new ConflictException("Inactive subjects cannot be scheduled.");
        boolean mapped = programSubjects.findByProgramIdAndSemesterNumber(
                        semester.getProgram().getId(), semester.getSemesterNumber()).stream()
                .anyMatch(mapping -> mapping.getSubject().getId().equals(subject.getId()));
        if (!mapped) throw new ConflictException("Subject is not mapped to this program semester.");
        LocalDate date = request.examDate();
        var start = request.startTime();
        var end = request.endTime();
        for (ExamSchedule existing : schedules.findAll()) {
            if (Objects.equals(existing.getId(), excludeScheduleId)
                    || existing.getStatus() == ExamScheduleStatus.CANCELLED
                    || !existing.getExamDate().equals(date)
                    || !overlaps(start, end, existing.getStartTime(),
                    existing.getStartTime().plusMinutes(existing.getDurationMinutes()))) continue;
            Examination other = existing.getExamination();
            boolean sameClass = other.getSemester().getProgram().getId().equals(
                    examination.getSemester().getProgram().getId())
                    && other.getSemester().getId().equals(examination.getSemester().getId());
            boolean sameRoom = existing.getClassroom() != null
                    && existing.getClassroom().getId().equals(classroom.getId());
            if (sameRoom) throw new ConflictException("Classroom is already booked for this time.");
            if (sameClass) throw new ConflictException("Program and semester already have an overlapping examination.");
        }
    }

    private void checkManagerScope(Examination examination) {
        access.requireAcademicManager(examination.getSemester().getProgram().getDepartment().getId());
    }

    private void authorizeRead(Examination examination) {
        if (access.isAdmin() || access.isHod()) {
            access.requireAcademicManager(examination.getSemester().getProgram().getDepartment().getId());
            return;
        }
        if (access.role() == com.smartcampus.backend.user.entity.RoleName.FACULTY
                && facultyHasScheduleAssignment(examination)) return;
        throw new ForbiddenOperationException("You do not have permission to view this examination.");
    }

    private void requireResultEntryAccess(Examination examination, ExamSchedule schedule) {
        if (access.isAdmin() || access.isHod()) {
            checkManagerScope(examination);
            return;
        }
        if (access.role() == com.smartcampus.backend.user.entity.RoleName.FACULTY && isFacultyAssigned(schedule)) return;
        throw new ForbiddenOperationException("Only administrators, HODs, or assigned faculty can enter results.");
    }

    private boolean facultyHasScheduleAssignment(Examination examination) {
        return schedules.findByExaminationId(examination.getId()).stream()
                .anyMatch(schedule -> schedule.getStatus() != ExamScheduleStatus.CANCELLED && isFacultyAssigned(schedule));
    }

    private boolean isFacultyAssigned(ExamSchedule schedule) {
        Faculty member = faculty.findByUserId(access.userId()).orElse(null);
        if (member == null) return false;
        return facultySubjects.findByFacultyIdAndAcademicYearId(
                        member.getId(), schedule.getExamination().getAcademicYear().getId()).stream()
                .anyMatch(assignment -> assignment.getSubject().getId().equals(schedule.getSubject().getId())
                        && (assignment.getSemester() == null
                        || assignment.getSemester().getId().equals(schedule.getExamination().getSemester().getId())));
    }

    private Examination requireExamination(Long id) {
        return examinations.findById(id).orElseThrow(() -> new ResourceNotFoundException("Examination was not found."));
    }

    private ExamSchedule requireSchedule(Long id) {
        return schedules.findById(id).orElseThrow(() -> new ResourceNotFoundException("Examination schedule was not found."));
    }

    private ExaminationResponse response(Examination examination) {
        var semester = examination.getSemester();
        var program = semester.getProgram();
        return new ExaminationResponse(
                examination.getId(), examination.getName(), examination.getExamCode(), examination.getExamType(),
                examination.getAcademicYear().getId(), examination.getAcademicYear().getYearCode(),
                semester.getId(), semester.getSemesterNumber(), program.getId(), program.getName(),
                program.getDepartment().getId(), program.getDepartment().getName(),
                examination.getStartDate(), examination.getEndDate(), examination.getStatus(), examination.isActive()
        );
    }

    private ScheduleResponse scheduleResponse(ExamSchedule schedule) {
        return new ScheduleResponse(
                schedule.getId(), schedule.getExamination().getId(), schedule.getSubject().getId(),
                schedule.getSubject().getCode(), schedule.getSubject().getName(),
                schedule.getClassroom() == null ? null : schedule.getClassroom().getId(),
                schedule.getClassroom() == null ? null : schedule.getClassroom().getRoomNumber(),
                schedule.getClassroom() == null ? null : schedule.getClassroom().getCapacity(),
                schedule.getExamDate(), schedule.getStartTime(),
                schedule.getStartTime().plusMinutes(schedule.getDurationMinutes()), schedule.getMaxMarks(),
                schedule.getPassingMarks(), registrations.countByExaminationId(schedule.getExamination().getId()),
                schedule.getStatus()
        );
    }

    private RegistrationResponse registrationResponse(ExamRegistration registration) {
        return new RegistrationResponse(registration.getId(),
                registration.getExamination().getName(), registration.getExamination().getExamCode(),
                registration.getStudent().getId(),
                registration.getStudent().getUser().getFullName(), registration.getStudent().getEnrollmentNumber(),
                registration.getSeatNumber(), registration.getStatus().name());
    }

    private ResultResponse resultResponse(ExamResult result) {
        BigDecimal maxMarks = result.getExamSchedule().getMaxMarks();
        BigDecimal percentage = maxMarks.signum() == 0 ? BigDecimal.ZERO
                : result.getMarksObtained().multiply(BigDecimal.valueOf(100))
                .divide(maxMarks, 2, RoundingMode.HALF_UP);
        return new ResultResponse(result.getId(),
                result.getExamSchedule().getExamination().getName(),
                result.getExamSchedule().getId(), result.getExamSchedule().getSubject().getName(),
                result.getStudent().getId(), result.getStudent().getUser().getFullName(),
                result.getStudent().getEnrollmentNumber(), result.getMarksObtained(), maxMarks, percentage,
                result.getResultStatus(), result.getRemarks(), result.isPublished());
    }

    private BigDecimal averagePercentage(List<ExamResult> values) {
        if (values.isEmpty()) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal sum = values.stream().map(result -> result.getMarksObtained()
                        .multiply(BigDecimal.valueOf(100))
                        .divide(result.getExamSchedule().getMaxMarks(), 4, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }

    private boolean overlaps(java.time.LocalTime start, java.time.LocalTime end,
                             java.time.LocalTime existingStart, java.time.LocalTime existingEnd) {
        return start.isBefore(existingEnd) && existingStart.isBefore(end);
    }

    private <T> Page<T> pageOf(List<T> values, Pageable pageable) {
        int start = (int) Math.min(pageable.getOffset(), values.size());
        int end = Math.min(start + pageable.getPageSize(), values.size());
        return new PageImpl<>(values.subList(start, end), pageable, values.size());
    }
}
