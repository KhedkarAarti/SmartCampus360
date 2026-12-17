package com.smartcampus.backend.academic.controller;

import com.smartcampus.backend.academic.dto.AcademicProgramRequest;
import com.smartcampus.backend.academic.dto.AcademicProgramResponse;
import com.smartcampus.backend.academic.dto.ActiveStatusRequest;
import com.smartcampus.backend.academic.entity.DegreeLevel;
import com.smartcampus.backend.academic.service.AcademicProgramService;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.util.PaginationUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/academic-programs")
public class AcademicProgramController {
    private final AcademicProgramService service;

    public AcademicProgramController(AcademicProgramService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public PagedResponse<AcademicProgramResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) DegreeLevel degreeLevel,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return service.listPrograms(search, departmentId, degreeLevel, active,
                PaginationUtils.toPageable(page, size, sortBy, sortDir, "name",
                        Set.of("id", "code", "name", "degreeLevel", "active")));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public AcademicProgramResponse get(@PathVariable Long id) {
        return service.getProgram(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<AcademicProgramResponse> create(@Valid @RequestBody AcademicProgramRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createProgram(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public AcademicProgramResponse update(@PathVariable Long id, @Valid @RequestBody AcademicProgramRequest request) {
        return service.updateProgram(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public AcademicProgramResponse status(@PathVariable Long id, @Valid @RequestBody ActiveStatusRequest request) {
        return service.updateProgramStatus(id, request.active());
    }
}
