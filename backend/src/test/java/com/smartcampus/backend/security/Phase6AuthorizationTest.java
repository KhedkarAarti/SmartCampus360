package com.smartcampus.backend.security;

import com.smartcampus.backend.academic.repository.*;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.faculty.entity.*;
import com.smartcampus.backend.faculty.repository.*;
import com.smartcampus.backend.faculty.service.FacultyService;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.repository.*;
import com.smartcampus.backend.student.service.StudentService;
import com.smartcampus.backend.user.entity.*;
import com.smartcampus.backend.user.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Phase6AuthorizationTest {

    @Mock private StudentRepository students;
    @Mock private StudentGuardianRepository guardians;
    @Mock private StudentEnrollmentRepository enrollments;
    @Mock private AcademicProgramRepository programs;
    @Mock private AcademicYearRepository years;
    @Mock private SemesterRepository semesters;
    @Mock private UserRepository users;
    @Mock private RoleRepository roles;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private FacultyRepository facultyRepository;
    @Mock private FacultySubjectRepository subjectAssignments;
    @Mock private FacultyAvailabilityRepository availabilityRepository;
    @Mock private DepartmentRepository departments;
    @Mock private SubjectRepository subjects;

    private CurrentUserService currentUser;
    private StudentService studentService;
    private FacultyService facultyService;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUserService(departments, facultyRepository);
        studentService = new StudentService(students, guardians, enrollments, programs, years, semesters,
                users, roles, passwordEncoder, currentUser);
        facultyService = new FacultyService(facultyRepository, subjectAssignments, availabilityRepository,
                departments, subjects, years, semesters, users, roles, passwordEncoder, currentUser);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void studentCannotReadAnotherStudentsProfile() {
        authenticateAs(10L, RoleName.STUDENT);
        User anotherStudentUser = user(20L, RoleName.STUDENT);
        Student anotherStudent = mock(Student.class);
        when(anotherStudent.getUser()).thenReturn(anotherStudentUser);
        when(students.findById(7L)).thenReturn(Optional.of(anotherStudent));

        assertThrows(ForbiddenOperationException.class, () -> studentService.get(7L));
    }

    @Test
    void studentCannotModifyStudentProfile() {
        authenticateAs(10L, RoleName.STUDENT);
        Student student = mock(Student.class);
        when(students.findById(7L)).thenReturn(Optional.of(student));

        assertThrows(ForbiddenOperationException.class, () -> studentService.update(7L, null));
    }

    @Test
    void facultyCannotReadAnotherFacultysProfile() {
        authenticateAs(10L, RoleName.FACULTY);
        User anotherFacultyUser = user(20L, RoleName.FACULTY);
        Faculty anotherFaculty = mock(Faculty.class);
        when(anotherFaculty.getUser()).thenReturn(anotherFacultyUser);
        when(facultyRepository.findById(7L)).thenReturn(Optional.of(anotherFaculty));

        assertThrows(ForbiddenOperationException.class, () -> facultyService.get(7L));
    }

    @Test
    void facultyCannotChangeOwnStatus() {
        authenticateAs(10L, RoleName.FACULTY);
        Faculty faculty = mock(Faculty.class);
        when(facultyRepository.findById(7L)).thenReturn(Optional.of(faculty));

        assertThrows(ForbiddenOperationException.class,
                () -> facultyService.setStatus(7L, EmploymentStatus.RESIGNED));
    }

    private void authenticateAs(Long userId, RoleName roleName) {
        User user = user(userId, roleName);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CustomUserDetails(user), null));
    }

    private User user(Long userId, RoleName roleName) {
        return User.builder()
                .id(userId)
                .fullName("Test User")
                .email("test-" + userId + "@example.test")
                .passwordHash("not-used")
                .role(Role.builder().name(roleName).build())
                .enabled(true)
                .accountNonLocked(true)
                .build();
    }
}
