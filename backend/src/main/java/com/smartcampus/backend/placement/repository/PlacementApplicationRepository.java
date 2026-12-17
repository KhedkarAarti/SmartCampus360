package com.smartcampus.backend.placement.repository;

import com.smartcampus.backend.placement.entity.PlacementApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface PlacementApplicationRepository extends JpaRepository<PlacementApplication, Long> {
    List<PlacementApplication> findByStudentId(Long studentId);
    List<PlacementApplication> findByJobPostingId(Long jobPostingId);
    Page<PlacementApplication> findAllBy(Pageable pageable);
    Page<PlacementApplication> findByStudentId(Long studentId, Pageable pageable);
    Page<PlacementApplication> findByPlacementDriveId(Long placementDriveId, Pageable pageable);
    boolean existsByJobPostingIdAndStudentId(Long jobPostingId, Long studentId);
    long countByJobPostingId(Long jobPostingId);
    long countByPlacementDriveId(Long placementDriveId);
}
