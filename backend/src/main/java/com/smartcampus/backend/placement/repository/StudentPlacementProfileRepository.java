package com.smartcampus.backend.placement.repository;

import com.smartcampus.backend.placement.entity.StudentPlacementProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentPlacementProfileRepository extends JpaRepository<StudentPlacementProfile, Long> {
}
