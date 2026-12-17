package com.smartcampus.backend.analytics.repository;

import com.smartcampus.backend.analytics.entity.RiskLevel;
import com.smartcampus.backend.analytics.entity.StudentRiskAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentRiskAssessmentRepository extends JpaRepository<StudentRiskAssessment, Long> {
    List<StudentRiskAssessment> findByStudentIdOrderByAssessedAtDesc(Long studentId);
    List<StudentRiskAssessment> findBySemesterIdAndRiskLevel(Long semesterId, RiskLevel riskLevel);
    List<StudentRiskAssessment> findBySemesterIdOrderByAssessedAtDesc(Long semesterId);
    List<StudentRiskAssessment> findAllByOrderByAssessedAtDesc();
}
