package com.smartcampus.backend.attendance.repository;

import com.smartcampus.backend.attendance.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import java.time.LocalTime;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {
    Optional<AttendanceSession> findBySessionCode(String sessionCode);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from AttendanceSession s where s.id = :id")
    Optional<AttendanceSession> findByIdForUpdate(@Param("id") Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from AttendanceSession s where s.sessionCode = :code")
    Optional<AttendanceSession> findBySessionCodeForUpdate(@Param("code") String code);
    List<AttendanceSession> findBySubjectIdAndSemesterId(Long subjectId, Long semesterId);
    List<AttendanceSession> findBySemesterIdOrderBySessionDateDescStartTimeAsc(Long semesterId);
    boolean existsBySemesterIdAndSubjectIdAndSessionDateAndStartTime(
            Long semesterId, Long subjectId, LocalDate sessionDate, LocalTime startTime);
}
