package com.smartcampus.backend.examination.dto;

import com.smartcampus.backend.examination.entity.ExamResultStatus;
import com.smartcampus.backend.examination.entity.ExamScheduleStatus;
import com.smartcampus.backend.examination.entity.ExamType;
import com.smartcampus.backend.examination.entity.ExaminationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ExaminationDtos {
    private ExaminationDtos() { }

    public record ExaminationRequest(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 40) String examCode,
            @NotNull ExamType examType,
            @NotNull Long academicYearId,
            @NotNull Long semesterId,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate
    ) { }

    public record ScheduleRequest(
            @NotNull Long subjectId,
            @NotNull Long classroomId,
            @NotNull LocalDate examDate,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotNull @DecimalMin(value = "0.01") BigDecimal maxMarks,
            @NotNull @DecimalMin(value = "0.00") BigDecimal passingMarks
    ) { }

    public record RegistrationRequest(@NotNull Long studentId) { }

    public record ResultRequest(
            @NotNull Long scheduleId,
            @NotNull Long studentId,
            @NotNull @DecimalMin(value = "0.00") BigDecimal marksObtained,
            @Size(max = 255) String remarks
    ) { }

    public record ExaminationResponse(
            Long id,
            String name,
            String examCode,
            ExamType examType,
            Long academicYearId,
            String academicYear,
            Long semesterId,
            Integer semesterNumber,
            Long programId,
            String programName,
            Long departmentId,
            String departmentName,
            LocalDate startDate,
            LocalDate endDate,
            ExaminationStatus status,
            boolean active
    ) { }

    public record ScheduleResponse(
            Long id,
            Long examinationId,
            Long subjectId,
            String subjectCode,
            String subjectName,
            Long classroomId,
            String classroomName,
            Integer seatingCapacity,
            LocalDate examDate,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal maxMarks,
            BigDecimal passingMarks,
            long registrationCount,
            ExamScheduleStatus status
    ) { }

    public record RegistrationResponse(
            Long id,
            String examinationName,
            String examCode,
            Long studentId,
            String studentName,
            String enrollmentNumber,
            String seatNumber,
            String status
    ) { }

    public record ResultResponse(
            Long id,
            String examinationName,
            Long scheduleId,
            String subjectName,
            Long studentId,
            String studentName,
            String enrollmentNumber,
            BigDecimal marksObtained,
            BigDecimal maxMarks,
            BigDecimal percentage,
            ExamResultStatus resultStatus,
            String remarks,
            boolean published
    ) { }

    public record ExaminationReport(
            long examinations,
            long registeredStudents,
            long results,
            long passed,
            long failed,
            BigDecimal averagePercentage,
            List<SubjectPerformance> subjectPerformance,
            List<StudentPerformance> studentPerformance
    ) { }

    public record SubjectPerformance(
            Long subjectId,
            String subjectCode,
            String subjectName,
            long resultCount,
            long passed,
            long failed,
            BigDecimal averagePercentage
    ) { }

    public record StudentPerformance(
            Long studentId,
            String studentName,
            String enrollmentNumber,
            long resultCount,
            long passed,
            BigDecimal averagePercentage
    ) { }
}
