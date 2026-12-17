package com.smartcampus.backend.faculty.dto;

public record FacultySubjectResponse(Long id, Long facultyId, Long subjectId, String subjectCode,
                                     String subjectName, Long academicYearId, String academicYearCode,
                                     Long semesterId, Integer semesterNumber, boolean primary) {}
