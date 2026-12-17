package com.smartcampus.backend.examination.repository;

import com.smartcampus.backend.examination.entity.ExamRegistration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamRegistrationRepository extends JpaRepository<ExamRegistration, Long> {
    List<ExamRegistration> findByExaminationId(Long examinationId);
    List<ExamRegistration> findByStudentId(Long studentId);
    boolean existsByExaminationIdAndStudentId(Long examinationId, Long studentId);
    long countByExaminationId(Long examinationId);
}
