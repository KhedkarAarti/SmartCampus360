package com.smartcampus.backend.academic.repository;

import com.smartcampus.backend.academic.entity.Subject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.lang.Nullable;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository
        extends JpaRepository<Subject, Long>, JpaSpecificationExecutor<Subject> {

    @Override
    @EntityGraph(attributePaths = {"department"})
    Page<Subject> findAll(@Nullable Specification<Subject> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"department"})
    Optional<Subject> findWithDepartmentById(Long id);

    Optional<Subject> findByCodeIgnoreCase(String code);
    List<Subject> findByDepartmentId(Long departmentId);
    long countByDepartmentId(Long departmentId);
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
