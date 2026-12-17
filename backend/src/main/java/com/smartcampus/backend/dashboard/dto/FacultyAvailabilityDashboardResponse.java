package com.smartcampus.backend.dashboard.dto;

public record FacultyAvailabilityDashboardResponse(
        String academicYearCode,
        long totalSlots,
        long availableSlots,
        long facultyWithAvailability
) {}
