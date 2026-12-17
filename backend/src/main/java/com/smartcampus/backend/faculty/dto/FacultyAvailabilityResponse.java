package com.smartcampus.backend.faculty.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record FacultyAvailabilityResponse(Long id, Long facultyId, Long academicYearId,
                                          String academicYearCode, DayOfWeek dayOfWeek,
                                          LocalTime startTime, LocalTime endTime,
                                          boolean available, String remarks) {}
