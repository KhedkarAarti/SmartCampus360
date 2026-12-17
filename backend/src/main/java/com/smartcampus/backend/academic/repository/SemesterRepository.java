package com.smartcampus.backend.academic.repository;

import com.smartcampus.backend.academic.entity.Semester;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;

public interface SemesterRepository
        extends JpaRepository<Semester, Long>, JpaSpecificationExecutor<Semester> {

    @Override
    @EntityGraph(attributePaths = {"program", "program.department", "academicYear"})
    Page<Semester> findAll(@Nullable Specification<Semester> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"program", "program.department", "academicYear"})
    Optional<Semester> findWithDetailsById(Long id);

    List<Semester> findByProgramIdAndAcademicYearId(Long programId, Long academicYearId);
    @EntityGraph(attributePaths = {"program", "program.department", "academicYear"})
    List<Semester> findByAcademicYearIdAndProgramDepartmentId(Long academicYearId, Long departmentId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Semester s where s.id = :id")
    Optional<Semester> findByIdForUpdate(@Param("id") Long id);
    boolean existsByProgramIdAndAcademicYearIdAndSemesterNumber(
            Long programId, Long academicYearId, Integer semesterNumber
    );
    boolean existsByProgramIdAndAcademicYearIdAndSemesterNumberAndIdNot(
            Long programId, Long academicYearId, Integer semesterNumber, Long id
    );
}
