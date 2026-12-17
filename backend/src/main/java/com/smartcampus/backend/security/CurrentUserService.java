package com.smartcampus.backend.security;

import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.faculty.entity.Faculty;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.user.entity.RoleName;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Resolves the authenticated principal and enforces department-level scoping for HODs.
 */
@Service
public class CurrentUserService {

    private final DepartmentRepository departmentRepository;
    private final FacultyRepository facultyRepository;

    public CurrentUserService(
            DepartmentRepository departmentRepository,
            FacultyRepository facultyRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.facultyRepository = facultyRepository;
    }

    public CustomUserDetails getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails details)) {
            throw new ForbiddenOperationException("Authenticated user context is not available.");
        }
        return details;
    }

    public boolean isAdmin() {
        RoleName role = getCurrentUser().getRoleName();
        return role == RoleName.SUPER_ADMIN || role == RoleName.COLLEGE_ADMIN;
    }

    public boolean isHod() {
        return getCurrentUser().getRoleName() == RoleName.HOD;
    }

    /**
     * Resolves the department governed by the current HOD user.
     */
    public Long requireHodDepartmentId() {
        Long userId = getCurrentUser().getId();
        return departmentRepository.findByHeadUserId(userId)
                .map(Department::getId)
                .or(() -> facultyRepository.findByUserId(userId).map(f -> f.getDepartment().getId()))
                .orElseThrow(() -> new ForbiddenOperationException(
                        "Your HOD account is not assigned to any department."
                ));
    }

    public void assertHodDepartmentAccess(Long targetDepartmentId) {
        if (isAdmin()) {
            return;
        }
        if (isHod()) {
            Long hodDeptId = requireHodDepartmentId();
            if (!hodDeptId.equals(targetDepartmentId)) {
                throw new ForbiddenOperationException(
                        "HOD access is restricted to your assigned department."
                );
            }
            return;
        }
        throw new ForbiddenOperationException("You do not have permission for this department operation.");
    }
}
