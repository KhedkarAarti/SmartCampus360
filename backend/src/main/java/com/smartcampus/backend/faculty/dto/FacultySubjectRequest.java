package com.smartcampus.backend.faculty.dto;

import jakarta.validation.constraints.NotNull;

public record FacultySubjectRequest(@NotNull Long subjectId, @NotNull Long academicYearId,
                                    Long semesterId, boolean primary) {}
