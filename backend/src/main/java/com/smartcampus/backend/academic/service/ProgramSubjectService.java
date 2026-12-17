package com.smartcampus.backend.academic.service;

import com.smartcampus.backend.academic.dto.ProgramSubjectRequest;
import com.smartcampus.backend.academic.dto.ProgramSubjectResponse;
import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.ProgramSubject;
import com.smartcampus.backend.academic.entity.Subject;
import com.smartcampus.backend.academic.mapper.AcademicMapper;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.ProgramSubjectRepository;
import com.smartcampus.backend.academic.repository.SubjectRepository;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProgramSubjectService {

    private final ProgramSubjectRepository programSubjectRepository;
    private final AcademicProgramRepository programRepository;
    private final SubjectRepository subjectRepository;
    private final AcademicMapper academicMapper;
    private final CurrentUserService currentUser;

    public ProgramSubjectService(
            ProgramSubjectRepository programSubjectRepository,
            AcademicProgramRepository programRepository,
            SubjectRepository subjectRepository,
            AcademicMapper academicMapper,
            CurrentUserService currentUser
    ) {
        this.programSubjectRepository = programSubjectRepository;
        this.programRepository = programRepository;
        this.subjectRepository = subjectRepository;
        this.academicMapper = academicMapper;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<ProgramSubjectResponse> listByProgram(Long programId, Integer semesterNumber) {
        AcademicProgram program = programRepository.findWithDepartmentById(programId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found with id: " + programId));
        if (currentUser.isHod()) currentUser.assertHodDepartmentAccess(program.getDepartment().getId());
        List<ProgramSubject> items = semesterNumber != null
                ? programSubjectRepository.findByProgramIdAndSemesterNumber(programId, semesterNumber)
                : programSubjectRepository.findByProgramIdOrderBySemesterNumberAscIdAsc(programId);

        return items.stream().map(academicMapper::toProgramSubjectResponse).toList();
    }

    @Transactional
    public ProgramSubjectResponse assignSubject(ProgramSubjectRequest request) {
        AcademicProgram program = programRepository.findWithDepartmentById(request.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found with id: " + request.programId()));
        Subject subject = subjectRepository.findWithDepartmentById(request.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + request.subjectId()));
        if (currentUser.isHod()) currentUser.assertHodDepartmentAccess(program.getDepartment().getId());
        if (!program.getDepartment().getId().equals(subject.getDepartment().getId())) {
            throw new IllegalArgumentException("The selected subject must belong to the program department.");
        }

        if (!program.isActive()) {
            throw new IllegalArgumentException("Cannot assign subjects to an inactive academic program.");
        }
        if (!subject.isActive()) {
            throw new IllegalArgumentException("Cannot assign an inactive subject to a program.");
        }
        if (request.semesterNumber() > program.getTotalSemesters()) {
            throw new IllegalArgumentException(
                    "Semester number exceeds program total semesters (" + program.getTotalSemesters() + ")."
            );
        }
        if (programSubjectRepository.existsByProgramIdAndSubjectIdAndSemesterNumber(
                program.getId(), subject.getId(), request.semesterNumber())) {
            throw new ConflictException("This subject is already mapped to the selected program and semester.");
        }

        ProgramSubject mapping = new ProgramSubject();
        mapping.setProgram(program);
        mapping.setSubject(subject);
        mapping.setSemesterNumber(request.semesterNumber());
        mapping.setMandatory(request.mandatory() == null || request.mandatory());

        return academicMapper.toProgramSubjectResponse(programSubjectRepository.save(mapping));
    }

    @Transactional
    public ProgramSubjectResponse updateMapping(Long id, ProgramSubjectRequest request) {
        ProgramSubject mapping = programSubjectRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Program-subject mapping not found with id: " + id));
        if (currentUser.isHod())
            currentUser.assertHodDepartmentAccess(mapping.getProgram().getDepartment().getId());
        AcademicProgram program = programRepository.findWithDepartmentById(request.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found with id: " + request.programId()));
        Subject subject = subjectRepository.findWithDepartmentById(request.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + request.subjectId()));
        if (currentUser.isHod()) currentUser.assertHodDepartmentAccess(program.getDepartment().getId());
        if (!program.getDepartment().getId().equals(subject.getDepartment().getId()))
            throw new IllegalArgumentException("The selected subject must belong to the program department.");
        if (!program.isActive() || !subject.isActive())
            throw new IllegalArgumentException("Only active programs and subjects may be mapped.");
        if (request.semesterNumber() > program.getTotalSemesters())
            throw new IllegalArgumentException("Semester number exceeds program total semesters.");
        if (programSubjectRepository.existsByProgramIdAndSubjectIdAndSemesterNumberAndIdNot(
                program.getId(), subject.getId(), request.semesterNumber(), id))
            throw new ConflictException("This subject is already mapped to the selected program and semester.");
        mapping.setProgram(program);
        mapping.setSubject(subject);
        mapping.setSemesterNumber(request.semesterNumber());
        mapping.setMandatory(request.mandatory() == null || request.mandatory());
        return academicMapper.toProgramSubjectResponse(programSubjectRepository.save(mapping));
    }

    @Transactional
    public void removeMapping(Long id) {
        ProgramSubject mapping = programSubjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Program-subject mapping not found with id: " + id));
        if (currentUser.isHod()) currentUser.assertHodDepartmentAccess(mapping.getProgram().getDepartment().getId());
        programSubjectRepository.delete(mapping);
    }
}
