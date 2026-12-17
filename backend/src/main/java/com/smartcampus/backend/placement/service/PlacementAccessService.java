package com.smartcampus.backend.placement.service;

import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.security.CustomUserDetails;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.entity.RoleName;
import org.springframework.stereotype.Service;

@Service
public class PlacementAccessService {

    private final CurrentUserService currentUser;
    private final DepartmentRepository departments;
    private final FacultyRepository faculty;
    private final StudentRepository students;

    public PlacementAccessService(
            CurrentUserService currentUser,
            DepartmentRepository departments,
            FacultyRepository faculty,
            StudentRepository students
    ) {
        this.currentUser = currentUser;
        this.departments = departments;
        this.faculty = faculty;
        this.students = students;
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

    public boolean isManager() {
        RoleName role = role();
        return role == RoleName.SUPER_ADMIN || role == RoleName.COLLEGE_ADMIN
                || role == RoleName.PLACEMENT_OFFICER;
    }

    public Long studentId() {
        return students.findByUserId(userId())
                .map(student -> student.getId())
                .orElseThrow(() -> new ForbiddenOperationException(
                        "Your account is not linked to a student profile."));
    }

    public Long scopedDepartmentId() {
        RoleName role = role();
        if (role != RoleName.HOD && role != RoleName.FACULTY) {
            return null;
        }
        Long id = userId();
        return departments.findByHeadUserId(id)
                .map(department -> department.getId())
                .or(() -> faculty.findByUserId(id).map(item -> item.getDepartment().getId()))
                .orElseThrow(() -> new ForbiddenOperationException(
                        "Your account is not assigned to a department."));
    }

    public void requireManager() {
        if (!isManager()) {
            throw new ForbiddenOperationException("Placement management access is required.");
        }
    }

    public void requirePlacementReader() {
        RoleName role = role();
        if (!isManager() && role != RoleName.HOD && role != RoleName.FACULTY) {
            throw new ForbiddenOperationException("You do not have permission to view placement activities.");
        }
    }

    public void requireDepartmentAccess(Long departmentId) {
        Long scopedDepartment = scopedDepartmentId();
        if (scopedDepartment != null && !scopedDepartment.equals(departmentId)) {
            throw new ForbiddenOperationException(
                    "Placement information is restricted to your assigned department.");
        }
    }
}
