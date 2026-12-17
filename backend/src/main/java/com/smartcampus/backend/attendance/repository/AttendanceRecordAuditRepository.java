package com.smartcampus.backend.attendance.repository;

import com.smartcampus.backend.attendance.entity.AttendanceRecordAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttendanceRecordAuditRepository extends JpaRepository<AttendanceRecordAudit, Long> {
    List<AttendanceRecordAudit> findByAttendanceRecordIdOrderByChangedAtDesc(Long attendanceRecordId);
}
