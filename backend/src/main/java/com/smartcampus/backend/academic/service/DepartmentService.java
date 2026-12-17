package com.smartcampus.backend.academic.service;

import com.smartcampus.backend.academic.dto.DepartmentRequest;
import com.smartcampus.backend.academic.dto.DepartmentResponse;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.mapper.AcademicMapper;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final AcademicMapper academicMapper;
    private final CurrentUserService currentUser;

    public DepartmentService(
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            AcademicMapper academicMapper,
            CurrentUserService currentUser
    ) {
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.academicMapper = academicMapper;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public PagedResponse<DepartmentResponse> listDepartments(
            String search,
            Boolean active,
            Pageable pageable
    ) {
        Specification<Department> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("code")), pattern),
                        cb.like(cb.lower(root.get("name")), pattern)
                ));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            if (currentUser.isHod()) {
                predicates.add(cb.equal(root.get("id"), currentUser.requireHodDepartmentId()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<DepartmentResponse> page = departmentRepository.findAll(spec, pageable)
                .map(academicMapper::toDepartmentResponse);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getDepartment(Long id) {
        Department dept = departmentRepository.findWithHeadById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
        if (currentUser.isHod()) {
            currentUser.assertHodDepartmentAccess(dept.getId());
        } else if (!currentUser.isAdmin()
                && currentUser.getCurrentUser().getRoleName() != com.smartcampus.backend.user.entity.RoleName.FACULTY
                && currentUser.getCurrentUser().getRoleName() != com.smartcampus.backend.user.entity.RoleName.STUDENT) {
            throw new ForbiddenOperationException("You do not have permission to access departments.");
        }
        return academicMapper.toDepartmentResponse(dept);
    }

    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest request) {
        String code = request.code().trim().toUpperCase();
        String name = request.name().trim();

        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Department code already exists: " + code);
        }
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Department name already exists: " + name);
        }

        Department dept = new Department();
        dept.setCode(code);
        dept.setName(name);
        dept.setDescription(trimToNull(request.description()));
        dept.setHeadUser(resolveHodUser(request.headUserId()));
        dept.setActive(request.active() == null || request.active());

        Department saved = departmentRepository.save(dept);
        return academicMapper.toDepartmentResponse(saved);
    }

    @Transactional
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest request) {
        Department dept = departmentRepository.findWithHeadById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));

        String code = request.code().trim().toUpperCase();
        String name = request.name().trim();

        if (departmentRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ConflictException("Department code already exists: " + code);
        }
        if (departmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Department name already exists: " + name);
        }

        dept.setCode(code);
        dept.setName(name);
        dept.setDescription(trimToNull(request.description()));
        dept.setHeadUser(resolveHodUser(request.headUserId()));
        if (request.active() != null) {
            dept.setActive(request.active());
        }

        return academicMapper.toDepartmentResponse(departmentRepository.save(dept));
    }

    @Transactional
    public DepartmentResponse updateDepartmentStatus(Long id, boolean active) {
        Department dept = departmentRepository.findWithHeadById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
        dept.setActive(active);
        return academicMapper.toDepartmentResponse(departmentRepository.save(dept));
    }

    private User resolveHodUser(Long headUserId) {
        if (headUserId == null) {
            return null;
        }
        User user = userRepository.findById(headUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Head user not found with id: " + headUserId));
        if (user.getRole().getName() != RoleName.HOD) {
            throw new IllegalArgumentException("Assigned department head user must have the HOD role.");
        }
        return user;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
