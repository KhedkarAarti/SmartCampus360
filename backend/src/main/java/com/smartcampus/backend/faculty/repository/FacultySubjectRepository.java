package com.smartcampus.backend.faculty.repository;

import com.smartcampus.backend.faculty.entity.FacultySubject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FacultySubjectRepository extends JpaRepository<FacultySubject, Long> {
    List<FacultySubject> findByFacultyIdAndAcademicYearId(Long facultyId, Long academicYearId);
    List<FacultySubject> findByFacultyIdOrderByIdAsc(Long facultyId);
}
