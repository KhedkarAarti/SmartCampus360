package com.smartcampus.backend.academic.repository;

import com.smartcampus.backend.academic.entity.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AcademicYearRepository
        extends JpaRepository<AcademicYear, Long>, JpaSpecificationExecutor<AcademicYear> {

    Optional<AcademicYear> findByYearCode(String yearCode);
    Optional<AcademicYear> findByCurrentTrue();
    boolean existsByYearCodeIgnoreCase(String yearCode);
    boolean existsByYearCodeIgnoreCaseAndIdNot(String yearCode, Long id);

    @Modifying
    @Query("UPDATE AcademicYear ay SET ay.current = false WHERE ay.current = true AND (:excludeId IS NULL OR ay.id <> :excludeId)")
    void clearOtherCurrentFlags(@Param("excludeId") Long excludeId);
}
