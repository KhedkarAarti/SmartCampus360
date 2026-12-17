package com.smartcampus.backend.timetable.dto;

import java.util.List;

public record TimetableConflictResponse(boolean hasConflict, List<String> conflicts) {
}
