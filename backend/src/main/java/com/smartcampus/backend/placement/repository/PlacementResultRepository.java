package com.smartcampus.backend.placement.repository;

import com.smartcampus.backend.placement.entity.PlacementResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface PlacementResultRepository extends JpaRepository<PlacementResult, Long> {
    Optional<PlacementResult> findByApplicationId(Long applicationId);
    Page<PlacementResult> findAllBy(Pageable pageable);
    Page<PlacementResult> findByApplicationStudentId(Long studentId, Pageable pageable);
}
