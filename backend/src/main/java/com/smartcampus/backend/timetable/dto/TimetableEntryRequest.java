package com.smartcampus.backend.timetable.dto;

import com.smartcampus.backend.timetable.entity.TimetableSlotType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TimetableEntryRequest(
        @NotNull Long subjectId,
        @NotNull Long facultyId,
        @NotNull Long classroomId,
        @NotNull @Positive Long periodId,
        @NotNull TimetableSlotType slotType
) {
}
