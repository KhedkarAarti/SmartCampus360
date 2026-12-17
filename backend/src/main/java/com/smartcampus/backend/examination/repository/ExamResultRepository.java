package com.smartcampus.backend.examination.repository;

import com.smartcampus.backend.examination.entity.ExamResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {
    List<ExamResult> findByExamScheduleId(Long examScheduleId);
    List<ExamResult> findByStudentIdAndPublishedTrue(Long studentId);
    Optional<ExamResult> findByExamScheduleIdAndStudentId(Long examScheduleId, Long studentId);
    List<ExamResult> findByExamScheduleExaminationId(Long examinationId);
}
