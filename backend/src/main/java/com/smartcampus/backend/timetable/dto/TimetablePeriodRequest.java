package com.smartcampus.backend.timetable.dto;

import com.smartcampus.backend.timetable.entity.TimetableSlotType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record TimetablePeriodRequest(
        @NotNull DayOfWeek dayOfWeek,
        @NotNull @Positive Integer periodNumber,
        @NotBlank @Size(max = 60) String label,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @NotNull TimetableSlotType slotType
) {
}
