package com.smartcampus.backend.analytics.repository;

import com.smartcampus.backend.analytics.entity.ModelMetadata;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ModelMetadataRepository extends JpaRepository<ModelMetadata, Long> {
    Optional<ModelMetadata> findByModelNameAndModelVersion(String modelName, String modelVersion);
}
