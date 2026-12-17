package com.smartcampus.backend.dashboard.controller;

import com.smartcampus.backend.dashboard.dto.AdminDashboardResponse;
import com.smartcampus.backend.dashboard.service.AdminDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard/admin")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN')")
public class AdminDashboardController {
    private final AdminDashboardService service;

    public AdminDashboardController(AdminDashboardService service) {
        this.service = service;
    }

    @GetMapping
    public AdminDashboardResponse getSummary() {
        return service.getSummary();
    }
}
