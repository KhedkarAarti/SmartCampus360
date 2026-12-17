package com.smartcampus.backend.academic.repository;

import com.smartcampus.backend.academic.entity.AcademicProgram;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.lang.Nullable;

import java.util.List;
import java.util.Optional;

public interface AcademicProgramRepository
        extends JpaRepository<AcademicProgram, Long>, JpaSpecificationExecutor<AcademicProgram> {

    @Override
    @EntityGraph(attributePaths = {"department"})
    Page<AcademicProgram> findAll(@Nullable Specification<AcademicProgram> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"department"})
    Optional<AcademicProgram> findWithDepartmentById(Long id);

    Optional<AcademicProgram> findByCodeIgnoreCase(String code);
    List<AcademicProgram> findByDepartmentId(Long departmentId);
    long countByDepartmentId(Long departmentId);
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
