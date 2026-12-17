package com.smartcampus.backend.examination.repository;

import com.smartcampus.backend.examination.entity.ExamSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamScheduleRepository extends JpaRepository<ExamSchedule, Long> {
    List<ExamSchedule> findByExaminationId(Long examinationId);
}
