package com.smartcampus.backend.schema;

import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.entity.AcademicYearStatus;
import com.smartcampus.backend.academic.entity.DegreeLevel;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.academic.entity.SemesterStatus;
import com.smartcampus.backend.academic.entity.Subject;
import com.smartcampus.backend.academic.entity.SubjectType;
import com.smartcampus.backend.academic.repository.AcademicProgramRepository;
import com.smartcampus.backend.academic.repository.AcademicYearRepository;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.academic.repository.SemesterRepository;
import com.smartcampus.backend.academic.repository.SubjectRepository;
import com.smartcampus.backend.attendance.entity.AttendanceRecord;
import com.smartcampus.backend.attendance.entity.AttendanceSession;
import com.smartcampus.backend.attendance.entity.AttendanceSessionStatus;
import com.smartcampus.backend.attendance.entity.AttendanceSource;
import com.smartcampus.backend.attendance.entity.AttendanceStatus;
import com.smartcampus.backend.attendance.repository.AttendanceRecordRepository;
import com.smartcampus.backend.attendance.repository.AttendanceSessionRepository;
import com.smartcampus.backend.classroom.entity.Building;
import com.smartcampus.backend.classroom.entity.Classroom;
import com.smartcampus.backend.classroom.entity.RoomType;
import com.smartcampus.backend.classroom.repository.BuildingRepository;
import com.smartcampus.backend.classroom.repository.ClassroomRepository;
import com.smartcampus.backend.examination.entity.ExamRegistration;
import com.smartcampus.backend.examination.entity.ExamRegistrationStatus;
import com.smartcampus.backend.examination.entity.ExamType;
import com.smartcampus.backend.examination.entity.Examination;
import com.smartcampus.backend.examination.entity.ExaminationStatus;
import com.smartcampus.backend.examination.repository.ExamRegistrationRepository;
import com.smartcampus.backend.examination.repository.ExaminationRepository;
import com.smartcampus.backend.faculty.entity.EmploymentStatus;
import com.smartcampus.backend.faculty.entity.Faculty;
import com.smartcampus.backend.faculty.repository.FacultyRepository;
import com.smartcampus.backend.library.entity.Book;
import com.smartcampus.backend.library.entity.BookCopy;
import com.smartcampus.backend.library.entity.BookCopyStatus;
import com.smartcampus.backend.library.entity.BookIssue;
import com.smartcampus.backend.library.entity.BookIssueStatus;
import com.smartcampus.backend.library.repository.BookCopyRepository;
import com.smartcampus.backend.library.repository.BookIssueRepository;
import com.smartcampus.backend.library.repository.BookRepository;
import com.smartcampus.backend.placement.entity.ApplicationStage;
import com.smartcampus.backend.placement.entity.Company;
import com.smartcampus.backend.placement.entity.JobPosting;
import com.smartcampus.backend.placement.entity.JobPostingStatus;
import com.smartcampus.backend.placement.entity.PlacementApplication;
import com.smartcampus.backend.placement.repository.CompanyRepository;
import com.smartcampus.backend.placement.repository.JobPostingRepository;
import com.smartcampus.backend.placement.repository.PlacementApplicationRepository;
import com.smartcampus.backend.student.entity.EnrollmentStatus;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.entity.StudentEnrollment;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.student.repository.StudentEnrollmentRepository;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.user.entity.Role;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.RoleRepository;
import com.smartcampus.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.jwt.secret=smart-campus-360-test-only-signing-key-minimum-32-bytes",
        "app.jwt.expiration-ms=3600000"
})
class SchemaConstraintsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private AcademicProgramRepository programRepository;
    @Autowired private AcademicYearRepository academicYearRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private StudentEnrollmentRepository enrollmentRepository;
    @Autowired private FacultyRepository facultyRepository;
    @Autowired private BuildingRepository buildingRepository;
    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private AttendanceSessionRepository attendanceSessionRepository;
    @Autowired private AttendanceRecordRepository attendanceRecordRepository;
    @Autowired private ExaminationRepository examinationRepository;
    @Autowired private ExamRegistrationRepository examRegistrationRepository;
    @Autowired private BookRepository bookRepository;
    @Autowired private BookCopyRepository bookCopyRepository;
    @Autowired private BookIssueRepository bookIssueRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private JobPostingRepository jobPostingRepository;
    @Autowired private PlacementApplicationRepository placementApplicationRepository;

    @Test
    void flywayMigrationsAndActuatorHealthAreValid() throws Exception {
        Integer appliedCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = 1",
                Integer.class
        );
        assertThat(appliedCount).isEqualTo(16);

        assertThat(jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns " +
                        "WHERE table_schema = 'smart_campus_db' AND table_name IN " +
                        "('examinations', 'books', 'students', 'fee_structures', 'companies', 'job_postings', 'placement_drives', 'placement_applications')",
                String.class
        )).contains("active", "student_category", "applicable_student_category",
                "registration_number", "job_type", "registration_opens_at",
                "placement_drive_id", "current_selection_stage");

        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'smart_campus_db'",
                String.class
        );
        assertThat(tables).contains(
                "roles", "users", "revoked_tokens",
                "departments", "academic_programs", "academic_years", "semesters", "subjects", "program_subjects",
                "students", "student_guardians", "student_enrollments",
                "faculty", "faculty_subjects", "faculty_availability",
                "buildings", "classrooms",
                "attendance_sessions", "attendance_records",
                "timetables", "timetable_entries", "timetable_periods", "attendance_record_audit",
                "examinations", "exam_schedules", "exam_registrations", "exam_results",
                "books", "book_copies", "book_issues",
                "fee_structures", "student_fees", "fee_payments",
                "companies", "job_postings", "placement_drives", "placement_applications", "placement_results",
                "job_eligible_departments", "job_eligible_programs", "placement_drive_stages",
                "placement_application_history", "student_placement_profiles",
                "notifications", "user_notifications", "documents", "document_access",
                "model_metadata", "prediction_records", "student_risk_assessments",
                "knowledge_documents", "knowledge_chunks", "assistant_conversations", "assistant_messages", "retrieval_sources"
        );

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void databaseConstraintsPreventDuplicateBusinessRecordsAndInvalidForeignKeys() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Role studentRole = roleRepository.findByName(RoleName.STUDENT).orElseThrow();
        Role facultyRole = roleRepository.findByName(RoleName.FACULTY).orElseThrow();

        User studentUser = null;
        User facultyUser = null;
        Department dept = null;
        AcademicProgram program = null;
        AcademicYear year = null;
        Semester semester = null;
        Subject subject = null;
        Building building = null;
        Classroom classroom = null;
        Student student = null;
        Faculty faculty = null;
        StudentEnrollment enrollment = null;
        AttendanceSession session = null;
        AttendanceRecord attendanceRecord = null;
        Examination examination = null;
        ExamRegistration examRegistration = null;
        Book book = null;
        BookCopy bookCopy = null;
        BookIssue bookIssue = null;
        Company company = null;
        JobPosting jobPosting = null;
        PlacementApplication application = null;

        try {
            studentUser = userRepository.save(User.builder()
                    .fullName("Schema Test Student")
                    .email("schema-student-" + suffix + "@test.smartcampus.edu")
                    .passwordHash("$2a$10$testHashPlaceholderDoNotUseInProd12345678901234567890")
                    .role(studentRole)
                    .enabled(true)
                    .accountNonLocked(true)
                    .build());

            facultyUser = userRepository.save(User.builder()
                    .fullName("Schema Test Faculty")
                    .email("schema-faculty-" + suffix + "@test.smartcampus.edu")
                    .passwordHash("$2a$10$testHashPlaceholderDoNotUseInProd12345678901234567890")
                    .role(facultyRole)
                    .enabled(true)
                    .accountNonLocked(true)
                    .build());

            dept = new Department();
            dept.setCode("DEP" + suffix.toUpperCase());
            dept.setName("Department " + suffix);
            dept = departmentRepository.save(dept);

            Department dupDept = new Department();
            dupDept.setCode(dept.getCode());
            dupDept.setName("Other " + suffix);
            assertThatThrownBy(() -> departmentRepository.saveAndFlush(dupDept))
                    .isInstanceOf(DataIntegrityViolationException.class);

            program = new AcademicProgram();
            program.setDepartment(dept);
            program.setCode("PRG" + suffix.toUpperCase());
            program.setName("B.E. Computer Engineering " + suffix);
            program.setDegreeLevel(DegreeLevel.UNDERGRADUATE);
            program.setDurationYears(4);
            program.setTotalSemesters(8);
            program = programRepository.save(program);

            year = new AcademicYear();
            year.setYearCode("AY-" + suffix);
            year.setStartDate(LocalDate.of(2026, 7, 1));
            year.setEndDate(LocalDate.of(2027, 6, 30));
            year.setStatus(AcademicYearStatus.ACTIVE);
            year = academicYearRepository.save(year);

            semester = new Semester();
            semester.setProgram(program);
            semester.setAcademicYear(year);
            semester.setSemesterNumber(1);
            semester.setName("Semester 1");
            semester.setStartDate(LocalDate.of(2026, 7, 15));
            semester.setEndDate(LocalDate.of(2026, 12, 15));
            semester.setStatus(SemesterStatus.ACTIVE);
            semester = semesterRepository.save(semester);

            subject = new Subject();
            subject.setDepartment(dept);
            subject.setCode("SUB-" + suffix);
            subject.setName("Database Systems");
            subject.setCredits(new BigDecimal("4.00"));
            subject.setSubjectType(SubjectType.THEORY);
            subject = subjectRepository.save(subject);

            building = new Building();
            building.setCode("BLD-" + suffix);
            building.setName("Main Block " + suffix);
            building.setTotalFloors(4);
            building = buildingRepository.save(building);

            classroom = new Classroom();
            classroom.setBuilding(building);
            classroom.setRoomNumber("101");
            classroom.setCapacity(60);
            classroom.setRoomType(RoomType.LECTURE_HALL);
            classroom = classroomRepository.save(classroom);

            student = new Student();
            student.setUser(studentUser);
            student.setEnrollmentNumber("ENR-" + suffix);
            student.setAdmissionDate(LocalDate.of(2026, 7, 10));
            student.setAdmissionYear(2026);
            student.setCurrentProgram(program);
            student.setCurrentSemester(semester);
            student.setAcademicStatus(StudentStatus.ACTIVE);
            student = studentRepository.save(student);

            faculty = new Faculty();
            faculty.setUser(facultyUser);
            faculty.setEmployeeCode("EMP-" + suffix);
            faculty.setDepartment(dept);
            faculty.setDesignation("Assistant Professor");
            faculty.setJoiningDate(LocalDate.of(2024, 1, 10));
            faculty.setEmploymentStatus(EmploymentStatus.ACTIVE);
            faculty = facultyRepository.save(faculty);

            // Prevent duplicate StudentEnrollment for same (student, semester)
            enrollment = new StudentEnrollment();
            enrollment.setStudent(student);
            enrollment.setProgram(program);
            enrollment.setAcademicYear(year);
            enrollment.setSemester(semester);
            enrollment.setEnrollmentDate(LocalDate.of(2026, 7, 15));
            enrollment.setStatus(EnrollmentStatus.ENROLLED);
            enrollment = enrollmentRepository.save(enrollment);

            StudentEnrollment dupEnrollment = new StudentEnrollment();
            dupEnrollment.setStudent(student);
            dupEnrollment.setProgram(program);
            dupEnrollment.setAcademicYear(year);
            dupEnrollment.setSemester(semester);
            dupEnrollment.setEnrollmentDate(LocalDate.of(2026, 7, 16));
            dupEnrollment.setStatus(EnrollmentStatus.ENROLLED);
            assertThatThrownBy(() -> enrollmentRepository.saveAndFlush(dupEnrollment))
                    .isInstanceOf(DataIntegrityViolationException.class);

            // Prevent duplicate AttendanceRecord for same (session, student)
            session = new AttendanceSession();
            session.setSessionCode("SES-" + suffix);
            session.setSubject(subject);
            session.setFaculty(faculty);
            session.setSemester(semester);
            session.setClassroom(classroom);
            session.setSessionDate(LocalDate.of(2026, 9, 1));
            session.setStartTime(LocalTime.of(9, 0));
            session.setStatus(AttendanceSessionStatus.ACTIVE);
            session = attendanceSessionRepository.save(session);

            attendanceRecord = new AttendanceRecord();
            attendanceRecord.setSession(session);
            attendanceRecord.setStudent(student);
            attendanceRecord.setStatus(AttendanceStatus.PRESENT);
            attendanceRecord.setMarkedAt(Instant.now());
            attendanceRecord.setSource(AttendanceSource.QR_SCAN);
            attendanceRecord = attendanceRecordRepository.save(attendanceRecord);

            AttendanceRecord dupAttendance = new AttendanceRecord();
            dupAttendance.setSession(session);
            dupAttendance.setStudent(student);
            dupAttendance.setStatus(AttendanceStatus.PRESENT);
            dupAttendance.setMarkedAt(Instant.now());
            dupAttendance.setSource(AttendanceSource.MANUAL_FACULTY);
            assertThatThrownBy(() -> attendanceRecordRepository.saveAndFlush(dupAttendance))
                    .isInstanceOf(DataIntegrityViolationException.class);

            // Prevent duplicate ExamRegistration for same (examination, student)
            examination = new Examination();
            examination.setName("Mid Sem " + suffix);
            examination.setExamCode("EX-" + suffix);
            examination.setExamType(ExamType.INTERNAL);
            examination.setAcademicYear(year);
            examination.setSemester(semester);
            examination.setStartDate(LocalDate.of(2026, 10, 1));
            examination.setEndDate(LocalDate.of(2026, 10, 10));
            examination.setStatus(ExaminationStatus.SCHEDULED);
            examination = examinationRepository.save(examination);

            examRegistration = new ExamRegistration();
            examRegistration.setExamination(examination);
            examRegistration.setStudent(student);
            examRegistration.setStatus(ExamRegistrationStatus.REGISTERED);
            examRegistration.setRegisteredAt(Instant.now());
            examRegistration = examRegistrationRepository.save(examRegistration);

            ExamRegistration dupRegistration = new ExamRegistration();
            dupRegistration.setExamination(examination);
            dupRegistration.setStudent(student);
            dupRegistration.setStatus(ExamRegistrationStatus.REGISTERED);
            dupRegistration.setRegisteredAt(Instant.now());
            assertThatThrownBy(() -> examRegistrationRepository.saveAndFlush(dupRegistration))
                    .isInstanceOf(DataIntegrityViolationException.class);

            // Prevent issuing the same physical BookCopy twice concurrently
            book = new Book();
            book.setIsbn("978-" + suffix);
            book.setTitle("Clean Architecture");
            book.setAuthor("Robert C. Martin");
            book.setCategory("Computer Science");
            book = bookRepository.save(book);

            bookCopy = new BookCopy();
            bookCopy.setBook(book);
            bookCopy.setAccessionNumber("ACC-" + suffix);
            bookCopy.setCopyStatus(BookCopyStatus.AVAILABLE);
            bookCopy = bookCopyRepository.save(bookCopy);

            bookIssue = new BookIssue();
            bookIssue.setBookCopy(bookCopy);
            bookIssue.setBorrowerUser(studentUser);
            bookIssue.setIssueDate(LocalDate.of(2026, 9, 1));
            bookIssue.setDueDate(LocalDate.of(2026, 9, 15));
            bookIssue.setIssueStatus(BookIssueStatus.ISSUED);
            bookIssue = bookIssueRepository.save(bookIssue);

            BookIssue concurrentIssue = new BookIssue();
            concurrentIssue.setBookCopy(bookCopy);
            concurrentIssue.setBorrowerUser(facultyUser);
            concurrentIssue.setIssueDate(LocalDate.of(2026, 9, 2));
            concurrentIssue.setDueDate(LocalDate.of(2026, 9, 16));
            concurrentIssue.setIssueStatus(BookIssueStatus.ISSUED);
            assertThatThrownBy(() -> bookIssueRepository.saveAndFlush(concurrentIssue))
                    .isInstanceOf(DataIntegrityViolationException.class);

            // Prevent duplicate PlacementApplication for same (jobPosting, student)
            company = new Company();
            company.setName("Tech Corp " + suffix);
            company.setIndustry("Software");
            company = companyRepository.save(company);

            jobPosting = new JobPosting();
            jobPosting.setCompany(company);
            jobPosting.setAcademicYear(year);
            jobPosting.setJobTitle("Software Engineer");
            jobPosting.setJobDescription("Full-stack engineering role");
            jobPosting.setApplicationDeadline(Instant.now().plusSeconds(86400));
            jobPosting.setStatus(JobPostingStatus.OPEN);
            jobPosting = jobPostingRepository.save(jobPosting);

            application = new PlacementApplication();
            application.setJobPosting(jobPosting);
            application.setStudent(student);
            application.setStage(ApplicationStage.APPLIED);
            application.setAppliedAt(Instant.now());
            application = placementApplicationRepository.save(application);

            PlacementApplication dupApplication = new PlacementApplication();
            dupApplication.setJobPosting(jobPosting);
            dupApplication.setStudent(student);
            dupApplication.setStage(ApplicationStage.APPLIED);
            dupApplication.setAppliedAt(Instant.now());
            assertThatThrownBy(() -> placementApplicationRepository.saveAndFlush(dupApplication))
                    .isInstanceOf(DataIntegrityViolationException.class);

            // Verify FK enforcement rejects non-existent foreign key references
            assertThatThrownBy(() -> jdbcTemplate.update(
                    "INSERT INTO classrooms (building_id, room_number, floor_number, capacity, room_type, available) VALUES (?, ?, ?, ?, ?, ?)",
                    99999999L, "Z99", 1, 30, "LECTURE_HALL", true
            )).isInstanceOf(DataIntegrityViolationException.class);
        } finally {
            if (application != null && application.getId() != null) {
                placementApplicationRepository.deleteById(application.getId());
            }
            if (jobPosting != null && jobPosting.getId() != null) {
                jobPostingRepository.deleteById(jobPosting.getId());
            }
            if (company != null && company.getId() != null) {
                companyRepository.deleteById(company.getId());
            }
            if (bookIssue != null && bookIssue.getId() != null) {
                bookIssueRepository.deleteById(bookIssue.getId());
            }
            if (bookCopy != null && bookCopy.getId() != null) {
                bookCopyRepository.deleteById(bookCopy.getId());
            }
            if (book != null && book.getId() != null) {
                bookRepository.deleteById(book.getId());
            }
            if (examRegistration != null && examRegistration.getId() != null) {
                examRegistrationRepository.deleteById(examRegistration.getId());
            }
            if (examination != null && examination.getId() != null) {
                examinationRepository.deleteById(examination.getId());
            }
            if (attendanceRecord != null && attendanceRecord.getId() != null) {
                attendanceRecordRepository.deleteById(attendanceRecord.getId());
            }
            if (session != null && session.getId() != null) {
                attendanceSessionRepository.deleteById(session.getId());
            }
            if (enrollment != null && enrollment.getId() != null) {
                enrollmentRepository.deleteById(enrollment.getId());
            }
            if (faculty != null && faculty.getId() != null) {
                facultyRepository.deleteById(faculty.getId());
            }
            if (student != null && student.getId() != null) {
                studentRepository.deleteById(student.getId());
            }
            if (classroom != null && classroom.getId() != null) {
                classroomRepository.deleteById(classroom.getId());
            }
            if (building != null && building.getId() != null) {
                buildingRepository.deleteById(building.getId());
            }
            if (subject != null && subject.getId() != null) {
                subjectRepository.deleteById(subject.getId());
            }
            if (semester != null && semester.getId() != null) {
                semesterRepository.deleteById(semester.getId());
            }
            if (year != null && year.getId() != null) {
                academicYearRepository.deleteById(year.getId());
            }
            if (program != null && program.getId() != null) {
                programRepository.deleteById(program.getId());
            }
            if (dept != null && dept.getId() != null) {
                departmentRepository.deleteById(dept.getId());
            }
            if (facultyUser != null && facultyUser.getId() != null) {
                userRepository.deleteById(facultyUser.getId());
            }
            if (studentUser != null && studentUser.getId() != null) {
                userRepository.deleteById(studentUser.getId());
            }
        }
    }
}
