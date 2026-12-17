package com.smartcampus.backend.analytics.entity;

import com.smartcampus.backend.common.entity.CreatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "model_metadata",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_model_metadata_name_version",
                columnNames = {"model_name", "model_version"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class ModelMetadata extends CreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;

    @Column(name = "model_version", nullable = false, length = 40)
    private String modelVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "algorithm", nullable = false, length = 50)
    private MlAlgorithm algorithm;

    @Column(name = "target_domain", nullable = false, length = 60)
    private String targetDomain;

    @Column(name = "metrics_json", columnDefinition = "TEXT")
    private String metricsJson;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "trained_at", nullable = false)
    private Instant trainedAt;
}
