package com.smartcampus.backend.timetable.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Positive;

public record SubjectLectureRequirement(
        @NotNull Long subjectId,
        @NotNull Long facultyId,
        @NotNull @Positive Integer lecturesPerWeek,
        @Positive Long preferredClassroomId
) {
}
