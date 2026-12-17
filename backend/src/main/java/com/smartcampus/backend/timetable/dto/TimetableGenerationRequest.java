package com.smartcampus.backend.timetable.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record TimetableGenerationRequest(
        @NotNull Long programId,
        @NotNull Long semesterId,
        @NotNull Long academicYearId,
        @NotBlank @Size(max = 120) String title,
        @NotNull LocalDate effectiveFrom,
        LocalDate effectiveTo,
        @NotEmpty List<@Valid TimetablePeriodRequest> periods,
        @NotEmpty List<@Valid SubjectLectureRequirement> subjects,
        @Min(1) @Max(60) Integer maxLecturesPerFacultyPerWeek
) {
}
