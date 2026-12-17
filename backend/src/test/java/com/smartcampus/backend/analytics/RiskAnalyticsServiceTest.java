package com.smartcampus.backend.analytics;

import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.analytics.repository.ModelMetadataRepository;
import com.smartcampus.backend.analytics.repository.PredictionRecordRepository;
import com.smartcampus.backend.analytics.repository.StudentRiskAssessmentRepository;
import com.smartcampus.backend.analytics.service.RiskAnalyticsService;
import com.smartcampus.backend.attendance.entity.AttendanceRecord;
import com.smartcampus.backend.attendance.entity.AttendanceSession;
import com.smartcampus.backend.attendance.entity.AttendanceStatus;
import com.smartcampus.backend.attendance.repository.AttendanceRecordRepository;
import com.smartcampus.backend.common.security.Phase8AccessService;
import com.smartcampus.backend.examination.repository.ExamResultRepository;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class RiskAnalyticsServiceTest {
    private StudentRiskAssessmentRepository assessments;
    private PredictionRecordRepository predictions;
    private ModelMetadataRepository models;
    private StudentRepository students;
    private SemesterRepository semesters;
    private AttendanceRecordRepository attendance;
    private ExamResultRepository examResults;
    private Phase8AccessService access;
    private RiskAnalyticsService service;

    @BeforeEach
    void setUp() {
        assessments = mock(StudentRiskAssessmentRepository.class);
        predictions = mock(PredictionRecordRepository.class);
        models = mock(ModelMetadataRepository.class);
        students = mock(StudentRepository.class);
        semesters = mock(SemesterRepository.class);
        attendance = mock(AttendanceRecordRepository.class);
        examResults = mock(ExamResultRepository.class);
        access = mock(Phase8AccessService.class);
        service = new RiskAnalyticsService(
                assessments, predictions, models, students, semesters, attendance, examResults, access,
                Clock.fixed(Instant.parse("2026-12-14T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void doesNotGenerateRiskWhenSemesterHasNoSourceRecords() {
        Student student = new Student();
        student.setId(7L);
        Semester semester = new Semester();
        semester.setId(3L);
        when(students.findById(7L)).thenReturn(Optional.of(student));
        when(semesters.findById(3L)).thenReturn(Optional.of(semester));
        when(access.isHod()).thenReturn(false);
        when(attendance.findByStudentId(7L)).thenReturn(List.of());
        when(examResults.findByStudentIdAndPublishedTrue(7L)).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> service.generate(7L, 3L));

        verifyNoInteractions(assessments, predictions, models);
    }

    @Test
    void doesNotGenerateRiskWhenAcademicResultsAreUnavailable() {
        Student student = new Student();
        student.setId(7L);
        Semester semester = new Semester();
        semester.setId(3L);
        AttendanceSession session = new AttendanceSession();
        session.setSemester(semester);
        AttendanceRecord record = new AttendanceRecord();
        record.setSession(session);
        record.setStatus(AttendanceStatus.PRESENT);
        when(students.findById(7L)).thenReturn(Optional.of(student));
        when(semesters.findById(3L)).thenReturn(Optional.of(semester));
        when(access.isHod()).thenReturn(false);
        when(attendance.findByStudentId(7L)).thenReturn(List.of(record));
        when(examResults.findByStudentIdAndPublishedTrue(7L)).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> service.generate(7L, 3L));

        verifyNoInteractions(assessments, predictions, models);
    }
}
