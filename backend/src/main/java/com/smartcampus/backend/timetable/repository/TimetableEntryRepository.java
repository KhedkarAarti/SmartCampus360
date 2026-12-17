package com.smartcampus.backend.timetable.repository;

import com.smartcampus.backend.timetable.entity.TimetableEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, Long> {
    List<TimetableEntry> findByTimetableIdOrderByDayOfWeekAscStartTimeAsc(Long timetableId);
    List<TimetableEntry> findByFacultyIdAndDayOfWeek(Long facultyId, DayOfWeek dayOfWeek);
    List<TimetableEntry> findByClassroomIdAndDayOfWeek(Long classroomId, DayOfWeek dayOfWeek);
    List<TimetableEntry> findByFacultyId(Long facultyId);
    List<TimetableEntry> findByClassroomId(Long classroomId);
}
