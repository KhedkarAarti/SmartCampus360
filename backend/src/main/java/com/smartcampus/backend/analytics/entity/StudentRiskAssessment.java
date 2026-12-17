package com.smartcampus.backend.analytics.entity;

import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.common.entity.CreatedEntity;
import com.smartcampus.backend.student.entity.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "student_risk_assessments")
@Getter
@Setter
@NoArgsConstructor
public class StudentRiskAssessment extends CreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prediction_record_id", nullable = false)
    private PredictionRecord predictionRecord;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false, length = 20)
    private RiskLevel riskLevel;

    @Column(name = "attendance_risk_flag", nullable = false)
    private boolean attendanceRiskFlag = false;

    @Column(name = "academic_risk_flag", nullable = false)
    private boolean academicRiskFlag = false;

    @Column(name = "cluster_label", length = 60)
    private String clusterLabel;

    @Column(name = "explanation_summary", columnDefinition = "TEXT")
    private String explanationSummary;

    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt;
}
