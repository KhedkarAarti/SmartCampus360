package com.smartcampus.backend.timetable.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record TimetableConflictRequest(
        @NotNull Long timetableId,
        @NotNull @Valid TimetableEntryRequest entry
) {
}
