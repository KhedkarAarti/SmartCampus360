package com.smartcampus.backend.academic.controller;

import com.smartcampus.backend.academic.dto.SemesterRequest;
import com.smartcampus.backend.academic.dto.SemesterResponse;
import com.smartcampus.backend.academic.entity.SemesterStatus;
import com.smartcampus.backend.academic.service.SemesterService;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.util.PaginationUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/semesters")
public class SemesterController {
    private final SemesterService service;

    public SemesterController(SemesterService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public PagedResponse<SemesterResponse> list(
            @RequestParam(required = false) Long programId,
            @RequestParam(required = false) Long academicYearId,
            @RequestParam(required = false) SemesterStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "semesterNumber") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return service.listSemesters(programId, academicYearId, status,
                PaginationUtils.toPageable(page, size, sortBy, sortDir, "semesterNumber",
                        Set.of("id", "semesterNumber", "name", "startDate", "endDate", "status")));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public SemesterResponse get(@PathVariable Long id) {
        return service.getSemester(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<SemesterResponse> create(@Valid @RequestBody SemesterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createSemester(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public SemesterResponse update(@PathVariable Long id, @Valid @RequestBody SemesterRequest request) {
        return service.updateSemester(id, request);
    }
}
