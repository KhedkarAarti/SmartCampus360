package com.smartcampus.backend.academic.repository;

import com.smartcampus.backend.academic.entity.Department;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long>, JpaSpecificationExecutor<Department> {

    @Override
    @EntityGraph(attributePaths = {"headUser"})
    Page<Department> findAll(@Nullable Specification<Department> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"headUser"})
    Optional<Department> findWithHeadById(Long id);

    Optional<Department> findByCodeIgnoreCase(String code);
    Optional<Department> findByHeadUserId(Long headUserId);
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByNameIgnoreCase(String name);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
