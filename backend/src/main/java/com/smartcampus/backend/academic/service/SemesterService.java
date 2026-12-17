package com.smartcampus.backend.academic.service;

import com.smartcampus.backend.academic.dto.SemesterRequest;
import com.smartcampus.backend.academic.dto.SemesterResponse;
import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.academic.entity.SemesterStatus;
import com.smartcampus.backend.academic.mapper.AcademicMapper;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.security.CurrentUserService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class SemesterService {

    private final SemesterRepository semesterRepository;
    private final AcademicProgramRepository programRepository;
    private final AcademicYearRepository academicYearRepository;
    private final AcademicMapper academicMapper;
    private final CurrentUserService currentUser;

    public SemesterService(
            SemesterRepository semesterRepository,
            AcademicProgramRepository programRepository,
            AcademicYearRepository academicYearRepository,
            AcademicMapper academicMapper,
            CurrentUserService currentUser
    ) {
        this.semesterRepository = semesterRepository;
        this.programRepository = programRepository;
        this.academicYearRepository = academicYearRepository;
        this.academicMapper = academicMapper;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public PagedResponse<SemesterResponse> listSemesters(
            Long programId,
            Long academicYearId,
            SemesterStatus status,
            Pageable pageable
    ) {
        Specification<Semester> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (programId != null) {
                predicates.add(cb.equal(root.get("program").get("id"), programId));
            }
            if (currentUser.isHod()) {
                Long departmentId = currentUser.requireHodDepartmentId();
                if (programId != null) {
                    programRepository.findWithDepartmentById(programId).ifPresentOrElse(
                            p -> currentUser.assertHodDepartmentAccess(p.getDepartment().getId()),
                            () -> { throw new ResourceNotFoundException("Academic program not found with id: " + programId); }
                    );
                }
                predicates.add(cb.equal(root.get("program").get("department").get("id"), departmentId));
            }
            if (academicYearId != null) {
                predicates.add(cb.equal(root.get("academicYear").get("id"), academicYearId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<SemesterResponse> page = semesterRepository.findAll(spec, pageable)
                .map(academicMapper::toSemesterResponse);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public SemesterResponse getSemester(Long id) {
        Semester semester = semesterRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with id: " + id));
        assertDepartmentAccess(semester.getProgram().getDepartment().getId());
        return academicMapper.toSemesterResponse(semester);
    }

    @Transactional
    public SemesterResponse createSemester(SemesterRequest request) {
        AcademicProgram program = programRepository.findWithDepartmentById(request.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found with id: " + request.programId()));
        assertDepartmentAccess(program.getDepartment().getId());
        AcademicYear year = academicYearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found with id: " + request.academicYearId()));

        validateSemester(request, program, year);

        if (semesterRepository.existsByProgramIdAndAcademicYearIdAndSemesterNumber(
                program.getId(), year.getId(), request.semesterNumber())) {
            throw new ConflictException("Semester " + request.semesterNumber()
                    + " already exists for this program and academic year.");
        }

        Semester semester = new Semester();
        semester.setProgram(program);
        semester.setAcademicYear(year);
        semester.setSemesterNumber(request.semesterNumber());
        semester.setName(request.name().trim());
        semester.setStartDate(request.startDate());
        semester.setEndDate(request.endDate());
        semester.setStatus(request.status());

        return academicMapper.toSemesterResponse(semesterRepository.save(semester));
    }

    @Transactional
    public SemesterResponse updateSemester(Long id, SemesterRequest request) {
        Semester semester = semesterRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with id: " + id));
        assertDepartmentAccess(semester.getProgram().getDepartment().getId());
        AcademicProgram program = programRepository.findWithDepartmentById(request.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found with id: " + request.programId()));
        assertDepartmentAccess(program.getDepartment().getId());
        AcademicYear year = academicYearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found with id: " + request.academicYearId()));

        validateSemester(request, program, year);

        if (semesterRepository.existsByProgramIdAndAcademicYearIdAndSemesterNumberAndIdNot(
                program.getId(), year.getId(), request.semesterNumber(), id)) {
            throw new ConflictException("Semester " + request.semesterNumber()
                    + " already exists for this program and academic year.");
        }

        semester.setProgram(program);
        semester.setAcademicYear(year);
        semester.setSemesterNumber(request.semesterNumber());
        semester.setName(request.name().trim());
        semester.setStartDate(request.startDate());
        semester.setEndDate(request.endDate());
        semester.setStatus(request.status());

        return academicMapper.toSemesterResponse(semesterRepository.save(semester));
    }

    private void validateSemester(SemesterRequest request, AcademicProgram program, AcademicYear year) {
        if (request.semesterNumber() > program.getTotalSemesters()) {
            throw new IllegalArgumentException(
                    "Semester number exceeds program total semesters (" + program.getTotalSemesters() + ")."
            );
        }
        if (!request.endDate().isAfter(request.startDate())) {
            throw new IllegalArgumentException("Semester end date must be after start date.");
        }
        if (request.startDate().isBefore(year.getStartDate()) || request.endDate().isAfter(year.getEndDate())) {
            throw new IllegalArgumentException(
                    "Semester dates must fall within the academic year range ("
                            + year.getStartDate() + " to " + year.getEndDate() + ")."
            );
        }
    }

    private void assertDepartmentAccess(Long departmentId) {
        if (currentUser.isHod()) currentUser.assertHodDepartmentAccess(departmentId);
    }
}
