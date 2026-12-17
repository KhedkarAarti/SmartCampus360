package com.smartcampus.backend.academic.service;

import com.smartcampus.backend.academic.dto.AcademicProgramRequest;
import com.smartcampus.backend.academic.dto.AcademicProgramResponse;
import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.DegreeLevel;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.mapper.AcademicMapper;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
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
public class AcademicProgramService {

    private final AcademicProgramRepository programRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicMapper academicMapper;
    private final CurrentUserService currentUser;

    public AcademicProgramService(
            AcademicProgramRepository programRepository,
            DepartmentRepository departmentRepository,
            AcademicMapper academicMapper,
            CurrentUserService currentUser
    ) {
        this.programRepository = programRepository;
        this.departmentRepository = departmentRepository;
        this.academicMapper = academicMapper;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public PagedResponse<AcademicProgramResponse> listPrograms(
            String search,
            Long departmentId,
            DegreeLevel degreeLevel,
            Boolean active,
            Pageable pageable
    ) {
        Specification<AcademicProgram> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("code")), pattern),
                        cb.like(cb.lower(root.get("name")), pattern)
                ));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (currentUser.isHod()) {
                Long hodDepartmentId = currentUser.requireHodDepartmentId();
                if (departmentId != null) currentUser.assertHodDepartmentAccess(departmentId);
                predicates.add(cb.equal(root.get("department").get("id"), hodDepartmentId));
            }
            if (degreeLevel != null) {
                predicates.add(cb.equal(root.get("degreeLevel"), degreeLevel));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<AcademicProgramResponse> page = programRepository.findAll(spec, pageable)
                .map(academicMapper::toProgramResponse);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public AcademicProgramResponse getProgram(Long id) {
        AcademicProgram program = programRepository.findWithDepartmentById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found with id: " + id));
        assertDepartmentAccess(program.getDepartment().getId());
        return academicMapper.toProgramResponse(program);
    }

    @Transactional
    public AcademicProgramResponse createProgram(AcademicProgramRequest request) {
        String code = request.code().trim().toUpperCase();
        if (programRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Academic program code already exists: " + code);
        }

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + request.departmentId()));
        assertDepartmentAccess(department.getId());

        AcademicProgram program = new AcademicProgram();
        program.setDepartment(department);
        program.setCode(code);
        program.setName(request.name().trim());
        program.setDegreeLevel(request.degreeLevel());
        program.setDurationYears(request.durationYears());
        program.setTotalSemesters(request.totalSemesters());
        program.setActive(request.active() == null || request.active());

        return academicMapper.toProgramResponse(programRepository.save(program));
    }

    @Transactional
    public AcademicProgramResponse updateProgram(Long id, AcademicProgramRequest request) {
        AcademicProgram program = programRepository.findWithDepartmentById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found with id: " + id));
        assertDepartmentAccess(program.getDepartment().getId());

        String code = request.code().trim().toUpperCase();
        if (programRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ConflictException("Academic program code already exists: " + code);
        }

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + request.departmentId()));
        assertDepartmentAccess(department.getId());

        program.setDepartment(department);
        program.setCode(code);
        program.setName(request.name().trim());
        program.setDegreeLevel(request.degreeLevel());
        program.setDurationYears(request.durationYears());
        program.setTotalSemesters(request.totalSemesters());
        if (request.active() != null) {
            program.setActive(request.active());
        }

        return academicMapper.toProgramResponse(programRepository.save(program));
    }

    @Transactional
    public AcademicProgramResponse updateProgramStatus(Long id, boolean active) {
        AcademicProgram program = programRepository.findWithDepartmentById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found with id: " + id));
        assertDepartmentAccess(program.getDepartment().getId());
        program.setActive(active);
        return academicMapper.toProgramResponse(programRepository.save(program));
    }

    private void assertDepartmentAccess(Long departmentId) {
        if (currentUser.isHod()) currentUser.assertHodDepartmentAccess(departmentId);
    }
}
