package com.smartcampus.backend.classroom.repository;

import com.smartcampus.backend.classroom.entity.Building;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BuildingRepository extends JpaRepository<Building, Long> {
    Optional<Building> findByCodeIgnoreCase(String code);
}
