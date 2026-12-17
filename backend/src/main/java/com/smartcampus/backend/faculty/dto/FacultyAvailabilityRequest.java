package com.smartcampus.backend.faculty.dto;

import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;

public record FacultyAvailabilityRequest(@NotNull Long academicYearId, @NotNull DayOfWeek dayOfWeek,
                                         @NotNull LocalTime startTime, @NotNull LocalTime endTime,
                                         boolean available, String remarks) {}
