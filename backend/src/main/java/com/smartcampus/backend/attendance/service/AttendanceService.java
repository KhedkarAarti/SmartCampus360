package com.smartcampus.backend.attendance.service;

import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.academic.entity.Subject;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.academic.repository.ProgramSubjectRepository;
import com.smartcampus.backend.academic.repository.SubjectRepository;
import com.smartcampus.backend.attendance.dto.*;
import com.smartcampus.backend.attendance.entity.*;
import com.smartcampus.backend.attendance.repository.*;
import com.smartcampus.backend.classroom.entity.Classroom;
import com.smartcampus.backend.classroom.repository.ClassroomRepository;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.faculty.entity.*;
import com.smartcampus.backend.faculty.repository.*;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.security.CustomUserDetails;
import com.smartcampus.backend.student.entity.*;
import com.smartcampus.backend.student.repository.*;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AttendanceService {
    private final AttendanceSessionRepository sessions;
    private final AttendanceRecordRepository records;
    private final AttendanceRecordAuditRepository audits;
    private final SemesterRepository semesters;
    private final ProgramSubjectRepository programSubjects;
    private final SubjectRepository subjects;
    private final FacultyRepository facultyRepository;
    private final FacultySubjectRepository facultySubjects;
    private final ClassroomRepository classrooms;
    private final StudentRepository students;
    private final StudentEnrollmentRepository enrollments;
    private final UserRepository users;
    private final CurrentUserService currentUser;
    private final QrTokenService qrTokens;
    private final Clock clock;
    private final ZoneId attendanceZone;
    private final int qrTokenTtlSeconds;
    private final double requiredThresholdPercentage;

    public AttendanceService(
            AttendanceSessionRepository sessions,
            AttendanceRecordRepository records,
            AttendanceRecordAuditRepository audits,
            SemesterRepository semesters,
            ProgramSubjectRepository programSubjects,
            SubjectRepository subjects,
            FacultyRepository facultyRepository,
            FacultySubjectRepository facultySubjects,
            ClassroomRepository classrooms,
            StudentRepository students,
            StudentEnrollmentRepository enrollments,
            UserRepository users,
            CurrentUserService currentUser,
            QrTokenService qrTokens,
            Clock clock,
            @Value("${app.attendance.time-zone:Asia/Kolkata}") String attendanceTimeZone,
            @Value("${app.attendance.qr-token-ttl-seconds:60}") int qrTokenTtlSeconds,
            @Value("${app.attendance.required-threshold-percentage:75}") double requiredThresholdPercentage
    ) {
        this.sessions = sessions;
        this.records = records;
        this.audits = audits;
        this.semesters = semesters;
        this.programSubjects = programSubjects;
        this.subjects = subjects;
        this.facultyRepository = facultyRepository;
        this.facultySubjects = facultySubjects;
        this.classrooms = classrooms;
        this.students = students;
        this.enrollments = enrollments;
        this.users = users;
        this.currentUser = currentUser;
        this.qrTokens = qrTokens;
        this.clock = clock;
        this.attendanceZone = ZoneId.of(attendanceTimeZone);
        this.qrTokenTtlSeconds = qrTokenTtlSeconds;
        this.requiredThresholdPercentage = requiredThresholdPercentage;
        if (qrTokenTtlSeconds < 1 || requiredThresholdPercentage <= 0 || requiredThresholdPercentage > 100) {
            throw new IllegalArgumentException("Attendance QR expiry and threshold configuration are invalid.");
        }
    }

    @Transactional
    public AttendanceSessionResponse createSession(AttendanceSessionRequest request) {
        requireSessionManagementRole();
        Semester semester = semesters.findByIdForUpdate(request.semesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));
        Subject subject = subjects.findById(request.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        Faculty faculty = facultyRepository.findById(request.facultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found."));
        if (request.sessionDate().isBefore(semester.getStartDate())
                || request.sessionDate().isAfter(semester.getEndDate())) {
            throw new IllegalArgumentException("Attendance session date must fall within the selected semester.");
        }
        if (!subject.getDepartment().getId().equals(semester.getProgram().getDepartment().getId())
                || !faculty.getDepartment().getId().equals(semester.getProgram().getDepartment().getId())) {
            throw new IllegalArgumentException("Subject and faculty must belong to the program department.");
        }
        boolean subjectMapped = programSubjects.findByProgramIdAndSemesterNumber(
                        semester.getProgram().getId(), semester.getSemesterNumber()).stream()
                .anyMatch(mapping -> mapping.getSubject().getId().equals(subject.getId()));
        if (!subjectMapped) throw new IllegalArgumentException("Subject is not mapped to this program semester.");
        assertDepartmentAccess(semester.getProgram().getDepartment().getId());
        assertFacultyAssignment(faculty, subject, semester);
        if (currentUser.getCurrentUser().getRoleName() == RoleName.FACULTY
                && !faculty.getUser().getId().equals(currentUser.getCurrentUser().getId())) {
            throw new ForbiddenOperationException("Faculty can only create their own attendance sessions.");
        }
        if (sessions.existsBySemesterIdAndSubjectIdAndSessionDateAndStartTime(
                semester.getId(), subject.getId(), request.sessionDate(), request.startTime())) {
            throw new ConflictException("A session already exists for this program, semester, subject, date, and lecture time.");
        }

        AttendanceSession session = new AttendanceSession();
        session.setSessionCode(java.util.UUID.randomUUID().toString());
        session.setSemester(semester);
        session.setSubject(subject);
        session.setFaculty(faculty);
        session.setSessionDate(request.sessionDate());
        session.setStartTime(request.startTime());
        session.setStatus(AttendanceSessionStatus.SCHEDULED);
        if (request.classroomId() != null) {
            Classroom classroom = classrooms.findById(request.classroomId())
                    .orElseThrow(() -> new ResourceNotFoundException("Classroom not found."));
            if (!classroom.isAvailable()) throw new ConflictException("Selected classroom is not available.");
            long classSize = enrollments.countBySemesterIdAndStatus(semester.getId(), EnrollmentStatus.ENROLLED);
            if (classroom.getCapacity() < classSize) {
                throw new IllegalArgumentException("Classroom capacity is below the enrolled class size.");
            }
            session.setClassroom(classroom);
        }
        return toSession(sessions.save(session));
    }

    @Transactional(readOnly = true)
    public List<AttendanceSessionResponse> listSessions(Long semesterId) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.STUDENT || role == RoleName.LIBRARIAN || role == RoleName.ACCOUNTANT
                || role == RoleName.PLACEMENT_OFFICER) {
            throw new ForbiddenOperationException("You do not have permission to list attendance sessions.");
        }
        return sessions.findAll().stream()
                .filter(s -> semesterId == null || s.getSemester().getId().equals(semesterId))
                .filter(s -> canAccessSession(s, false))
                .sorted(Comparator.comparing(AttendanceSession::getSessionDate).reversed()
                        .thenComparing(AttendanceSession::getStartTime))
                .map(this::toSession)
                .toList();
    }

    @Transactional(readOnly = true)
    public AttendanceSessionResponse getSession(Long id) {
        AttendanceSession session = requireSession(id);
        assertSessionAccess(session, false);
        return toSession(session);
    }

    @Transactional(readOnly = true)
    public List<AttendanceStudentOption> sessionStudents(Long id) {
        AttendanceSession session = requireSession(id);
        assertSessionAccess(session, true);
        return enrollments.findBySemesterIdAndStatus(session.getSemester().getId(), EnrollmentStatus.ENROLLED)
                .stream().map(StudentEnrollment::getStudent)
                .map(student -> new AttendanceStudentOption(student.getId(), student.getUser().getFullName(),
                        student.getEnrollmentNumber()))
                .toList();
    }

    @Transactional
    public AttendanceSessionResponse startSession(Long id) {
        AttendanceSession session = requireSessionForUpdate(id);
        assertSessionAccess(session, true);
        if (session.getStatus() != AttendanceSessionStatus.SCHEDULED) {
            throw new ConflictException("Only a scheduled attendance session can be started.");
        }
        session.setStatus(AttendanceSessionStatus.ACTIVE);
        return toSession(sessions.save(session));
    }

    @Transactional
    public AttendanceSessionResponse closeSession(Long id) {
        AttendanceSession session = requireSessionForUpdate(id);
        assertSessionAccess(session, true);
        if (session.getStatus() != AttendanceSessionStatus.ACTIVE) {
            throw new ConflictException("Only an active attendance session can be closed.");
        }
        Instant now = clock.instant();
        User actor = currentActor();
        for (StudentEnrollment enrollment : enrollments.findBySemesterIdAndStatus(
                session.getSemester().getId(), EnrollmentStatus.ENROLLED)) {
            Student student = enrollment.getStudent();
            if (!records.existsBySessionIdAndStudentId(session.getId(), student.getId())) {
                AttendanceRecord record = new AttendanceRecord();
                record.setSession(session);
                record.setStudent(student);
                record.setStatus(AttendanceStatus.ABSENT);
                record.setMarkedAt(now);
                record.setSource(AttendanceSource.SESSION_CLOSE);
                record.setMarkedByUser(actor);
                records.save(record);
            }
        }
        session.setStatus(AttendanceSessionStatus.CLOSED);
        session.setEndTime(java.time.LocalTime.now(clock));
        session.setQrTokenHash(null);
        session.setQrExpiresAt(null);
        return toSession(sessions.save(session));
    }

    @Transactional
    public QrAttendanceResponse createQr(Long id) {
        AttendanceSession session = requireSessionForUpdate(id);
        assertSessionAccess(session, true);
        if (session.getStatus() != AttendanceSessionStatus.ACTIVE) {
            throw new ConflictException("QR attendance is available only for an active session.");
        }
        String token = qrTokens.createToken();
        Instant expiresAt = clock.instant().plusSeconds(qrTokenTtlSeconds);
        session.setQrTokenHash(qrTokens.hash(token));
        session.setQrExpiresAt(expiresAt);
        sessions.save(session);
        String payload = session.getSessionCode() + "|" + token;
        return new QrAttendanceResponse(session.getSessionCode(), token,
                qrTokens.createPngDataUrl(payload), expiresAt);
    }

    @Transactional
    public AttendanceRecordResponse markWithQr(MarkAttendanceRequest request) {
        String[] parts = request.qrPayload().trim().split("\\|", 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw new IllegalArgumentException("The scanned QR code is invalid.");
        }
        AttendanceSession session = sessions.findBySessionCodeForUpdate(parts[0])
                .orElseThrow(() -> new ResourceNotFoundException("Attendance session not found."));
        if (session.getStatus() != AttendanceSessionStatus.ACTIVE
                || session.getQrExpiresAt() == null
                || !session.getQrExpiresAt().isAfter(clock.instant())
                || !qrTokens.matches(parts[1], session.getQrTokenHash())) {
            throw new ForbiddenOperationException("The attendance QR code is invalid or expired.");
        }
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), attendanceZone);
        if (!session.getSessionDate().equals(now.toLocalDate())
                || now.toLocalTime().isBefore(session.getStartTime())) {
            throw new ConflictException("QR attendance is available only on the scheduled date after the session start time.");
        }
        CustomUserDetails principal = currentUser.getCurrentUser();
        Student student = students.findByUserId(principal.getId())
                .orElseThrow(() -> new ForbiddenOperationException("Authenticated account has no student profile."));
        requireEnrollment(student, session.getSemester());
        if (records.existsBySessionIdAndStudentId(session.getId(), student.getId())) {
            throw new ConflictException("Attendance has already been submitted for this session.");
        }
        AttendanceRecord record = new AttendanceRecord();
        record.setSession(session);
        record.setStudent(student);
        record.setStatus(AttendanceStatus.PRESENT);
        record.setMarkedAt(clock.instant());
        record.setSource(AttendanceSource.QR_SCAN);
        record.setMarkedByUser(users.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found.")));
        try {
            return toRecord(records.saveAndFlush(record));
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Attendance has already been submitted for this session.");
        }
    }

    @Transactional
    public AttendanceRecordResponse markManually(Long sessionId, ManualAttendanceRequest request) {
        AttendanceSession session = requireSessionForUpdate(sessionId);
        assertSessionAccess(session, true);
        if (session.getStatus() == AttendanceSessionStatus.CANCELLED) {
            throw new ConflictException("Attendance cannot be recorded for a cancelled session.");
        }
        Student student = students.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        requireEnrollment(student, session.getSemester());
        if (records.existsBySessionIdAndStudentId(sessionId, student.getId())) {
            throw new ConflictException("An attendance record already exists for this student and session.");
        }
        AttendanceRecord record = new AttendanceRecord();
        record.setSession(session);
        record.setStudent(student);
        record.setStatus(request.status());
        record.setRemarks(trim(request.remarks()));
        record.setMarkedAt(clock.instant());
        record.setSource(currentUser.isAdmin() ? AttendanceSource.ADMIN_OVERRIDE : AttendanceSource.MANUAL_FACULTY);
        record.setMarkedByUser(currentActor());
        return toRecord(records.save(record));
    }

    @Transactional
    public AttendanceSessionResponse cancelSession(Long id) {
        AttendanceSession session = requireSessionForUpdate(id);
        assertSessionAccess(session, true);
        if (session.getStatus() == AttendanceSessionStatus.CLOSED) {
            throw new ConflictException("A closed attendance session cannot be cancelled.");
        }
        session.setStatus(AttendanceSessionStatus.CANCELLED);
        session.setQrTokenHash(null);
        session.setQrExpiresAt(null);
        return toSession(sessions.save(session));
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecordResponse> listRecords(Long sessionId, Long studentId, AttendanceStatus status) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.STUDENT) {
            Long ownStudentId = students.findByUserId(currentUser.getCurrentUser().getId())
                    .orElseThrow(() -> new ForbiddenOperationException("Authenticated account has no student profile."))
                    .getId();
            if (studentId != null && !studentId.equals(ownStudentId)) {
                throw new ForbiddenOperationException("Students can only view their own attendance.");
            }
            studentId = ownStudentId;
        } else if (role == RoleName.LIBRARIAN || role == RoleName.ACCOUNTANT
                || role == RoleName.PLACEMENT_OFFICER) {
            throw new ForbiddenOperationException("You do not have permission to view attendance records.");
        }
        final Long studentFilter = studentId;
        return records.findAll().stream()
                .filter(r -> sessionId == null || r.getSession().getId().equals(sessionId))
                .filter(r -> studentFilter == null || r.getStudent().getId().equals(studentFilter))
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> canAccessSession(r.getSession(), false))
                .sorted(Comparator.comparing(AttendanceRecord::getMarkedAt).reversed())
                .map(this::toRecord)
                .toList();
    }

    @Transactional
    public AttendanceRecordResponse updateRecord(Long recordId, AttendanceRecordUpdateRequest request) {
        AttendanceRecord record = records.findByIdForUpdate(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found."));
        AttendanceSession session = record.getSession();
        assertSessionAccess(session, true);
        AttendanceStatus previous = record.getStatus();
        String reason = trim(request.reason());
        if (previous != request.status() || reason != null) {
            AttendanceRecordAudit audit = new AttendanceRecordAudit();
            audit.setAttendanceRecord(record);
            audit.setPreviousStatus(previous);
            audit.setNewStatus(request.status());
            audit.setChangedByUser(currentActor());
            audit.setChangedAt(clock.instant());
            audit.setReason(reason);
            audits.save(audit);
            record.setStatus(request.status());
            record.setRemarks(reason);
        }
        record.setMarkedByUser(currentActor());
        record.setMarkedAt(clock.instant());
        return toRecord(records.save(record));
    }

    @Transactional(readOnly = true)
    public List<AttendanceAuditResponse> getAuditHistory(Long recordId) {
        AttendanceRecord record = records.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found."));
        assertSessionAccess(record.getSession(), false);
        return audits.findByAttendanceRecordIdOrderByChangedAtDesc(recordId).stream()
                .map(a -> new AttendanceAuditResponse(a.getId(), a.getPreviousStatus(), a.getNewStatus(),
                        a.getChangedByUser() == null ? null : a.getChangedByUser().getId(),
                        a.getChangedAt(), a.getReason()))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentAttendanceSummary studentSummary(Long studentId) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        assertStudentReadAccess(student);
        Semester semester = student.getCurrentSemester();
        if (semester == null) {
            semester = enrollments.findByStudentIdOrderByEnrollmentDateDesc(studentId).stream()
                    .findFirst().map(StudentEnrollment::getSemester).orElse(null);
        }
        if (semester == null) return summary(student, List.of());
        Long semesterId = semester.getId();
        Long facultyUserId = currentUser.getCurrentUser().getRoleName() == RoleName.FACULTY
                ? currentUser.getCurrentUser().getId() : null;
        List<AttendanceRecord> studentRecords = records.findByStudentId(studentId).stream()
                .filter(r -> r.getSession().getSemester().getId().equals(semesterId))
                .filter(r -> r.getSession().getStatus() == AttendanceSessionStatus.CLOSED)
                .filter(r -> facultyUserId == null
                        || r.getSession().getFaculty().getUser().getId().equals(facultyUserId))
                .toList();
        return summary(student, studentRecords);
    }

    @Transactional(readOnly = true)
    public AttendanceAnalyticsResponse analytics(Long semesterId) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.STUDENT || role == RoleName.LIBRARIAN || role == RoleName.ACCOUNTANT
                || role == RoleName.PLACEMENT_OFFICER) {
            throw new ForbiddenOperationException("You do not have permission to view attendance analytics.");
        }
        List<AttendanceSession> visibleSessions = sessions.findAll().stream()
                .filter(s -> s.getStatus() == AttendanceSessionStatus.CLOSED)
                .filter(s -> semesterId == null || s.getSemester().getId().equals(semesterId))
                .filter(s -> canAccessSession(s, false))
                .toList();
        Map<Long, SubjectAccumulator> subjectsById = new HashMap<>();
        Map<Long, DepartmentAccumulator> departmentsById = new HashMap<>();
        List<StudentAttendanceSummary> studentSummaries = new ArrayList<>();
        long present = 0;
        long absent = 0;
        for (AttendanceSession session : visibleSessions) {
            List<AttendanceRecord> sessionRecords = records.findBySessionId(session.getId());
            long sessionPresent = sessionRecords.stream().filter(this::isAttended).count();
            long sessionAbsent = sessionRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();
            present += sessionPresent;
            absent += sessionAbsent;
            subjectsById.computeIfAbsent(session.getSubject().getId(),
                    ignored -> new SubjectAccumulator(session.getSubject().getName())).add(sessionPresent, sessionAbsent);
            var department = session.getSemester().getProgram().getDepartment();
            departmentsById.computeIfAbsent(department.getId(),
                    ignored -> new DepartmentAccumulator(department.getName())).add(sessionPresent, sessionAbsent);
        }
        Map<Long, Student> relevantStudents = new HashMap<>();
        Set<Long> relevantSemesterIds = visibleSessions.stream()
                .map(s -> s.getSemester().getId()).collect(java.util.stream.Collectors.toSet());
        for (Long visibleSemesterId : relevantSemesterIds) {
            enrollments.findBySemesterIdAndStatus(visibleSemesterId, EnrollmentStatus.ENROLLED).stream()
                    .map(StudentEnrollment::getStudent)
                    .forEach(student -> relevantStudents.put(student.getId(), student));
        }
        for (Student student : relevantStudents.values()) {
            List<AttendanceRecord> studentRecords = records.findByStudentId(student.getId()).stream()
                    .filter(r -> visibleSessions.stream().anyMatch(s -> s.getId().equals(r.getSession().getId())))
                    .toList();
            studentSummaries.add(summary(student, studentRecords));
        }
        List<SubjectAttendanceSummary> subjectSummaries = subjectsById.entrySet().stream()
                .map(e -> e.getValue().toResponse(e.getKey())).toList();
        List<DepartmentAttendanceSummary> departmentSummaries = departmentsById.entrySet().stream()
                .map(e -> e.getValue().toResponse(e.getKey())).toList();
        long denominator = present + absent;
        return new AttendanceAnalyticsResponse(requiredThresholdPercentage, visibleSessions.size(), present, absent,
                percentage(present, denominator), subjectSummaries, studentSummaries, departmentSummaries);
    }

    private StudentAttendanceSummary summary(Student student, List<AttendanceRecord> studentRecords) {
        long denominator = studentRecords.stream().filter(r -> r.getStatus() != AttendanceStatus.EXCUSED).count();
        long attended = studentRecords.stream().filter(this::isAttended).count();
        double percentage = percentage(attended, denominator);
        boolean atRisk = denominator > 0 && percentage < requiredThresholdPercentage;
        long additional = 0;
        if (atRisk) {
            additional = requiredThresholdPercentage == 100
                    ? -1
                    : (long) Math.ceil((requiredThresholdPercentage * denominator / 100.0 - attended)
                        / (1.0 - requiredThresholdPercentage / 100.0));
        }
        return new StudentAttendanceSummary(student.getId(), student.getUser().getFullName(),
                student.getEnrollmentNumber(), requiredThresholdPercentage, denominator, attended,
                percentage, additional, atRisk);
    }

    private boolean isAttended(AttendanceRecord record) {
        return record.getStatus() == AttendanceStatus.PRESENT || record.getStatus() == AttendanceStatus.LATE;
    }

    private static double percentage(long numerator, long denominator) {
        return denominator == 0 ? 0 : Math.round((numerator * 10000.0 / denominator)) / 100.0;
    }

    private void requireEnrollment(Student student, Semester semester) {
        if (!enrollments.existsByStudentIdAndSemesterIdAndStatus(
                student.getId(), semester.getId(), EnrollmentStatus.ENROLLED)) {
            throw new ForbiddenOperationException("Student is not enrolled in this program and semester.");
        }
    }

    private AttendanceSession requireSession(Long id) {
        return sessions.findById(id).orElseThrow(() -> new ResourceNotFoundException("Attendance session not found."));
    }

    private AttendanceSession requireSessionForUpdate(Long id) {
        return sessions.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance session not found."));
    }

    private void assertFacultyAssignment(Faculty faculty, Subject subject, Semester semester) {
        boolean assigned = facultySubjects.findByFacultyIdAndAcademicYearId(
                        faculty.getId(), semester.getAcademicYear().getId()).stream()
                .anyMatch(a -> a.getSubject().getId().equals(subject.getId())
                        && (a.getSemester() == null || a.getSemester().getId().equals(semester.getId())));
        if (!assigned) throw new ForbiddenOperationException("Faculty is not assigned to this subject and semester.");
    }

    private void assertDepartmentAccess(Long departmentId) {
        if (currentUser.isHod()) currentUser.assertHodDepartmentAccess(departmentId);
    }

    private void requireSessionManagementRole() {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role != RoleName.SUPER_ADMIN && role != RoleName.COLLEGE_ADMIN
                && role != RoleName.HOD && role != RoleName.FACULTY) {
            throw new ForbiddenOperationException("Only administrators, HODs, or assigned faculty can manage sessions.");
        }
    }

    private boolean canAccessSession(AttendanceSession session, boolean manage) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.SUPER_ADMIN || role == RoleName.COLLEGE_ADMIN) return true;
        if (role == RoleName.HOD) {
            currentUser.assertHodDepartmentAccess(session.getSemester().getProgram().getDepartment().getId());
            return true;
        }
        if (role == RoleName.FACULTY) {
            return session.getFaculty().getUser().getId().equals(currentUser.getCurrentUser().getId());
        }
        if (!manage && role == RoleName.STUDENT) {
            return records.existsBySessionIdAndStudentId(session.getId(),
                    students.findByUserId(currentUser.getCurrentUser().getId()).map(Student::getId).orElse(-1L));
        }
        return false;
    }

    private void assertSessionAccess(AttendanceSession session, boolean manage) {
        requireSessionManagementRole();
        if (!canAccessSession(session, manage)) {
            throw new ForbiddenOperationException("You do not have permission to access this attendance session.");
        }
        if (manage && currentUser.getCurrentUser().getRoleName() == RoleName.FACULTY) {
            assertFacultyAssignment(session.getFaculty(), session.getSubject(), session.getSemester());
        }
    }

    private void assertStudentReadAccess(Student student) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.SUPER_ADMIN || role == RoleName.COLLEGE_ADMIN) return;
        if (role == RoleName.HOD) {
            currentUser.assertHodDepartmentAccess(student.getCurrentProgram().getDepartment().getId());
            return;
        }
        if (role == RoleName.FACULTY) {
            boolean assignedToStudent = records.findByStudentId(student.getId()).stream()
                    .anyMatch(record -> record.getSession().getFaculty().getUser().getId()
                            .equals(currentUser.getCurrentUser().getId()));
            if (assignedToStudent) return;
        }
        if (role == RoleName.STUDENT && student.getUser().getId().equals(currentUser.getCurrentUser().getId())) return;
        throw new ForbiddenOperationException("You do not have permission to view this student's attendance.");
    }

    private User currentActor() {
        return users.findById(currentUser.getCurrentUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    private AttendanceSessionResponse toSession(AttendanceSession s) {
        List<AttendanceRecord> sessionRecords = records.findBySessionId(s.getId());
        long present = sessionRecords.stream().filter(this::isAttended).count();
        long absent = sessionRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();
        return new AttendanceSessionResponse(s.getId(), s.getSessionCode(), s.getSemester().getProgram().getId(),
                s.getSemester().getProgram().getName(), s.getSemester().getId(), s.getSemester().getSemesterNumber(),
                s.getSubject().getId(), s.getSubject().getCode(), s.getSubject().getName(),
                s.getFaculty().getId(), s.getFaculty().getUser().getFullName(),
                s.getClassroom() == null ? null : s.getClassroom().getId(),
                s.getClassroom() == null ? null : s.getClassroom().getRoomNumber(),
                s.getSessionDate(), s.getStartTime(), s.getEndTime(), s.getStatus(), s.getQrExpiresAt(),
                present, absent);
    }

    private AttendanceRecordResponse toRecord(AttendanceRecord r) {
        return new AttendanceRecordResponse(r.getId(), r.getSession().getId(), r.getStudent().getId(),
                r.getStudent().getUser().getFullName(), r.getStudent().getEnrollmentNumber(),
                r.getSession().getSubject().getId(), r.getSession().getSubject().getName(),
                r.getSession().getSessionDate(), r.getSession().getStartTime(), r.getStatus(), r.getMarkedAt(),
                r.getSource(), r.getRemarks());
    }

    private String trim(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static class SubjectAccumulator {
        private final String name;
        private long present;
        private long absent;
        private long classes;

        private SubjectAccumulator(String name) { this.name = name; }
        private void add(long presentCount, long absentCount) {
            present += presentCount; absent += absentCount; classes++;
        }
        private SubjectAttendanceSummary toResponse(Long id) {
            return new SubjectAttendanceSummary(id, name, classes, present, absent, percentage(present, present + absent));
        }
    }

    private static class DepartmentAccumulator {
        private final String name;
        private long present;
        private long absent;
        private long classes;

        private DepartmentAccumulator(String name) { this.name = name; }
        private void add(long presentCount, long absentCount) {
            present += presentCount; absent += absentCount; classes++;
        }
        private DepartmentAttendanceSummary toResponse(Long id) {
            return new DepartmentAttendanceSummary(id, name, classes, present, absent,
                    AttendanceService.percentage(present, present + absent));
        }
    }
}
