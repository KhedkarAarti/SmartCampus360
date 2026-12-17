package com.smartcampus.backend.examination.repository;

import com.smartcampus.backend.examination.entity.Examination;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface ExaminationRepository extends JpaRepository<Examination, Long>, JpaSpecificationExecutor<Examination> {
    Optional<Examination> findByExamCode(String examCode);
    List<Examination> findBySemesterId(Long semesterId);
}
