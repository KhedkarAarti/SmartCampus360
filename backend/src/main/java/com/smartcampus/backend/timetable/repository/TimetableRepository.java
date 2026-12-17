package com.smartcampus.backend.timetable.repository;

import com.smartcampus.backend.timetable.entity.Timetable;
import com.smartcampus.backend.timetable.entity.TimetableStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface TimetableRepository extends JpaRepository<Timetable, Long> {
    List<Timetable> findBySemesterIdAndStatus(Long semesterId, TimetableStatus status);
    List<Timetable> findByProgramIdAndSemesterIdOrderByVersionNumberDesc(Long programId, Long semesterId);
    List<Timetable> findByStatus(TimetableStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Timetable t where t.id = :id")
    java.util.Optional<Timetable> findByIdForUpdate(@Param("id") Long id);
}
