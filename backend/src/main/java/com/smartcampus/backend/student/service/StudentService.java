package com.smartcampus.backend.student.service;

import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.exception.*;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.student.dto.*;
import com.smartcampus.backend.student.entity.*;
import com.smartcampus.backend.student.repository.*;
import com.smartcampus.backend.user.entity.*;
import com.smartcampus.backend.user.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class StudentService {
    private final StudentRepository students;
    private final StudentGuardianRepository guardians;
    private final StudentEnrollmentRepository enrollments;
    private final AcademicProgramRepository programs;
    private final AcademicYearRepository years;
    private final SemesterRepository semesters;
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUser;

    public StudentService(StudentRepository students, StudentGuardianRepository guardians,
                          StudentEnrollmentRepository enrollments, AcademicProgramRepository programs,
                          AcademicYearRepository years, SemesterRepository semesters,
                          UserRepository users, RoleRepository roles, PasswordEncoder passwordEncoder,
                          CurrentUserService currentUser) {
        this.students = students; this.guardians = guardians; this.enrollments = enrollments;
        this.programs = programs; this.years = years; this.semesters = semesters;
        this.users = users; this.roles = roles; this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public PagedResponse<StudentResponse> list(String search, Long departmentId, Long programId,
                                                Long academicYearId, Long semesterId,
                                                StudentStatus status, Pageable pageable) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.STUDENT) throw new ForbiddenOperationException("Use the self profile endpoint.");
        Specification<Student> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String p = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("enrollmentNumber")), p),
                        cb.like(cb.lower(root.get("user").get("fullName")), p),
                        cb.like(cb.lower(root.get("user").get("email")), p)));
            }
            if (departmentId != null) predicates.add(cb.equal(root.get("currentProgram").get("department").get("id"), departmentId));
            if (programId != null) predicates.add(cb.equal(root.get("currentProgram").get("id"), programId));
            if (semesterId != null) predicates.add(cb.equal(root.get("currentSemester").get("id"), semesterId));
            if (status != null) predicates.add(cb.equal(root.get("academicStatus"), status));
            if (role == RoleName.HOD) predicates.add(cb.equal(
                    root.get("currentProgram").get("department").get("id"), currentUser.requireHodDepartmentId()));
            if (academicYearId != null) {
                jakarta.persistence.criteria.Subquery<StudentEnrollment> sub =
                        query.subquery(StudentEnrollment.class);
                jakarta.persistence.criteria.Root<StudentEnrollment> enrollmentRoot =
                        sub.from(StudentEnrollment.class);
                sub.select(enrollmentRoot);
                sub.where(cb.equal(enrollmentRoot.get("student").get("id"), root.get("id")),
                        cb.equal(enrollmentRoot.get("academicYear").get("id"), academicYearId));
                predicates.add(cb.exists(sub));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return PagedResponse.from(students.findAll(spec, pageable).map(this::toStudent));
    }

    @Transactional(readOnly = true)
    public StudentResponse get(Long id) {
        Student student = students.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student not found: " + id));
        assertStudentAccess(student);
        return toStudent(student);
    }

    @Transactional(readOnly = true)
    public StudentResponse getSelf() {
        User user = users.findById(currentUser.getCurrentUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
        Student student = students.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
        return toStudent(student);
    }

    @Transactional
    public StudentResponse create(StudentRequest r) {
        requireManagementRole();
        if (r.userId() == null && (r.password() == null || r.password().isBlank()))
            throw new IllegalArgumentException("Password is required when creating a student account.");
        if (students.findByEnrollmentNumberIgnoreCase(r.enrollmentNumber().trim()).isPresent())
            throw new ConflictException("Enrollment number already exists.");
        User user;
        if (r.userId() == null) {
            if (users.existsByEmailIgnoreCase(r.email().trim())) throw new ConflictException("Email already exists.");
            Role role = roles.findByName(RoleName.STUDENT).orElseThrow(() ->
                    new ResourceNotFoundException("STUDENT role not found."));
            user = User.builder().fullName(r.fullName().trim()).email(r.email().trim().toLowerCase())
                    .passwordHash(passwordEncoder.encode(r.password())).role(role).enabled(true).accountNonLocked(true).build();
            user = users.save(user);
        } else {
            user = users.findById(r.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
            if (user.getRole().getName() != RoleName.STUDENT)
                throw new IllegalArgumentException("An existing account must already have the STUDENT role.");
            if (students.findByUserId(user.getId()).isPresent())
                throw new ConflictException("This account is already linked to a student profile.");
            if (!user.getEmail().equalsIgnoreCase(r.email().trim())
                    || !user.getFullName().equals(r.fullName().trim()))
                throw new IllegalArgumentException("The selected user ID must match the supplied name and email.");
        }
        AcademicProgram program = programs.findById(r.currentProgramId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found."));
        if (currentUser.getCurrentUser().getRoleName() == RoleName.HOD)
            currentUser.assertHodDepartmentAccess(program.getDepartment().getId());
        Semester semester = resolveSemester(r.currentSemesterId(), program);
        Student student = new Student();
        student.setUser(user); student.setEnrollmentNumber(r.enrollmentNumber().trim().toUpperCase());
        student.setAdmissionDate(r.admissionDate()); student.setAdmissionYear(r.admissionYear());
        student.setCurrentProgram(program); student.setCurrentSemester(semester);
        student.setAcademicStatus(r.academicStatus() == null ? StudentStatus.ACTIVE : r.academicStatus());
        applyDetails(student, r);
        return toStudent(students.save(student));
    }

    @Transactional
    public StudentResponse update(Long id, StudentRequest r) {
        Student student = students.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student not found: " + id));
        assertStudentManagementAccess(student);
        if (r.userId() != null && !r.userId().equals(student.getUser().getId()))
            throw new IllegalArgumentException("A student profile cannot be relinked to another account.");
        if (students.findByEnrollmentNumberIgnoreCase(r.enrollmentNumber().trim())
                .filter(s -> !s.getId().equals(id)).isPresent())
            throw new ConflictException("Enrollment number already exists.");
        AcademicProgram program = programs.findById(r.currentProgramId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found."));
        if (currentUser.getCurrentUser().getRoleName() == RoleName.HOD)
            currentUser.assertHodDepartmentAccess(program.getDepartment().getId());
        Semester semester = resolveSemester(r.currentSemesterId(), program);
        User user = student.getUser();
        if (users.findByEmailIgnoreCase(r.email().trim()).filter(u -> !u.getId().equals(user.getId())).isPresent())
            throw new ConflictException("Email already exists.");
        user.setFullName(r.fullName().trim()); user.setEmail(r.email().trim().toLowerCase());
        student.setEnrollmentNumber(r.enrollmentNumber().trim().toUpperCase());
        student.setAdmissionDate(r.admissionDate()); student.setAdmissionYear(r.admissionYear());
        student.setCurrentProgram(program); student.setCurrentSemester(semester);
        if (r.academicStatus() != null) student.setAcademicStatus(r.academicStatus());
        applyDetails(student, r);
        if (r.password() != null && !r.password().isBlank()) user.setPasswordHash(passwordEncoder.encode(r.password()));
        users.save(user);
        return toStudent(students.save(student));
    }

    @Transactional
    public StudentResponse setStatus(Long id, StudentStatus status) {
        Student student = students.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student not found: " + id));
        assertStudentManagementAccess(student);
        student.setAcademicStatus(status);
        student.getUser().setEnabled(status == StudentStatus.ACTIVE);
        users.save(student.getUser());
        return toStudent(students.save(student));
    }

    @Transactional
    public GuardianResponse addGuardian(Long studentId, GuardianRequest r) {
        Student student = requireStudent(studentId); assertStudentManagementAccess(student);
        StudentGuardian g = new StudentGuardian();
        g.setStudent(student); g.setFullName(r.fullName().trim()); g.setRelationship(r.relationship().trim());
        g.setPhone(r.phone().trim()); g.setEmail(trim(r.email())); g.setOccupation(trim(r.occupation())); g.setPrimary(r.primary());
        return toGuardian(guardians.save(g));
    }

    @Transactional
    public GuardianResponse updateGuardian(Long studentId, Long guardianId, GuardianRequest r) {
        Student student = requireStudent(studentId);
        assertStudentManagementAccess(student);
        StudentGuardian guardian = guardians.findById(guardianId)
                .orElseThrow(() -> new ResourceNotFoundException("Guardian not found: " + guardianId));
        if (!guardian.getStudent().getId().equals(studentId))
            throw new ResourceNotFoundException("Guardian not found for student: " + studentId);
        guardian.setFullName(r.fullName().trim());
        guardian.setRelationship(r.relationship().trim());
        guardian.setPhone(r.phone().trim());
        guardian.setEmail(trim(r.email()));
        guardian.setOccupation(trim(r.occupation()));
        guardian.setPrimary(r.primary());
        return toGuardian(guardians.save(guardian));
    }

    @Transactional
    public void removeGuardian(Long studentId, Long guardianId) {
        Student student = requireStudent(studentId);
        assertStudentManagementAccess(student);
        StudentGuardian guardian = guardians.findById(guardianId)
                .orElseThrow(() -> new ResourceNotFoundException("Guardian not found: " + guardianId));
        if (!guardian.getStudent().getId().equals(studentId))
            throw new ResourceNotFoundException("Guardian not found for student: " + studentId);
        guardians.delete(guardian);
    }

    @Transactional(readOnly = true)
    public List<GuardianResponse> listGuardians(Long studentId) {
        Student student = requireStudent(studentId);
        assertStudentAccess(student);
        return guardians.findByStudentId(studentId).stream().map(this::toGuardian).toList();
    }

    @Transactional
    public EnrollmentResponse createEnrollment(Long studentId, EnrollmentRequest r) {
        Student student = requireStudent(studentId);
        assertStudentManagementAccess(student);
        AcademicProgram program = programs.findById(r.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found."));
        AcademicYear year = years.findById(r.academicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found."));
        Semester semester = semesters.findById(r.semesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));
        if (!semester.getProgram().getId().equals(program.getId()) ||
            !semester.getAcademicYear().getId().equals(year.getId()))
            throw new IllegalArgumentException("Semester must belong to the selected program and academic year.");
        if (enrollments.findByStudentIdOrderByEnrollmentDateDesc(studentId).stream()
                .anyMatch(e -> e.getSemester().getId().equals(r.semesterId())))
            throw new ConflictException("Student is already enrolled in this semester.");
        StudentEnrollment enrollment = new StudentEnrollment();
        enrollment.setStudent(student); enrollment.setProgram(program); enrollment.setAcademicYear(year);
        enrollment.setSemester(semester); enrollment.setEnrollmentDate(r.enrollmentDate());
        enrollment.setStatus(r.status()); enrollment.setRemarks(trim(r.remarks()));
        return toEnrollment(enrollments.save(enrollment));
    }

    @Transactional
    public EnrollmentResponse updateEnrollment(Long studentId, Long enrollmentId, EnrollmentRequest r) {
        Student student = requireStudent(studentId);
        assertStudentManagementAccess(student);
        StudentEnrollment enrollment = enrollments.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found: " + enrollmentId));
        if (!enrollment.getStudent().getId().equals(studentId))
            throw new ResourceNotFoundException("Enrollment not found for student: " + studentId);
        AcademicProgram program = programs.findById(r.programId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found."));
        AcademicYear year = years.findById(r.academicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found."));
        Semester semester = semesters.findById(r.semesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));
        if (!semester.getProgram().getId().equals(program.getId())
                || !semester.getAcademicYear().getId().equals(year.getId()))
            throw new IllegalArgumentException("Semester must belong to the selected program and academic year.");
        if (enrollments.findByStudentIdOrderByEnrollmentDateDesc(studentId).stream()
                .anyMatch(existing -> !existing.getId().equals(enrollmentId)
                        && existing.getSemester().getId().equals(r.semesterId())))
            throw new ConflictException("Student is already enrolled in this semester.");
        enrollment.setProgram(program);
        enrollment.setAcademicYear(year);
        enrollment.setSemester(semester);
        enrollment.setEnrollmentDate(r.enrollmentDate());
        enrollment.setStatus(r.status());
        enrollment.setRemarks(trim(r.remarks()));
        return toEnrollment(enrollments.save(enrollment));
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> listEnrollments(Long studentId) {
        Student student = requireStudent(studentId);
        assertStudentAccess(student);
        return enrollments.findByStudentIdOrderByEnrollmentDateDesc(studentId).stream()
                .map(this::toEnrollment).toList();
    }

    private Student requireStudent(Long id) {
        return students.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student not found: " + id));
    }

    private void assertStudentAccess(Student student) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.SUPER_ADMIN || role == RoleName.COLLEGE_ADMIN) return;
        if (role == RoleName.HOD) currentUser.assertHodDepartmentAccess(
                student.getCurrentProgram().getDepartment().getId());
        else if (role == RoleName.STUDENT) {
            if (!student.getUser().getId().equals(currentUser.getCurrentUser().getId()))
                throw new ForbiddenOperationException("You can only access your own student profile.");
        } else throw new ForbiddenOperationException("You do not have permission to access student records.");
    }

    private void assertStudentManagementAccess(Student student) {
        requireManagementRole();
        if (currentUser.isHod())
            currentUser.assertHodDepartmentAccess(student.getCurrentProgram().getDepartment().getId());
    }

    private void requireManagementRole() {
        if (!currentUser.isAdmin() && !currentUser.isHod())
            throw new ForbiddenOperationException("Only administrators and HODs can manage student records.");
    }

    private Semester resolveSemester(Long semesterId, AcademicProgram program) {
        if (semesterId == null) return null;
        Semester semester = semesters.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));
        if (!semester.getProgram().getId().equals(program.getId()))
            throw new IllegalArgumentException("Selected semester does not belong to the selected program.");
        return semester;
    }

    private void applyDetails(Student s, StudentRequest r) {
        s.setDateOfBirth(r.dateOfBirth()); s.setGender(trim(r.gender()));
        s.setPhone(trim(r.phone())); s.setAddressLine1(trim(r.addressLine1()));
        s.setAddressLine2(trim(r.addressLine2())); s.setCity(trim(r.city()));
        s.setState(trim(r.state())); s.setPostalCode(trim(r.postalCode()));
    }

    private StudentResponse toStudent(Student s) {
        Semester sem = s.getCurrentSemester();
        return new StudentResponse(s.getId(), s.getUser().getId(), s.getUser().getFullName(),
                s.getUser().getEmail(), s.getUser().isEnabled(), s.getEnrollmentNumber(),
                s.getAdmissionDate(), s.getAdmissionYear(), s.getCurrentProgram().getId(),
                s.getCurrentProgram().getName(), s.getCurrentProgram().getDepartment().getId(),
                s.getCurrentProgram().getDepartment().getName(),
                sem == null ? null : sem.getId(), sem == null ? null : sem.getName(),
                s.getAcademicStatus(), s.getDateOfBirth(), s.getGender(), s.getPhone(),
                s.getAddressLine1(), s.getAddressLine2(), s.getCity(), s.getState(), s.getPostalCode());
    }

    private GuardianResponse toGuardian(StudentGuardian g) {
        return new GuardianResponse(g.getId(), g.getFullName(), g.getRelationship(), g.getPhone(),
                g.getEmail(), g.getOccupation(), g.isPrimary());
    }

    private EnrollmentResponse toEnrollment(StudentEnrollment e) {
        return new EnrollmentResponse(e.getId(), e.getStudent().getId(), e.getProgram().getId(),
                e.getProgram().getName(), e.getAcademicYear().getId(), e.getAcademicYear().getYearCode(),
                e.getSemester().getId(), e.getSemester().getSemesterNumber(), e.getEnrollmentDate(),
                e.getStatus(), e.getRemarks());
    }

    private String trim(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
