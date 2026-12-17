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

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "prediction_records")
@Getter
@Setter
@NoArgsConstructor
public class PredictionRecord extends CreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "model_metadata_id", nullable = false)
    private ModelMetadata modelMetadata;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "semester_id")
    private Semester semester;

    @Enumerated(EnumType.STRING)
    @Column(name = "prediction_type", nullable = false, length = 40)
    private PredictionType predictionType;

    @Column(name = "predicted_label", nullable = false, length = 60)
    private String predictedLabel;

    @Column(name = "predicted_score", precision = 6, scale = 2)
    private BigDecimal predictedScore;

    @Column(name = "confidence", precision = 5, scale = 4)
    private BigDecimal confidence;

    @Column(name = "feature_contributions_json", columnDefinition = "TEXT")
    private String featureContributionsJson;

    @Column(name = "input_snapshot_ref", length = 120)
    private String inputSnapshotRef;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;
}
