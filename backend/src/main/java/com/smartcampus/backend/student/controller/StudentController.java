package com.smartcampus.backend.student.controller;

import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.util.PaginationUtils;
import com.smartcampus.backend.student.dto.*;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/students")
public class StudentController {
    private final StudentService service;

    public StudentController(StudentService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public PagedResponse<StudentResponse> list(
            @RequestParam(required=false) String search,
            @RequestParam(required=false) Long departmentId,
            @RequestParam(required=false) Long programId,
            @RequestParam(required=false) Long academicYearId,
            @RequestParam(required=false) Long semesterId,
            @RequestParam(required=false) StudentStatus status,
            @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size,
            @RequestParam(defaultValue="id") String sortBy,
            @RequestParam(defaultValue="asc") String sortDir) {
        return service.list(search, departmentId, programId, academicYearId, semesterId, status,
                PaginationUtils.toPageable(page, size, sortBy, sortDir, "id",
                        Set.of("id", "enrollmentNumber", "admissionDate", "academicStatus")));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentResponse me() {
        return service.getSelf();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','STUDENT')")
    public StudentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<StudentResponse> create(@Valid @RequestBody StudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','STUDENT')")
    public StudentResponse update(@PathVariable Long id, @Valid @RequestBody StudentRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public StudentResponse status(@PathVariable Long id, @RequestParam StudentStatus status) {
        return service.setStatus(id, status);
    }

    @GetMapping("/{id}/guardians")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public List<GuardianResponse> guardians(@PathVariable Long id) {
        return service.listGuardians(id);
    }

    @PostMapping("/{id}/guardians")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','STUDENT')")
    public ResponseEntity<GuardianResponse> addGuardian(@PathVariable Long id, @Valid @RequestBody GuardianRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addGuardian(id, request));
    }

    @PutMapping("/{id}/guardians/{guardianId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','STUDENT')")
    public GuardianResponse updateGuardian(@PathVariable Long id, @PathVariable Long guardianId,
                                           @Valid @RequestBody GuardianRequest request) {
        return service.updateGuardian(id, guardianId, request);
    }

    @DeleteMapping("/{id}/guardians/{guardianId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','STUDENT')")
    public ResponseEntity<Void> removeGuardian(@PathVariable Long id, @PathVariable Long guardianId) {
        service.removeGuardian(id, guardianId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/enrollments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','STUDENT')")
    public List<EnrollmentResponse> enrollments(@PathVariable Long id) {
        return service.listEnrollments(id);
    }

    @PutMapping("/{id}/enrollments/{enrollmentId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public EnrollmentResponse updateEnrollment(@PathVariable Long id, @PathVariable Long enrollmentId,
                                               @Valid @RequestBody EnrollmentRequest request) {
        return service.updateEnrollment(id, enrollmentId, request);
    }

    @PostMapping("/{id}/enrollments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<EnrollmentResponse> addEnrollment(@PathVariable Long id,
                                                             @Valid @RequestBody EnrollmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createEnrollment(id, request));
    }
}
