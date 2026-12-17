package com.smartcampus.backend.placement.repository;

import com.smartcampus.backend.placement.entity.JobPosting;
import com.smartcampus.backend.placement.entity.JobPostingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {
    List<JobPosting> findByStatus(JobPostingStatus status);

    @EntityGraph(attributePaths = {"company", "academicYear", "eligibleDepartments", "eligiblePrograms"})
    Page<JobPosting> findAllBy(Pageable pageable);

    @EntityGraph(attributePaths = {"company", "academicYear", "eligibleDepartments", "eligiblePrograms"})
    Page<JobPosting> findByStatus(JobPostingStatus status, Pageable pageable);
}
