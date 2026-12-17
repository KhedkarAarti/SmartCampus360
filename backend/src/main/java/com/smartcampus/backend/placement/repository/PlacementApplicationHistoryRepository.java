package com.smartcampus.backend.placement.repository;

import com.smartcampus.backend.placement.entity.PlacementApplicationHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlacementApplicationHistoryRepository extends JpaRepository<PlacementApplicationHistory, Long> {
    List<PlacementApplicationHistory> findByApplicationIdOrderByModifiedAtDesc(Long applicationId);
}
