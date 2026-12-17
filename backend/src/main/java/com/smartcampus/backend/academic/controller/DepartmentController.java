package com.smartcampus.backend.academic.controller;

import com.smartcampus.backend.academic.dto.DepartmentRequest;
import com.smartcampus.backend.academic.dto.DepartmentResponse;
import com.smartcampus.backend.academic.dto.ActiveStatusRequest;
import com.smartcampus.backend.academic.service.DepartmentService;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.util.PaginationUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {
    private final DepartmentService service;

    public DepartmentController(DepartmentService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public PagedResponse<DepartmentResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return service.listDepartments(search, active,
                PaginationUtils.toPageable(page, size, sortBy, sortDir, "name",
                        Set.of("id", "code", "name", "active")));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public DepartmentResponse get(@PathVariable Long id) {
        return service.getDepartment(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN')")
    public ResponseEntity<DepartmentResponse> create(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createDepartment(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN')")
    public DepartmentResponse update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return service.updateDepartment(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN')")
    public DepartmentResponse status(@PathVariable Long id, @Valid @RequestBody ActiveStatusRequest request) {
        return service.updateDepartmentStatus(id, request.active());
    }
}
