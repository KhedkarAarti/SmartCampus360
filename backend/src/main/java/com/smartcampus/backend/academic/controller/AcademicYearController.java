package com.smartcampus.backend.academic.controller;

import com.smartcampus.backend.academic.dto.AcademicYearRequest;
import com.smartcampus.backend.academic.dto.AcademicYearResponse;
import com.smartcampus.backend.academic.entity.AcademicYearStatus;
import com.smartcampus.backend.academic.service.AcademicYearService;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.util.PaginationUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/academic-years")
public class AcademicYearController {
    private final AcademicYearService service;

    public AcademicYearController(AcademicYearService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public PagedResponse<AcademicYearResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) AcademicYearStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "startDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return service.listAcademicYears(search, status,
                PaginationUtils.toPageable(page, size, sortBy, sortDir, "startDate",
                        Set.of("id", "yearCode", "startDate", "endDate", "status", "current")));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public AcademicYearResponse get(@PathVariable Long id) {
        return service.getAcademicYear(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN')")
    public ResponseEntity<AcademicYearResponse> create(@Valid @RequestBody AcademicYearRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createAcademicYear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN')")
    public AcademicYearResponse update(@PathVariable Long id, @Valid @RequestBody AcademicYearRequest request) {
        return service.updateAcademicYear(id, request);
    }

    @PatchMapping("/{id}/current")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN')")
    public AcademicYearResponse markCurrent(@PathVariable Long id) {
        return service.markCurrent(id);
    }
}
