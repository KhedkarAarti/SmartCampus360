package com.smartcampus.backend.faculty.repository;

import com.smartcampus.backend.faculty.entity.FacultyAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FacultyAvailabilityRepository extends JpaRepository<FacultyAvailability, Long> {
    List<FacultyAvailability> findByFacultyIdAndAcademicYearId(Long facultyId, Long academicYearId);
    List<FacultyAvailability> findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(Long facultyId);
    long countByAcademicYearId(Long academicYearId);
    long countByAcademicYearIdAndAvailableTrue(Long academicYearId);

    @Query("""
            select count(distinct availability.faculty.id)
            from FacultyAvailability availability
            where availability.academicYear.id = :academicYearId
              and availability.available = true
            """)
    long countDistinctFacultyWithAvailability(@Param("academicYearId") Long academicYearId);
}
