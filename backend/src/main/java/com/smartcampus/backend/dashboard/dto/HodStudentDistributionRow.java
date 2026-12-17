package com.smartcampus.backend.dashboard.dto;

public record HodStudentDistributionRow(
        Long programId,
        String programName,
        Long semesterId,
        String semesterName,
        Integer semesterNumber,
        long studentCount
) {}
