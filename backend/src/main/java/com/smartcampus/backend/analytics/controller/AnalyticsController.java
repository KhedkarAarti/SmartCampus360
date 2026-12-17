package com.smartcampus.backend.analytics.controller;

import com.smartcampus.backend.analytics.dto.RiskAnalyticsDtos.*;
import com.smartcampus.backend.analytics.entity.RiskLevel;
import com.smartcampus.backend.analytics.service.RiskAnalyticsService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final RiskAnalyticsService service;

    public AnalyticsController(RiskAnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/risk-assessments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public List<RiskAssessmentResponse> assessments(
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) RiskLevel riskLevel
    ) {
        return service.listAssessments(semesterId, riskLevel);
    }

    @GetMapping({"/risk", "/risk-assessment"})
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public RiskDashboardResponse dashboard(
            @RequestParam(required = false) Long semesterId
    ) {
        return service.dashboard(semesterId);
    }

    @GetMapping("/students/{studentId}/risk-assessments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public List<RiskAssessmentResponse> studentAssessments(@PathVariable Long studentId) {
        return service.studentAssessments(studentId);
    }

    @GetMapping("/students/{studentId}/risk")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY','STUDENT')")
    public RiskAssessmentResponse studentRisk(
            @PathVariable Long studentId,
            @RequestParam(required = false) Long semesterId
    ) {
        return service.latestStudentAssessment(studentId, semesterId);
    }

    @PostMapping({"/risk-assessments/generate", "/risk-assessments"})
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public RiskAssessmentResponse generate(
            @RequestParam Long studentId,
            @RequestParam Long semesterId
    ) {
        return service.generate(studentId, semesterId);
    }

    @GetMapping("/models")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public List<ModelResponse> models() {
        return service.models();
    }
}
