package com.smartcampus.backend.dashboard.controller;

import com.smartcampus.backend.dashboard.dto.FacultyAvailabilityDashboardResponse;
import com.smartcampus.backend.dashboard.service.CollegeAdminDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard/college-admin")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'COLLEGE_ADMIN')")
public class CollegeAdminDashboardController {
    private final CollegeAdminDashboardService service;

    public CollegeAdminDashboardController(CollegeAdminDashboardService service) {
        this.service = service;
    }

    @GetMapping("/faculty-availability")
    public FacultyAvailabilityDashboardResponse facultyAvailability() {
        return service.facultyAvailability();
    }
}
