package com.smartcampus.backend.timetable.dto;

import com.smartcampus.backend.timetable.entity.TimetableSlotType;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record TimetableEntryResponse(
        Long id,
        Long timetableId,
        Long periodId,
        Long subjectId,
        String subjectCode,
        String subjectName,
        Long facultyId,
        String facultyName,
        Long classroomId,
        String classroomName,
        DayOfWeek dayOfWeek,
        Integer periodNumber,
        String periodLabel,
        LocalTime startTime,
        LocalTime endTime,
        TimetableSlotType slotType
) {
}
