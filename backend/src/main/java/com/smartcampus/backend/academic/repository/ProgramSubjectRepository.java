package com.smartcampus.backend.academic.repository;

import com.smartcampus.backend.academic.entity.ProgramSubject;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgramSubjectRepository extends JpaRepository<ProgramSubject, Long> {

    @EntityGraph(attributePaths = {"program", "program.department", "subject", "subject.department"})
    List<ProgramSubject> findByProgramIdOrderBySemesterNumberAscIdAsc(Long programId);

    @EntityGraph(attributePaths = {"program", "program.department", "subject", "subject.department"})
    List<ProgramSubject> findByProgramIdAndSemesterNumber(Long programId, Integer semesterNumber);

    @EntityGraph(attributePaths = {"program", "program.department", "subject", "subject.department"})
    Optional<ProgramSubject> findWithDetailsById(Long id);

    boolean existsByProgramIdAndSubjectIdAndSemesterNumber(
            Long programId, Long subjectId, Integer semesterNumber
    );

    boolean existsByProgramIdAndSubjectIdAndSemesterNumberAndIdNot(
            Long programId, Long subjectId, Integer semesterNumber, Long id
    );
}
