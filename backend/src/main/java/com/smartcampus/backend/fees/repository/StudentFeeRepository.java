package com.smartcampus.backend.fees.repository;

import com.smartcampus.backend.fees.entity.StudentFee;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StudentFeeRepository extends JpaRepository<StudentFee, Long>, JpaSpecificationExecutor<StudentFee> {
    List<StudentFee> findByStudentId(Long studentId);
    boolean existsByStudentIdAndFeeStructureId(Long studentId, Long feeStructureId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from StudentFee f where f.id = :id")
    java.util.Optional<StudentFee> findByIdForUpdate(@Param("id") Long id);
}
