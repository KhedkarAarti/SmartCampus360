package com.smartcampus.backend.fees;

import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.common.security.Phase8AccessService;
import com.smartcampus.backend.fees.dto.FeeDtos.PaymentRequest;
import com.smartcampus.backend.fees.entity.*;
import com.smartcampus.backend.fees.repository.FeePaymentRepository;
import com.smartcampus.backend.fees.repository.FeeStructureRepository;
import com.smartcampus.backend.fees.repository.StudentFeeRepository;
import com.smartcampus.backend.fees.service.FeeService;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.entity.Role;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FeeServiceTest {

    private FeeStructureRepository structures;
    private StudentFeeRepository studentFees;
    private FeePaymentRepository payments;
    private AcademicProgramRepository programs;
    private AcademicYearRepository years;
    private StudentRepository students;
    private UserRepository users;
    private Phase8AccessService access;
    private FeeService service;
    private StudentFee fee;

    @BeforeEach
    void setUp() {
        structures = mock(FeeStructureRepository.class);
        studentFees = mock(StudentFeeRepository.class);
        payments = mock(FeePaymentRepository.class);
        programs = mock(AcademicProgramRepository.class);
        years = mock(AcademicYearRepository.class);
        students = mock(StudentRepository.class);
        users = mock(UserRepository.class);
        access = mock(Phase8AccessService.class);
        service = new FeeService(structures, studentFees, payments, programs, years, students, users, access,
                Clock.fixed(Instant.parse("2026-12-13T00:00:00Z"), ZoneOffset.UTC));
        fee = new StudentFee();
        fee.setId(3L);
        fee.setTotalAmount(new BigDecimal("100.00"));
        fee.setDueDate(LocalDate.of(2027, 1, 10));
        fee.setStatus(FeeStatus.PENDING);
    }

    @Test
    void paymentIsRecordedAgainstOutstandingAndUpdatesStatus() {
        User accountant = User.builder().id(1L).fullName("Accountant")
                .role(Role.builder().name(RoleName.ACCOUNTANT).build()).build();
        when(access.userId()).thenReturn(1L);
        when(studentFees.findByIdForUpdate(3L)).thenReturn(Optional.of(fee));
        when(payments.findByStudentFeeIdAndPaymentStatus(3L, PaymentStatus.SUCCESS)).thenReturn(List.of());
        when(payments.existsByPaymentReferenceIgnoreCase("CASH-001")).thenReturn(false);
        when(users.findById(1L)).thenReturn(Optional.of(accountant));
        when(payments.save(any(FeePayment.class))).thenAnswer(invocation -> {
            FeePayment payment = invocation.getArgument(0);
            payment.setId(8L);
            return payment;
        });

        var response = service.recordPayment(new PaymentRequest(
                3L, "CASH-001", new BigDecimal("40.00"), PaymentMethod.CASH, "Counter payment"));

        assertEquals("CASH-001", response.paymentReference());
        assertEquals(FeeStatus.PARTIALLY_PAID, fee.getStatus());
    }

    @Test
    void paymentCannotExceedBalance() {
        when(studentFees.findByIdForUpdate(3L)).thenReturn(Optional.of(fee));
        when(payments.findByStudentFeeIdAndPaymentStatus(3L, PaymentStatus.SUCCESS)).thenReturn(List.of());
        when(payments.existsByPaymentReferenceIgnoreCase("CASH-OVER")).thenReturn(false);

        assertThrows(com.smartcampus.backend.common.exception.ConflictException.class,
                () -> service.recordPayment(new PaymentRequest(
                        3L, "CASH-OVER", new BigDecimal("100.01"), PaymentMethod.CASH, null)));
        verify(payments, never()).save(any());
    }

    @Test
    void duplicatePaymentReferenceIsRejected() {
        when(studentFees.findByIdForUpdate(3L)).thenReturn(Optional.of(fee));
        when(payments.existsByPaymentReferenceIgnoreCase("CASH-DUP")).thenReturn(true);

        assertThrows(com.smartcampus.backend.common.exception.ConflictException.class,
                () -> service.recordPayment(new PaymentRequest(
                        3L, "CASH-DUP", new BigDecimal("25.00"), PaymentMethod.CASH, null)));
        verify(payments, never()).save(any());
    }
}
