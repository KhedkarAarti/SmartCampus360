package com.smartcampus.backend.academic.service;

import com.smartcampus.backend.academic.dto.SubjectRequest;
import com.smartcampus.backend.academic.dto.SubjectResponse;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.entity.Subject;
import com.smartcampus.backend.academic.entity.SubjectType;
import com.smartcampus.backend.academic.mapper.AcademicMapper;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.academic.repository.SubjectRepository;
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
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final DepartmentRepository departmentRepository;
    private final AcademicMapper academicMapper;
    private final CurrentUserService currentUser;

    public SubjectService(
            SubjectRepository subjectRepository,
            DepartmentRepository departmentRepository,
            AcademicMapper academicMapper,
            CurrentUserService currentUser
    ) {
        this.subjectRepository = subjectRepository;
        this.departmentRepository = departmentRepository;
        this.academicMapper = academicMapper;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public PagedResponse<SubjectResponse> listSubjects(
            String search,
            Long departmentId,
            SubjectType subjectType,
            Boolean active,
            Pageable pageable
    ) {
        Specification<Subject> spec = (root, query, cb) -> {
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
            if (subjectType != null) {
                predicates.add(cb.equal(root.get("subjectType"), subjectType));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<SubjectResponse> page = subjectRepository.findAll(spec, pageable)
                .map(academicMapper::toSubjectResponse);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public SubjectResponse getSubject(Long id) {
        Subject subject = subjectRepository.findWithDepartmentById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + id));
        assertDepartmentAccess(subject.getDepartment().getId());
        return academicMapper.toSubjectResponse(subject);
    }

    @Transactional
    public SubjectResponse createSubject(SubjectRequest request) {
        String code = request.code().trim().toUpperCase();
        if (subjectRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Subject code already exists: " + code);
        }

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + request.departmentId()));
        assertDepartmentAccess(department.getId());

        Subject subject = new Subject();
        subject.setDepartment(department);
        subject.setCode(code);
        subject.setName(request.name().trim());
        subject.setCredits(request.credits());
        subject.setSubjectType(request.subjectType());
        subject.setActive(request.active() == null || request.active());

        return academicMapper.toSubjectResponse(subjectRepository.save(subject));
    }

    @Transactional
    public SubjectResponse updateSubject(Long id, SubjectRequest request) {
        Subject subject = subjectRepository.findWithDepartmentById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + id));
        assertDepartmentAccess(subject.getDepartment().getId());

        String code = request.code().trim().toUpperCase();
        if (subjectRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ConflictException("Subject code already exists: " + code);
        }

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + request.departmentId()));
        assertDepartmentAccess(department.getId());

        subject.setDepartment(department);
        subject.setCode(code);
        subject.setName(request.name().trim());
        subject.setCredits(request.credits());
        subject.setSubjectType(request.subjectType());
        if (request.active() != null) {
            subject.setActive(request.active());
        }

        return academicMapper.toSubjectResponse(subjectRepository.save(subject));
    }

    @Transactional
    public SubjectResponse updateSubjectStatus(Long id, boolean active) {
        Subject subject = subjectRepository.findWithDepartmentById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + id));
        assertDepartmentAccess(subject.getDepartment().getId());
        subject.setActive(active);
        return academicMapper.toSubjectResponse(subjectRepository.save(subject));
    }

    private void assertDepartmentAccess(Long departmentId) {
        if (currentUser.isHod()) currentUser.assertHodDepartmentAccess(departmentId);
    }
}
