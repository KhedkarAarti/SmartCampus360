package com.smartcampus.backend.student;

import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.security.CustomUserDetails;
import com.smartcampus.backend.student.dto.StudentRequest;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.repository.StudentEnrollmentRepository;
import com.smartcampus.backend.student.repository.StudentGuardianRepository;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.student.service.StudentService;
import com.smartcampus.backend.user.entity.Role;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.RoleRepository;
import com.smartcampus.backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceLoginAccountTest {

    @Mock private StudentRepository students;
    @Mock private StudentGuardianRepository guardians;
    @Mock private StudentEnrollmentRepository enrollments;
    @Mock private AcademicProgramRepository programs;
    @Mock private AcademicYearRepository years;
    @Mock private SemesterRepository semesters;
    @Mock private UserRepository users;
    @Mock private RoleRepository roles;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private CurrentUserService currentUser;

    private StudentService service;
    private Student student;
    private User linkedUser;
    private AcademicProgram program;

    @BeforeEach
    void setUp() {
        service = new StudentService(students, guardians, enrollments, programs, years, semesters,
                users, roles, passwordEncoder, currentUser);

        Department department = new Department();
        department.setId(4L);
        department.setName("Computer Engineering");
        program = new AcademicProgram();
        program.setId(3L);
        program.setName("BE Computer Engineering");
        program.setDepartment(department);

        linkedUser = User.builder()
                .id(226L)
                .fullName("Abhishek Khedkar")
                .email("abhishek@example.test")
                .passwordHash("old-hash")
                .role(Role.builder().name(RoleName.STUDENT).build())
                .enabled(true)
                .accountNonLocked(true)
                .build();

        student = new Student();
        student.setId(17L);
        student.setUser(linkedUser);
        student.setEnrollmentNumber("COMP2026001");
        student.setAdmissionDate(LocalDate.of(2026, 6, 1));
        student.setAdmissionYear(2026);
        student.setCurrentProgram(program);
        student.setAcademicStatus(StudentStatus.ACTIVE);
    }

    @Test
    void administratorCanSetPasswordOnExistingLinkedStudentWithoutReturningIt() {
        authenticateAs(RoleName.SUPER_ADMIN);
        when(currentUser.isAdmin()).thenReturn(true);
        when(students.findById(17L)).thenReturn(Optional.of(student));
        when(students.findByEnrollmentNumberIgnoreCase("COMP2026001")).thenReturn(Optional.of(student));
        when(programs.findById(3L)).thenReturn(Optional.of(program));
        when(users.findByEmailIgnoreCase("abhishek@example.test")).thenReturn(Optional.of(linkedUser));
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();
        when(passwordEncoder.encode("CampusTest#2026")).thenReturn(bcrypt.encode("CampusTest#2026"));
        when(users.save(linkedUser)).thenReturn(linkedUser);
        when(students.save(student)).thenReturn(student);

        var response = service.update(17L, request("CampusTest#2026"));

        assertThat(linkedUser.getPasswordHash()).isNotEqualTo("CampusTest#2026");
        assertThat(bcrypt.matches("CampusTest#2026", linkedUser.getPasswordHash())).isTrue();
        assertThat(response.userId()).isEqualTo(226L);
        assertThat(response.toString()).doesNotContain("CampusTest#2026", "passwordHash");
        verify(passwordEncoder).encode("CampusTest#2026");
        verify(users, times(1)).save(any(User.class));
        verify(users).save(same(linkedUser));
        verify(students).save(student);
    }

    @Test
    void studentCannotUseProfileUpdateToSetTheirLoginPassword() {
        when(currentUser.isAdmin()).thenReturn(false);
        when(currentUser.isHod()).thenReturn(false);
        when(students.findById(17L)).thenReturn(Optional.of(student));

        assertThrows(ForbiddenOperationException.class, () -> service.update(17L, request("CampusTest#2026")));

        verify(passwordEncoder, never()).encode(any());
        verify(users, never()).save(any());
        verify(students, never()).save(any());
    }

    private void authenticateAs(RoleName roleName) {
        User actor = User.builder()
                .id(500L)
                .fullName("Test Administrator")
                .email("administrator@example.test")
                .passwordHash("not-used")
                .role(Role.builder().name(roleName).build())
                .enabled(true)
                .accountNonLocked(true)
                .build();
        when(currentUser.getCurrentUser()).thenReturn(new CustomUserDetails(actor));
    }

    private StudentRequest request(String password) {
        return new StudentRequest(
                "Abhishek Khedkar",
                "abhishek@example.test",
                password,
                226L,
                "COMP2026001",
                LocalDate.of(2026, 6, 1),
                2026,
                3L,
                null,
                StudentStatus.ACTIVE,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}
