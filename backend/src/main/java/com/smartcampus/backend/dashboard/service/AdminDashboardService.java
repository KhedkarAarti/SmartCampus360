package com.smartcampus.backend.dashboard.service;

import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.dashboard.dto.AdminDashboardResponse;
import com.smartcampus.backend.dashboard.dto.RecentAcademicActivity;
import com.smartcampus.backend.faculty.entity.EmploymentStatus;
import com.smartcampus.backend.faculty.entity.Faculty;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.repository.StudentEnrollmentRepository;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AdminDashboardService {
    private final StudentRepository students;
    private final FacultyRepository faculty;
    private final DepartmentRepository departments;
    private final AcademicProgramRepository programs;
    private final StudentEnrollmentRepository enrollments;
    private final UserRepository users;

    public AdminDashboardService(StudentRepository students, FacultyRepository faculty,
                                 DepartmentRepository departments, AcademicProgramRepository programs,
                                 StudentEnrollmentRepository enrollments, UserRepository users) {
        this.students = students;
        this.faculty = faculty;
        this.departments = departments;
        this.programs = programs;
        this.enrollments = enrollments;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getSummary() {
        List<RecentAcademicActivity> activities = new ArrayList<>();
        PageRequest recent = PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"));

        students.findAll(recent).forEach(student -> activities.add(
                new RecentAcademicActivity("STUDENT", student.getId(),
                        "Student profile created: " + student.getUser().getFullName(), student.getCreatedAt())));
        faculty.findAll(recent).forEach(member -> activities.add(
                new RecentAcademicActivity("FACULTY", member.getId(),
                        "Faculty profile created: " + member.getUser().getFullName(), member.getCreatedAt())));
        departments.findAll(recent).forEach(department -> activities.add(
                new RecentAcademicActivity("DEPARTMENT", department.getId(),
                        "Department created: " + department.getName(), department.getCreatedAt())));
        programs.findAll(recent).forEach(program -> activities.add(
                new RecentAcademicActivity("PROGRAM", program.getId(),
                        "Academic program created: " + program.getName(), program.getCreatedAt())));

        List<RecentAcademicActivity> latestActivities = activities.stream()
                .sorted(Comparator.comparing(RecentAcademicActivity::createdAt).reversed())
                .limit(8)
                .toList();

        return new AdminDashboardResponse(
                students.count(),
                students.countByAcademicStatus(StudentStatus.ACTIVE),
                faculty.count(),
                faculty.countByEmploymentStatus(EmploymentStatus.ACTIVE),
                departments.count(),
                programs.count(),
                users.count(),
                users.countByEnabledTrueAndAccountNonLockedTrue(),
                students.countStudentsByDepartment(),
                enrollments.countEnrollmentsByAcademicYear(),
                latestActivities
        );
    }
}
