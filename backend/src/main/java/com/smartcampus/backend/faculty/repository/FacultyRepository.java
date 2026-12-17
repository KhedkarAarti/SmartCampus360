package com.smartcampus.backend.faculty.repository;

import com.smartcampus.backend.faculty.entity.Faculty;
import com.smartcampus.backend.faculty.entity.EmploymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface FacultyRepository extends JpaRepository<Faculty, Long>, JpaSpecificationExecutor<Faculty> {
    Optional<Faculty> findByEmployeeCodeIgnoreCase(String employeeCode);
    Optional<Faculty> findByUserId(Long userId);
    List<Faculty> findByDepartmentId(Long departmentId);
    long countByEmploymentStatus(EmploymentStatus employmentStatus);
    long countByDepartmentId(Long departmentId);
    long countByDepartmentIdAndEmploymentStatus(Long departmentId, EmploymentStatus employmentStatus);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from Faculty f where f.id = :id")
    Optional<Faculty> findByIdForUpdate(@Param("id") Long id);
}
