package com.smartcampus.backend.placement.repository;

import com.smartcampus.backend.placement.entity.PlacementDrive;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlacementDriveRepository extends JpaRepository<PlacementDrive, Long> {
    List<PlacementDrive> findByJobPostingId(Long jobPostingId);
}
