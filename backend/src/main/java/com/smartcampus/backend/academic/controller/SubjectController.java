package com.smartcampus.backend.academic.controller;

import com.smartcampus.backend.academic.dto.ActiveStatusRequest;
import com.smartcampus.backend.academic.dto.SubjectRequest;
import com.smartcampus.backend.academic.dto.SubjectResponse;
import com.smartcampus.backend.academic.entity.SubjectType;
import com.smartcampus.backend.academic.service.SubjectService;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.util.PaginationUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {
    private final SubjectService service;

    public SubjectController(SubjectService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public PagedResponse<SubjectResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) SubjectType subjectType,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return service.listSubjects(search, departmentId, subjectType, active,
                PaginationUtils.toPageable(page, size, sortBy, sortDir, "name",
                        Set.of("id", "code", "name", "credits", "subjectType", "active")));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public SubjectResponse get(@PathVariable Long id) {
        return service.getSubject(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<SubjectResponse> create(@Valid @RequestBody SubjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createSubject(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public SubjectResponse update(@PathVariable Long id, @Valid @RequestBody SubjectRequest request) {
        return service.updateSubject(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public SubjectResponse status(@PathVariable Long id, @Valid @RequestBody ActiveStatusRequest request) {
        return service.updateSubjectStatus(id, request.active());
    }
}
