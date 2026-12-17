package com.smartcampus.backend.analytics.repository;

import com.smartcampus.backend.analytics.entity.PredictionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PredictionRecordRepository extends JpaRepository<PredictionRecord, Long> {
    List<PredictionRecord> findByStudentIdOrderByGeneratedAtDesc(Long studentId);
}
