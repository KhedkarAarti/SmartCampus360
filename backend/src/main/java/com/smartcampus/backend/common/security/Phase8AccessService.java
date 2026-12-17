package com.smartcampus.backend.common.security;

import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.security.CustomUserDetails;
import com.smartcampus.backend.user.entity.RoleName;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
public class Phase8AccessService {

    private final CurrentUserService currentUser;

    public Phase8AccessService(CurrentUserService currentUser) {
        this.currentUser = currentUser;
    }

    public CustomUserDetails principal() {
        return currentUser.getCurrentUser();
    }

    public RoleName role() {
        return principal().getRoleName();
    }

    public Long userId() {
        return principal().getId();
    }

    public void require(RoleName... allowedRoles) {
        RoleName role = role();
        if (Arrays.stream(allowedRoles).noneMatch(allowed -> allowed == role)) {
            throw new ForbiddenOperationException("You do not have permission for this operation.");
        }
    }

    public boolean isAdmin() {
        RoleName role = role();
        return role == RoleName.SUPER_ADMIN || role == RoleName.COLLEGE_ADMIN;
    }

    public boolean isHod() {
        return role() == RoleName.HOD;
    }

    public Long currentUserDepartmentId() {
        return currentUser.requireHodDepartmentId();
    }

    public void requireAcademicManager(Long departmentId) {
        require(RoleName.SUPER_ADMIN, RoleName.COLLEGE_ADMIN, RoleName.HOD);
        currentUser.assertHodDepartmentAccess(departmentId);
    }
}
