package com.smartcampus.backend.fees.dto;

import com.smartcampus.backend.fees.entity.FeeCategory;
import com.smartcampus.backend.fees.entity.FeeStatus;
import com.smartcampus.backend.fees.entity.PaymentMethod;
import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.AcademicYear;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class FeeDtos {
    private FeeDtos() { }

    public record FeeStructureRequest(
            @NotNull Long programId,
            @NotNull Long academicYearId,
            @NotNull Integer semesterNumber,
            @NotNull FeeCategory feeCategory,
            @NotBlank @Size(max = 120) String title,
            @NotNull @DecimalMin(value = "0.00") BigDecimal amount,
            @NotNull LocalDate dueDate,
            @NotBlank @Size(max = 40) String applicableStudentCategory,
            boolean active
    ) { }

    public record AssignFeeRequest(@NotNull Long feeStructureId) { }

    public record PaymentRequest(
            @NotNull Long studentFeeId,
            @NotBlank @Size(max = 80) String paymentReference,
            @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
            @NotNull PaymentMethod paymentMethod,
            @Size(max = 255) String remarks
    ) { }

    public record FeeStructureResponse(
            Long id,
            Long programId,
            String programName,
            Long academicYearId,
            String academicYear,
            Integer semesterNumber,
            FeeCategory feeCategory,
            String title,
            BigDecimal amount,
            LocalDate dueDate,
            String applicableStudentCategory,
            boolean active
    ) { }

    public record FeeLookups(
            List<ProgramLookup> programs,
            List<YearLookup> academicYears
    ) { }

    public record ProgramLookup(Long id, String code, String name) { }
    public record YearLookup(Long id, String yearCode, LocalDate startDate, LocalDate endDate) { }
    public record EligibleStudent(Long id, String fullName, String enrollmentNumber, String category) { }

    public record PaymentResponse(
            Long id,
            String paymentReference,
            BigDecimal amount,
            PaymentMethod paymentMethod,
            String status,
            Instant paidAt,
            String recordedBy
    ) { }

    public record StudentFeeResponse(
            Long id,
            Long studentId,
            String studentName,
            String enrollmentNumber,
            Long structureId,
            String feeTitle,
            FeeCategory category,
            String programName,
            String academicYear,
            Integer semesterNumber,
            BigDecimal totalAmount,
            BigDecimal amountPaid,
            BigDecimal outstandingBalance,
            LocalDate dueDate,
            FeeStatus status,
            List<PaymentResponse> payments
    ) { }

    public record PaymentReceipt(
            String receiptNumber,
            String studentName,
            String enrollmentNumber,
            String feeTitle,
            BigDecimal amount,
            PaymentMethod paymentMethod,
            Instant paidAt,
            String paymentReference,
            String recordedBy
    ) { }

    public record ProgramCollection(
            Long programId,
            String programName,
            BigDecimal assigned,
            BigDecimal collected,
            BigDecimal outstanding
    ) { }

    public record FeeReport(
            BigDecimal totalAssigned,
            BigDecimal totalCollected,
            BigDecimal totalPending,
            BigDecimal totalOverdue,
            List<ProgramCollection> programCollections
    ) { }
}
