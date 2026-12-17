package com.smartcampus.backend.student.repository;

import com.smartcampus.backend.student.entity.StudentEnrollment;
import com.smartcampus.backend.student.entity.EnrollmentStatus;
import com.smartcampus.backend.student.dto.EnrollmentYearCount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StudentEnrollmentRepository extends JpaRepository<StudentEnrollment, Long> {
    List<StudentEnrollment> findByStudentIdOrderByEnrollmentDateDesc(Long studentId);
    List<StudentEnrollment> findBySemesterIdAndStatus(Long semesterId, EnrollmentStatus status);
    boolean existsByStudentIdAndSemesterIdAndStatus(Long studentId, Long semesterId, EnrollmentStatus status);
    long countBySemesterIdAndStatus(Long semesterId, EnrollmentStatus status);

    @Query("""
            select new com.smartcampus.backend.student.dto.EnrollmentYearCount(
                y.id, y.yearCode, count(e.id))
            from StudentEnrollment e
            join e.academicYear y
            group by y.id, y.yearCode
            order by y.yearCode
            """)
    List<EnrollmentYearCount> countEnrollmentsByAcademicYear();
}
