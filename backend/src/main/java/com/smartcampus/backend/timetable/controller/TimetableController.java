package com.smartcampus.backend.timetable.controller;

import com.smartcampus.backend.timetable.dto.*;
import com.smartcampus.backend.timetable.service.TimetableService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/timetables")
public class TimetableController {
    private final TimetableService service;

    public TimetableController(TimetableService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public List<TimetableResponse> list(@RequestParam(required = false) Long programId,
                                        @RequestParam(required = false) Long semesterId) {
        return service.list(programId, semesterId);
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('FACULTY','STUDENT')")
    public List<TimetableResponse> myTimetable() {
        return service.myTimetable();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<TimetableResponse> create(@Valid @RequestBody TimetableCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PostMapping("/generate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<TimetableResponse> generate(@Valid @RequestBody TimetableGenerationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.generate(request));
    }

    @PostMapping("/conflicts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public TimetableConflictResponse conflicts(@Valid @RequestBody TimetableConflictRequest request) {
        return service.checkConflict(request);
    }

    @GetMapping("/faculty/{facultyId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public List<TimetableResponse> byFaculty(@PathVariable Long facultyId) {
        return service.byFaculty(facultyId);
    }

    @GetMapping("/classrooms/{classroomId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public List<TimetableResponse> byClassroom(@PathVariable Long classroomId) {
        return service.byClassroom(classroomId);
    }

    @GetMapping("/programs/{programId}/semesters/{semesterId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public List<TimetableResponse> byClass(@PathVariable Long programId, @PathVariable Long semesterId) {
        return service.list(programId, semesterId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public TimetableResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/{id}/entries")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public List<TimetableEntryResponse> entries(@PathVariable Long id) {
        return service.listEntries(id);
    }

    @PutMapping("/{id}/periods")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public TimetableResponse updatePeriods(@PathVariable Long id,
            @RequestBody @Valid List<@Valid TimetablePeriodRequest> periods) {
        return service.updatePeriods(id, periods);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public TimetableResponse approve(@PathVariable Long id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/entries")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<TimetableEntryResponse> addEntry(@PathVariable Long id,
            @Valid @RequestBody TimetableEntryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addEntry(id, request));
    }

    @PutMapping("/{id}/entries/{entryId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public TimetableEntryResponse updateEntry(@PathVariable Long id, @PathVariable Long entryId,
            @Valid @RequestBody TimetableEntryRequest request) {
        return service.updateEntry(id, entryId, request);
    }

    @DeleteMapping("/{id}/entries/{entryId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<Void> deleteEntry(@PathVariable Long id, @PathVariable Long entryId) {
        service.deleteEntry(id, entryId);
        return ResponseEntity.noContent().build();
    }
}
