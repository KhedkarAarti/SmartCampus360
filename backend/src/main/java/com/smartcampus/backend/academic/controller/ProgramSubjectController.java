package com.smartcampus.backend.academic.controller;

import com.smartcampus.backend.academic.dto.ProgramSubjectRequest;
import com.smartcampus.backend.academic.dto.ProgramSubjectResponse;
import com.smartcampus.backend.academic.service.ProgramSubjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/program-subjects")
public class ProgramSubjectController {
    private final ProgramSubjectService service;

    public ProgramSubjectController(ProgramSubjectService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public List<ProgramSubjectResponse> list(
            @RequestParam Long programId,
            @RequestParam(required = false) Integer semesterNumber) {
        return service.listByProgram(programId, semesterNumber);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<ProgramSubjectResponse> assign(@Valid @RequestBody ProgramSubjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.assignSubject(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ProgramSubjectResponse update(@PathVariable Long id, @Valid @RequestBody ProgramSubjectRequest request) {
        return service.updateMapping(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<Void> remove(@PathVariable Long id) {
        service.removeMapping(id);
        return ResponseEntity.noContent().build();
    }
}
