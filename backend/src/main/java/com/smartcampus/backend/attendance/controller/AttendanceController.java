package com.smartcampus.backend.attendance.controller;

import com.smartcampus.backend.attendance.dto.*;
import com.smartcampus.backend.attendance.entity.AttendanceStatus;
import com.smartcampus.backend.attendance.service.AttendanceService;
import com.smartcampus.backend.common.dto.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {
    private final AttendanceService service;

    public AttendanceController(AttendanceService service) {
        this.service = service;
    }

    @GetMapping("/sessions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public PagedResponse<AttendanceSessionResponse> sessions(
            @RequestParam(required = false) Long semesterId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return page(service.listSessions(semesterId), page, size);
    }

    @PostMapping("/sessions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public ResponseEntity<AttendanceSessionResponse> createSession(
            @Valid @RequestBody AttendanceSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createSession(request));
    }

    @GetMapping("/sessions/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public AttendanceSessionResponse session(@PathVariable Long id) {
        return service.getSession(id);
    }

    @GetMapping("/sessions/{id}/students")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public List<AttendanceStudentOption> students(@PathVariable Long id) {
        return service.sessionStudents(id);
    }

    @PostMapping("/sessions/{id}/start")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public AttendanceSessionResponse start(@PathVariable Long id) {
        return service.startSession(id);
    }

    @PostMapping("/sessions/{id}/close")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public AttendanceSessionResponse close(@PathVariable Long id) {
        return service.closeSession(id);
    }

    @PostMapping("/sessions/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public AttendanceSessionResponse cancel(@PathVariable Long id) {
        return service.cancelSession(id);
    }

    @GetMapping("/sessions/{id}/qr")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public QrAttendanceResponse qr(@PathVariable Long id) {
        return service.createQr(id);
    }

    @PostMapping("/sessions/{id}/records")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public ResponseEntity<AttendanceRecordResponse> markManually(
            @PathVariable Long id, @Valid @RequestBody ManualAttendanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.markManually(id, request));
    }

    @PostMapping("/mark")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<AttendanceRecordResponse> mark(@Valid @RequestBody MarkAttendanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.markWithQr(request));
    }

    @GetMapping("/records")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public PagedResponse<AttendanceRecordResponse> records(
            @RequestParam(required = false) Long sessionId,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) AttendanceStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return page(service.listRecords(sessionId, studentId, status), page, size);
    }

    @PutMapping("/records/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public AttendanceRecordResponse updateRecord(
            @PathVariable Long id, @Valid @RequestBody AttendanceRecordUpdateRequest request) {
        return service.updateRecord(id, request);
    }

    @GetMapping("/records/{id}/audit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public List<AttendanceAuditResponse> audit(@PathVariable Long id) {
        return service.getAuditHistory(id);
    }

    @GetMapping("/students/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public StudentAttendanceSummary studentSummary(@PathVariable Long id) {
        return service.studentSummary(id);
    }

    @GetMapping({"/reports", "/analytics"})
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public AttendanceAnalyticsResponse analytics(@RequestParam(required = false) Long semesterId) {
        return service.analytics(semesterId);
    }

    private <T> PagedResponse<T> page(List<T> content, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100.");
        }
        int from = Math.min(page * size, content.size());
        int to = Math.min(from + size, content.size());
        return PagedResponse.from(new PageImpl<>(content.subList(from, to), PageRequest.of(page, size), content.size()));
    }
}
