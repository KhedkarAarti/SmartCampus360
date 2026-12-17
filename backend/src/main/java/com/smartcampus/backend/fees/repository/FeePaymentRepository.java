package com.smartcampus.backend.fees.repository;

import com.smartcampus.backend.fees.entity.FeePayment;
import com.smartcampus.backend.fees.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeePaymentRepository extends JpaRepository<FeePayment, Long> {
    Optional<FeePayment> findByPaymentReference(String paymentReference);
    List<FeePayment> findByStudentFeeIdAndPaymentStatus(Long studentFeeId, PaymentStatus paymentStatus);
    List<FeePayment> findByStudentFeeId(Long studentFeeId);
    boolean existsByPaymentReferenceIgnoreCase(String paymentReference);
}
