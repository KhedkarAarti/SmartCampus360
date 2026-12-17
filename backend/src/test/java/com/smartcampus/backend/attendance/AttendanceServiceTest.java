package com.smartcampus.backend.attendance;

import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.entity.Subject;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.academic.repository.ProgramSubjectRepository;
import com.smartcampus.backend.academic.repository.SubjectRepository;
import com.smartcampus.backend.attendance.dto.MarkAttendanceRequest;
import com.smartcampus.backend.attendance.entity.AttendanceSession;
import com.smartcampus.backend.attendance.entity.AttendanceSessionStatus;
import com.smartcampus.backend.attendance.entity.AttendanceRecord;
import com.smartcampus.backend.attendance.entity.AttendanceStatus;
import com.smartcampus.backend.attendance.entity.AttendanceSource;
import com.smartcampus.backend.attendance.repository.*;
import com.smartcampus.backend.attendance.service.AttendanceService;
import com.smartcampus.backend.attendance.service.QrTokenService;
import com.smartcampus.backend.classroom.repository.ClassroomRepository;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.faculty.repository.FacultySubjectRepository;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.security.CustomUserDetails;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.repository.StudentEnrollmentRepository;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.entity.Role;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {
    private static final Instant NOW = Instant.parse("2026-10-10T09:00:00Z");
    private static final String TOKEN = "one-time-session-token";

    @Mock private AttendanceSessionRepository sessions;
    @Mock private AttendanceRecordRepository records;
    @Mock private AttendanceRecordAuditRepository audits;
    @Mock private SemesterRepository semesters;
    @Mock private ProgramSubjectRepository programSubjects;
    @Mock private SubjectRepository subjects;
    @Mock private FacultyRepository faculty;
    @Mock private FacultySubjectRepository facultySubjects;
    @Mock private ClassroomRepository classrooms;
    @Mock private StudentRepository students;
    @Mock private StudentEnrollmentRepository enrollments;
    @Mock private UserRepository users;
    @Mock private CurrentUserService currentUser;

    private AttendanceService service;
    private AttendanceSession activeSession;
    private Student student;
    private QrTokenService qrTokens;

    @BeforeEach
    void setUp() {
        qrTokens = new QrTokenService();
        service = new AttendanceService(sessions, records, audits, semesters, programSubjects, subjects, faculty,
                facultySubjects, classrooms, students, enrollments, users, currentUser, qrTokens,
                Clock.fixed(NOW, ZoneOffset.UTC), ZoneId.of("Asia/Kolkata").getId(), 60, 75);
        activeSession = new AttendanceSession();
        activeSession.setSessionCode("session-code");
        activeSession.setStatus(AttendanceSessionStatus.ACTIVE);
        activeSession.setQrTokenHash(qrTokens.hash(TOKEN));
        activeSession.setQrExpiresAt(NOW.plusSeconds(60));
        Semester semester = new Semester();
        semester.setId(5L);
        activeSession.setSemester(semester);
        activeSession.setSessionDate(LocalDate.of(2026, 10, 10));
        activeSession.setStartTime(LocalTime.of(9, 0));
        student = new Student();
        student.setId(11L);
        student.setEnrollmentNumber("STU-11");
    }

    @Test
    void expiredQrIsRejectedBeforeStudentIdentityOrAttendanceIsUsed() {
        activeSession.setQrExpiresAt(NOW.minusSeconds(1));
        when(sessions.findBySessionCodeForUpdate("session-code")).thenReturn(Optional.of(activeSession));

        assertThrows(ForbiddenOperationException.class,
                () -> service.markWithQr(new MarkAttendanceRequest("session-code|" + TOKEN)));
        verify(students, never()).findByUserId(anyLong());
        verify(records, never()).save(any());
    }

    @Test
    void qrAttendanceIsRejectedOutsideTheScheduledDate() {
        activeSession.setSessionDate(LocalDate.of(2026, 10, 11));
        when(sessions.findBySessionCodeForUpdate("session-code")).thenReturn(Optional.of(activeSession));

        assertThrows(ConflictException.class,
                () -> service.markWithQr(new MarkAttendanceRequest("session-code|" + TOKEN)));
        verify(students, never()).findByUserId(anyLong());
        verify(records, never()).save(any());
    }

    @Test
    void qrAttendanceIsRejectedBeforeTheScheduledStartTime() {
        activeSession.setStartTime(LocalTime.of(15, 0));
        when(sessions.findBySessionCodeForUpdate("session-code")).thenReturn(Optional.of(activeSession));

        assertThrows(ConflictException.class,
                () -> service.markWithQr(new MarkAttendanceRequest("session-code|" + TOKEN)));
        verify(students, never()).findByUserId(anyLong());
        verify(records, never()).save(any());
    }

    @Test
    void duplicateAttendanceForAuthenticatedStudentIsRejected() {
        authenticateStudent();
        when(sessions.findBySessionCodeForUpdate("session-code")).thenReturn(Optional.of(activeSession));
        when(students.findByUserId(10L)).thenReturn(Optional.of(student));
        when(enrollments.existsByStudentIdAndSemesterIdAndStatus(anyLong(), anyLong(), any())).thenReturn(true);
        when(records.existsBySessionIdAndStudentId(any(), eq(11L))).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.markWithQr(new MarkAttendanceRequest("session-code|" + TOKEN)));
        verify(records, never()).save(any());
    }

    @Test
    void qrAttendanceUsesTheAuthenticatedStudentAndNotAClientSuppliedStudentId() {
        authenticateStudent();
        Department department = new Department();
        department.setId(2L);
        department.setName("Computing");
        com.smartcampus.backend.academic.entity.AcademicProgram program =
                new com.smartcampus.backend.academic.entity.AcademicProgram();
        program.setId(3L);
        program.setName("Computer Science");
        program.setDepartment(department);
        activeSession.getSemester().setProgram(program);
        activeSession.getSemester().setSemesterNumber(3);
        Subject subject = new Subject();
        subject.setId(8L);
        subject.setCode("CS301");
        subject.setName("Algorithms");
        activeSession.setSubject(subject);
        User actor = User.builder().id(10L).fullName("Test Student").email("student@example.test")
                .passwordHash("not-used").role(Role.builder().name(RoleName.STUDENT).build()).build();
        student.setUser(actor);
        when(sessions.findBySessionCodeForUpdate("session-code")).thenReturn(Optional.of(activeSession));
        when(students.findByUserId(10L)).thenReturn(Optional.of(student));
        when(enrollments.existsByStudentIdAndSemesterIdAndStatus(anyLong(), anyLong(), any())).thenReturn(true);
        when(records.existsBySessionIdAndStudentId(any(), eq(11L))).thenReturn(false);
        when(users.findById(10L)).thenReturn(Optional.of(actor));
        when(records.saveAndFlush(any(AttendanceRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var saved = service.markWithQr(new MarkAttendanceRequest("session-code|" + TOKEN));

        org.junit.jupiter.api.Assertions.assertEquals(11L, saved.studentId());
        org.junit.jupiter.api.Assertions.assertEquals(AttendanceStatus.PRESENT, saved.status());
        org.junit.jupiter.api.Assertions.assertEquals(AttendanceSource.QR_SCAN, saved.source());
    }

    @Test
    void shortageEstimateUsesActualClosedSessionRecords() {
        authenticateStudent();
        Department department = new Department();
        department.setId(2L);
        com.smartcampus.backend.academic.entity.AcademicProgram program =
                new com.smartcampus.backend.academic.entity.AcademicProgram();
        program.setId(3L);
        program.setDepartment(department);
        Semester currentSemester = new Semester();
        currentSemester.setId(5L);
        currentSemester.setProgram(program);
        student.setCurrentSemester(currentSemester);
        User actor = User.builder().id(10L).fullName("Test Student").email("student@example.test")
                .passwordHash("not-used").role(Role.builder().name(RoleName.STUDENT).build()).build();
        student.setUser(actor);
        AttendanceSession first = new AttendanceSession();
        first.setSemester(currentSemester);
        first.setStatus(AttendanceSessionStatus.CLOSED);
        AttendanceSession second = new AttendanceSession();
        second.setSemester(currentSemester);
        second.setStatus(AttendanceSessionStatus.CLOSED);
        AttendanceRecord present = new AttendanceRecord();
        present.setSession(first);
        present.setStatus(AttendanceStatus.PRESENT);
        AttendanceRecord absent = new AttendanceRecord();
        absent.setSession(second);
        absent.setStatus(AttendanceStatus.ABSENT);
        when(students.findById(11L)).thenReturn(Optional.of(student));
        when(records.findByStudentId(11L)).thenReturn(List.of(present, absent));

        var summary = service.studentSummary(11L);

        org.junit.jupiter.api.Assertions.assertEquals(50.0, summary.attendancePercentage());
        org.junit.jupiter.api.Assertions.assertEquals(2, summary.classesConducted());
        org.junit.jupiter.api.Assertions.assertEquals(2, summary.additionalConsecutiveClassesToReachThreshold());
        org.junit.jupiter.api.Assertions.assertTrue(summary.atRisk());
    }

    @Test
    void invalidQrPayloadIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.markWithQr(new MarkAttendanceRequest("not-a-session-token")));
        verify(sessions, never()).findBySessionCodeForUpdate(anyString());
    }

    private void authenticateStudent() {
        User user = User.builder().id(10L).fullName("Test Student").email("student@example.test")
                .passwordHash("not-used").role(Role.builder().name(RoleName.STUDENT).build()).build();
        when(currentUser.getCurrentUser()).thenReturn(new CustomUserDetails(user));
    }
}
