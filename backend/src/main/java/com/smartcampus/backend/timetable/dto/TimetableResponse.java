package com.smartcampus.backend.timetable.dto;

import com.smartcampus.backend.timetable.entity.TimetableStatus;

import java.time.LocalDate;
import java.util.List;

public record TimetableResponse(
        Long id,
        Long programId,
        String programName,
        Long semesterId,
        Integer semesterNumber,
        Long academicYearId,
        String academicYearCode,
        String title,
        Integer versionNumber,
        TimetableStatus status,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        List<TimetablePeriodResponse> periods,
        List<TimetableEntryResponse> entries
) {
}
