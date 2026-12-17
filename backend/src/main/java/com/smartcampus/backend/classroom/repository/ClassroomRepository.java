package com.smartcampus.backend.classroom.repository;

import com.smartcampus.backend.classroom.entity.Classroom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {
    List<Classroom> findByBuildingId(Long buildingId);
    List<Classroom> findByAvailableTrueOrderByCapacityAsc();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Classroom c where c.id = :id")
    java.util.Optional<Classroom> findByIdForUpdate(@Param("id") Long id);
}
