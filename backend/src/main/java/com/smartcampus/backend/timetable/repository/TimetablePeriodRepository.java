package com.smartcampus.backend.timetable.repository;

import com.smartcampus.backend.timetable.entity.TimetablePeriod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TimetablePeriodRepository extends JpaRepository<TimetablePeriod, Long> {
    List<TimetablePeriod> findByTimetableIdOrderByDayOfWeekAscPeriodNumberAsc(Long timetableId);
    void deleteByTimetableId(Long timetableId);
}
