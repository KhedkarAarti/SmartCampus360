package com.smartcampus.backend.timetable.dto;

import com.smartcampus.backend.timetable.entity.TimetableSlotType;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record TimetablePeriodResponse(
        Long id,
        DayOfWeek dayOfWeek,
        Integer periodNumber,
        String label,
        LocalTime startTime,
        LocalTime endTime,
        TimetableSlotType slotType
) {
}
