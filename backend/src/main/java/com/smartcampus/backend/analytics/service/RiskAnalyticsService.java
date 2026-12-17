package com.smartcampus.backend.analytics.service;

import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.analytics.dto.RiskAnalyticsDtos.*;
import com.smartcampus.backend.analytics.entity.*;
import com.smartcampus.backend.analytics.repository.ModelMetadataRepository;
import com.smartcampus.backend.analytics.repository.PredictionRecordRepository;
import com.smartcampus.backend.analytics.repository.StudentRiskAssessmentRepository;
import com.smartcampus.backend.attendance.entity.AttendanceRecord;
import com.smartcampus.backend.attendance.entity.AttendanceStatus;
import com.smartcampus.backend.attendance.repository.AttendanceRecordRepository;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.common.security.Phase8AccessService;
import com.smartcampus.backend.examination.entity.ExamResult;
import com.smartcampus.backend.examination.repository.ExamResultRepository;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.entity.RoleName;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class RiskAnalyticsService {
    private final StudentRiskAssessmentRepository riskRepository;
    private final PredictionRecordRepository predictionRepository;
    private final ModelMetadataRepository modelRepository;
    private final StudentRepository studentRepository;
    private final SemesterRepository semesterRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final ExamResultRepository examResultRepository;
    private final Phase8AccessService access;
    private final Clock clock;

    public RiskAnalyticsService(
            StudentRiskAssessmentRepository riskRepository,
            PredictionRecordRepository predictionRepository,
            ModelMetadataRepository modelRepository,
            StudentRepository studentRepository,
            SemesterRepository semesterRepository,
            AttendanceRecordRepository attendanceRepository,
            ExamResultRepository examResultRepository,
            Phase8AccessService access,
            Clock applicationClock
    ) {
        this.riskRepository = riskRepository;
        this.predictionRepository = predictionRepository;
        this.modelRepository = modelRepository;
        this.studentRepository = studentRepository;
        this.semesterRepository = semesterRepository;
        this.attendanceRepository = attendanceRepository;
        this.examResultRepository = examResultRepository;
        this.access = access;
        this.clock = applicationClock;
    }

    @Transactional(readOnly = true)
    public List<RiskAssessmentResponse> listAssessments(Long semesterId, RiskLevel riskLevel) {
        List<StudentRiskAssessment> items;
        if (semesterId != null && riskLevel != null) {
            items = riskRepository.findBySemesterIdAndRiskLevel(semesterId, riskLevel);
        } else if (semesterId != null) {
            items = riskRepository.findBySemesterIdOrderByAssessedAtDesc(semesterId);
        } else if (riskLevel != null) {
            items = riskRepository.findAllByOrderByAssessedAtDesc().stream()
                    .filter(item -> item.getRiskLevel() == riskLevel)
                    .toList();
        } else {
            items = riskRepository.findAllByOrderByAssessedAtDesc();
        }

        return items.stream()
                .filter(this::isVisibleToCurrentUser)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RiskDashboardResponse dashboard(Long semesterId) {
        List<RiskAssessmentResponse> assessments = listAssessments(semesterId, null);
        long high = assessments.stream().filter(a -> a.riskLevel() == RiskLevel.HIGH).count();
        long medium = assessments.stream().filter(a -> a.riskLevel() == RiskLevel.MEDIUM).count();
        long low = assessments.stream().filter(a -> a.riskLevel() == RiskLevel.LOW).count();
        return new RiskDashboardResponse(assessments.size(), high, medium, low, assessments);
    }

    @Transactional(readOnly = true)
    public List<RiskAssessmentResponse> studentAssessments(Long studentId) {
        assertStudentVisible(studentId);
        return riskRepository.findByStudentIdOrderByAssessedAtDesc(studentId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RiskAssessmentResponse latestStudentAssessment(Long studentId, Long semesterId) {
        assertStudentVisible(studentId);
        List<StudentRiskAssessment> items = riskRepository.findByStudentIdOrderByAssessedAtDesc(studentId);
        return items.stream()
                .filter(item -> semesterId == null || item.getSemester().getId().equals(semesterId))
                .findFirst()
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No risk assessment found for this student."));
    }

    @Transactional
    public RiskAssessmentResponse generate(Long studentId, Long semesterId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));
        assertDepartmentVisible(student);

        List<AttendanceRecord> attendanceRecords = attendanceRecords(studentId, semesterId);
        List<ExamResult> academicResults = academicResults(studentId, semesterId);
        if (attendanceRecords.isEmpty() || academicResults.isEmpty()) {
            throw new IllegalArgumentException(
                    "Risk assessment requires attendance records and published examination results for the selected semester.");
        }
        BigDecimal attendance = calculateAttendancePercentage(attendanceRecords);
        BigDecimal academic = calculateAcademicPercentage(academicResults);
        boolean attendanceRisk = attendance.compareTo(new BigDecimal("75.00")) < 0;
        boolean academicRisk = academic.compareTo(new BigDecimal("60.00")) < 0;

        RiskLevel riskLevel;
        if (attendance.compareTo(new BigDecimal("60.00")) < 0
                || academic.compareTo(new BigDecimal("40.00")) < 0
                || (attendanceRisk && academicRisk)) {
            riskLevel = RiskLevel.HIGH;
        } else if (attendanceRisk || academicRisk) {
            riskLevel = RiskLevel.MEDIUM;
        } else {
            riskLevel = RiskLevel.LOW;
        }

        BigDecimal riskScore = attendance.add(academic).divide(new BigDecimal("200"), 4, RoundingMode.HALF_UP);
        riskScore = riskScore.multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP);
        riskScore = new BigDecimal("100").subtract(riskScore).setScale(2, RoundingMode.HALF_UP);

        String cluster = attendanceRisk && academicRisk
                ? "MULTI_FACTOR"
                : attendanceRisk ? "ATTENDANCE_PRIORITY" : academicRisk ? "ACADEMICS_PRIORITY" : "ON_TRACK";
        String explanation = buildExplanation(attendance, academic, attendanceRisk, academicRisk);
        String features = """
                {"attendancePercentage":%s,"academicPercentage":%s,"attendanceRisk":%s,"academicRisk":%s}
                """.formatted(attendance, academic, attendanceRisk, academicRisk).strip();
        Instant now = Instant.now(clock);

        ModelMetadata model = modelRepository.findByModelNameAndModelVersion(
                        "campus-risk-rule-engine", "1.1")
                .orElseGet(() -> {
                    ModelMetadata newModel = new ModelMetadata();
                    newModel.setModelName("campus-risk-rule-engine");
                    newModel.setModelVersion("1.1");
                    newModel.setAlgorithm(MlAlgorithm.RULE_BASED);
                    newModel.setTargetDomain("STUDENT_ACADEMIC_RISK");
                    newModel.setMetricsJson("{\"method\":\"deterministic_rule_engine\",\"version\":1,\"confidence\":\"not_calculated\"}");
                    newModel.setActive(true);
                    newModel.setTrainedAt(now);
                    return modelRepository.save(newModel);
                });

        PredictionRecord prediction = new PredictionRecord();
        prediction.setModelMetadata(model);
        prediction.setStudent(student);
        prediction.setSemester(semester);
        prediction.setPredictionType(PredictionType.STUDENT_RISK);
        prediction.setPredictedLabel(riskLevel.name());
        prediction.setPredictedScore(riskScore);
        prediction.setConfidence(null);
        prediction.setFeatureContributionsJson(features);
        prediction.setInputSnapshotRef("student:" + studentId + ":semester:" + semesterId);
        prediction.setGeneratedAt(now);
        predictionRepository.save(prediction);

        StudentRiskAssessment assessment = new StudentRiskAssessment();
        assessment.setStudent(student);
        assessment.setSemester(semester);
        assessment.setPredictionRecord(prediction);
        assessment.setRiskLevel(riskLevel);
        assessment.setAttendanceRiskFlag(attendanceRisk);
        assessment.setAcademicRiskFlag(academicRisk);
        assessment.setClusterLabel(cluster);
        assessment.setExplanationSummary(explanation);
        assessment.setAssessedAt(now);
        riskRepository.save(assessment);
        return toResponse(assessment, attendance, academic);
    }

    @Transactional(readOnly = true)
    public List<ModelResponse> models() {
        return modelRepository.findAll().stream()
                .map(model -> new ModelResponse(
                        model.getId(),
                        model.getModelName(),
                        model.getModelVersion(),
                        model.getAlgorithm().name(),
                        model.getTargetDomain(),
                        model.isActive(),
                        model.getTrainedAt()
                ))
                .toList();
    }

    private BigDecimal calculateAttendancePercentage(Long studentId, Long semesterId) {
        return calculateAttendancePercentage(attendanceRecords(studentId, semesterId));
    }

    private List<AttendanceRecord> attendanceRecords(Long studentId, Long semesterId) {
        return attendanceRepository.findByStudentId(studentId).stream()
                .filter(record -> record.getSession().getSemester().getId().equals(semesterId))
                .filter(record -> record.getStatus() != AttendanceStatus.EXCUSED)
                .toList();
    }

    private BigDecimal calculateAttendancePercentage(List<AttendanceRecord> records) {
        if (records.isEmpty()) {
            return BigDecimal.ZERO.setScale(2);
        }
        long attended = records.stream()
                .filter(record -> record.getStatus() == AttendanceStatus.PRESENT
                        || record.getStatus() == AttendanceStatus.LATE)
                .count();
        return new BigDecimal(attended * 100)
                .divide(new BigDecimal(records.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateAcademicPercentage(Long studentId, Long semesterId) {
        return calculateAcademicPercentage(academicResults(studentId, semesterId));
    }

    private List<ExamResult> academicResults(Long studentId, Long semesterId) {
        return examResultRepository.findByStudentIdAndPublishedTrue(studentId).stream()
                .filter(result -> result.getExamSchedule().getExamination().getSemester().getId().equals(semesterId))
                .filter(result -> result.getExamSchedule().getMaxMarks().compareTo(BigDecimal.ZERO) > 0)
                .toList();
    }

    private BigDecimal calculateAcademicPercentage(List<ExamResult> results) {
        if (results.isEmpty()) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal obtained = results.stream()
                .map(ExamResult::getMarksObtained)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal maximum = results.stream()
                .map(result -> result.getExamSchedule().getMaxMarks())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return obtained.multiply(new BigDecimal("100"))
                .divide(maximum, 2, RoundingMode.HALF_UP);
    }

    private String buildExplanation(
            BigDecimal attendance,
            BigDecimal academic,
            boolean attendanceRisk,
            boolean academicRisk
    ) {
        if (attendanceRisk && academicRisk) {
            return "Attendance is " + attendance + "% and academic performance is " + academic
                    + "%; both indicators require intervention.";
        }
        if (attendanceRisk) {
            return "Attendance is " + attendance + "%, below the 75% threshold.";
        }
        if (academicRisk) {
            return "Academic performance is " + academic + "%, below the 60% threshold.";
        }
        return "Attendance and academic performance are both within the healthy thresholds.";
    }

    private boolean isVisibleToCurrentUser(StudentRiskAssessment item) {
        return isStudentVisible(item.getStudent()) && isDepartmentVisible(item.getStudent());
    }

    private boolean isStudentVisible(Student student) {
        RoleName role = access.role();
        if (role == RoleName.STUDENT) {
            return studentRepository.findByUserId(access.userId())
                    .map(current -> current.getId().equals(student.getId()))
                    .orElse(false);
        }
        return true;
    }

    private boolean isDepartmentVisible(Student student) {
        if (!access.isHod()) {
            return true;
        }
        Long departmentId = student.getCurrentProgram().getDepartment().getId();
        try {
            access.requireAcademicManager(departmentId);
            return true;
        } catch (ForbiddenOperationException ex) {
            return false;
        }
    }

    private void assertStudentVisible(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        assertStudentVisible(student);
    }

    private void assertStudentVisible(Student student) {
        if (!isStudentVisible(student)) {
            throw new ForbiddenOperationException("You can only view your own risk assessment.");
        }
        assertDepartmentVisible(student);
    }

    private void assertDepartmentVisible(Student student) {
        if (access.isHod()) {
            access.requireAcademicManager(student.getCurrentProgram().getDepartment().getId());
        }
    }

    private RiskAssessmentResponse toResponse(StudentRiskAssessment item) {
        return toResponse(
                item,
                calculateAttendancePercentage(item.getStudent().getId(), item.getSemester().getId()),
                calculateAcademicPercentage(item.getStudent().getId(), item.getSemester().getId())
        );
    }

    private RiskAssessmentResponse toResponse(
            StudentRiskAssessment item,
            BigDecimal attendanceOverride,
            BigDecimal academicOverride
    ) {
        Student student = item.getStudent();
        PredictionRecord prediction = item.getPredictionRecord();
        String features = prediction == null ? null : prediction.getFeatureContributionsJson();
        BigDecimal attendance = attendanceOverride;
        BigDecimal academic = academicOverride;
        if (features != null) {
            attendance = attendanceOverride;
        }
        return new RiskAssessmentResponse(
                item.getId(),
                student.getId(),
                student.getUser().getFullName(),
                student.getEnrollmentNumber(),
                item.getSemester().getId(),
                item.getSemester().getSemesterNumber(),
                item.getRiskLevel(),
                item.isAttendanceRiskFlag(),
                item.isAcademicRiskFlag(),
                item.getClusterLabel(),
                item.getExplanationSummary(),
                attendance,
                academic,
                prediction == null ? null : prediction.getPredictedScore(),
                prediction == null ? null : prediction.getConfidence(),
                item.getAssessedAt()
        );
    }
}
