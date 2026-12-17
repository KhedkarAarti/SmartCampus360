package com.smartcampus.backend.fees.repository;

import com.smartcampus.backend.fees.entity.FeeStructure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, Long>, JpaSpecificationExecutor<FeeStructure> {
    List<FeeStructure> findByProgramIdAndAcademicYearId(Long programId, Long academicYearId);
    List<FeeStructure> findByProgramIdAndAcademicYearIdAndActiveTrue(Long programId, Long academicYearId);
}
