package com.smartcampus.backend.examination.controller;

import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.examination.dto.ExaminationDtos.*;
import com.smartcampus.backend.examination.service.ExaminationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/examinations")
public class ExaminationController {

    private final ExaminationService examinations;

    public ExaminationController(ExaminationService examinations) {
        this.examinations = examinations;
    }

    @GetMapping("/reports")
    public ExaminationReport report(@RequestParam(required = false) Long examinationId) {
        return examinations.report(examinationId);
    }

    @GetMapping("/my-registrations")
    public PagedResponse<RegistrationResponse> myRegistrations(
            @PageableDefault(size = 20, sort = "registeredAt") Pageable pageable
    ) {
        return examinations.myRegistrations(pageable);
    }

    @GetMapping("/my-results")
    public PagedResponse<ResultResponse> myResults(
            @PageableDefault(size = 20, sort = "publishedAt") Pageable pageable
    ) {
        return examinations.myResults(pageable);
    }

    @GetMapping
    public PagedResponse<ExaminationResponse> list(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Long semesterId,
            @PageableDefault(size = 20, sort = "startDate") Pageable pageable
    ) {
        return examinations.list(active, semesterId, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExaminationResponse create(@Valid @RequestBody ExaminationRequest request) {
        return examinations.create(request);
    }

    @GetMapping("/{id}")
    public ExaminationResponse get(@PathVariable Long id) {
        return examinations.get(id);
    }

    @PutMapping("/{id}")
    public ExaminationResponse update(@PathVariable Long id, @Valid @RequestBody ExaminationRequest request) {
        return examinations.update(id, request);
    }

    @PatchMapping("/{id}/active")
    public ExaminationResponse setActive(@PathVariable Long id, @RequestParam boolean active) {
        return examinations.setActive(id, active);
    }

    @GetMapping("/{id}/schedules")
    public List<ScheduleResponse> schedules(@PathVariable Long id) {
        return examinations.listSchedules(id);
    }

    @PostMapping("/{id}/schedules")
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleResponse createSchedule(
            @PathVariable Long id,
            @Valid @RequestBody ScheduleRequest request
    ) {
        return examinations.createSchedule(id, request);
    }

    @PutMapping("/{id}/schedules/{scheduleId}")
    public ScheduleResponse updateSchedule(
            @PathVariable Long id,
            @PathVariable Long scheduleId,
            @Valid @RequestBody ScheduleRequest request
    ) {
        return examinations.updateSchedule(id, scheduleId, request);
    }

    @DeleteMapping("/{id}/schedules/{scheduleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelSchedule(@PathVariable Long id, @PathVariable Long scheduleId) {
        examinations.cancelSchedule(id, scheduleId);
    }

    @GetMapping("/{id}/registrations")
    public PagedResponse<RegistrationResponse> registrations(
            @PathVariable Long id,
            @PageableDefault(size = 20, sort = "registeredAt") Pageable pageable
    ) {
        return examinations.listRegistrations(id, pageable);
    }

    @PostMapping("/{id}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(
            @PathVariable Long id,
            @Valid @RequestBody RegistrationRequest request
    ) {
        return examinations.register(id, request);
    }

    @GetMapping("/{id}/results")
    public PagedResponse<ResultResponse> results(
            @PathVariable Long id,
            @PageableDefault(size = 50, sort = "studentName") Pageable pageable
    ) {
        return examinations.listResults(id, pageable);
    }

    @PostMapping("/{id}/results")
    @ResponseStatus(HttpStatus.CREATED)
    public ResultResponse recordResult(
            @PathVariable Long id,
            @Valid @RequestBody ResultRequest request
    ) {
        return examinations.recordResult(id, request);
    }

    @PutMapping("/{id}/results")
    public ResultResponse updateResult(
            @PathVariable Long id,
            @Valid @RequestBody ResultRequest request
    ) {
        return examinations.recordResult(id, request);
    }

    @PostMapping("/{id}/publish")
    public ExaminationResponse publish(@PathVariable Long id) {
        return examinations.publish(id);
    }
}
