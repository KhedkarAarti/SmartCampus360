package com.smartcampus.backend.dashboard.controller;

import com.smartcampus.backend.dashboard.dto.HodDashboardResponse;
import com.smartcampus.backend.dashboard.service.HodDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard/hod")
@PreAuthorize("hasRole('HOD')")
public class HodDashboardController {
    private final HodDashboardService service;

    public HodDashboardController(HodDashboardService service) {
        this.service = service;
    }

    @GetMapping
    public HodDashboardResponse getDashboard() {
        return service.getDashboard();
    }
}
