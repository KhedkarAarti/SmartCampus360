package com.smartcampus.backend.examination;

import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.entity.Semester;
import com.smartcampus.backend.academic.entity.Subject;
import com.smartcampus.backend.academic.repository.*;
import com.smartcampus.backend.classroom.repository.ClassroomRepository;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.security.Phase8AccessService;
import com.smartcampus.backend.examination.dto.ExaminationDtos.ResultRequest;
import com.smartcampus.backend.examination.entity.*;
import com.smartcampus.backend.examination.repository.*;
import com.smartcampus.backend.examination.service.ExaminationService;
import com.smartcampus.backend.faculty.repository.*;
import com.smartcampus.backend.student.repository.*;
import com.smartcampus.backend.student.entity.EnrollmentStatus;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.entity.StudentStatus;
import com.smartcampus.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ExaminationServiceTest {

    @Test
    void duplicateStudentRegistrationIsRejected() {
        ExaminationRepository examinations = mock(ExaminationRepository.class);
        ExamRegistrationRepository registrations = mock(ExamRegistrationRepository.class);
        StudentRepository students = mock(StudentRepository.class);
        StudentEnrollmentRepository enrollments = mock(StudentEnrollmentRepository.class);
        Phase8AccessService access = mock(Phase8AccessService.class);
        ExaminationService service = new ExaminationService(
                examinations, mock(ExamScheduleRepository.class), registrations, mock(ExamResultRepository.class),
                mock(AcademicYearRepository.class), mock(SemesterRepository.class), mock(SubjectRepository.class),
                mock(ProgramSubjectRepository.class), mock(ClassroomRepository.class), students, enrollments,
                mock(FacultyRepository.class), mock(FacultySubjectRepository.class),
                mock(UserRepository.class), access);
        AcademicProgram program = new AcademicProgram();
        program.setId(5L);
        Department department = new Department();
        department.setId(4L);
        program.setDepartment(department);
        Semester semester = new Semester();
        semester.setId(6L);
        semester.setProgram(program);
        Examination examination = new Examination();
        examination.setId(1L);
        examination.setSemester(semester);
        Student student = new Student();
        student.setId(10L);
        student.setCurrentProgram(program);
        student.setAcademicStatus(StudentStatus.ACTIVE);
        when(examinations.findById(1L)).thenReturn(Optional.of(examination));
        when(students.findById(10L)).thenReturn(Optional.of(student));
        when(enrollments.existsByStudentIdAndSemesterIdAndStatus(10L, 6L, EnrollmentStatus.ENROLLED))
                .thenReturn(true);
        when(registrations.existsByExaminationIdAndStudentId(1L, 10L)).thenReturn(true);
        when(access.isAdmin()).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.register(1L, new com.smartcampus.backend.examination.dto.ExaminationDtos.RegistrationRequest(10L)));
        verify(registrations, never()).save(any());
    }

    @Test
    void resultMarksCannotExceedScheduleMaximum() {
        ExaminationRepository examinations = mock(ExaminationRepository.class);
        ExamScheduleRepository schedules = mock(ExamScheduleRepository.class);
        Phase8AccessService access = mock(Phase8AccessService.class);
        ExaminationService service = new ExaminationService(
                examinations, schedules, mock(ExamRegistrationRepository.class), mock(ExamResultRepository.class),
                mock(AcademicYearRepository.class), mock(SemesterRepository.class), mock(SubjectRepository.class),
                mock(ProgramSubjectRepository.class), mock(ClassroomRepository.class),
                mock(StudentRepository.class), mock(StudentEnrollmentRepository.class),
                mock(FacultyRepository.class), mock(FacultySubjectRepository.class),
                mock(UserRepository.class), access);
        Department department = new Department();
        department.setId(4L);
        AcademicProgram program = new AcademicProgram();
        program.setId(5L);
        program.setDepartment(department);
        Semester semester = new Semester();
        semester.setId(6L);
        semester.setProgram(program);
        Examination examination = new Examination();
        examination.setId(1L);
        examination.setSemester(semester);
        ExamSchedule schedule = new ExamSchedule();
        schedule.setId(2L);
        schedule.setExamination(examination);
        schedule.setMaxMarks(new BigDecimal("100.00"));
        schedule.setPassingMarks(new BigDecimal("40.00"));
        when(examinations.findById(1L)).thenReturn(Optional.of(examination));
        when(schedules.findById(2L)).thenReturn(Optional.of(schedule));
        when(access.isAdmin()).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.recordResult(1L,
                new ResultRequest(2L, 10L, new BigDecimal("100.01"), null)));
    }

    @Test
    void overlappingExaminationForSameProgramSemesterIsRejected() {
        ExaminationRepository examinations = mock(ExaminationRepository.class);
        ExamScheduleRepository schedules = mock(ExamScheduleRepository.class);
        SemesterRepository semesters = mock(SemesterRepository.class);
        SubjectRepository subjects = mock(SubjectRepository.class);
        ProgramSubjectRepository programSubjects = mock(ProgramSubjectRepository.class);
        ClassroomRepository classrooms = mock(ClassroomRepository.class);
        Phase8AccessService access = mock(Phase8AccessService.class);
        ExaminationService service = new ExaminationService(
                examinations, schedules, mock(ExamRegistrationRepository.class), mock(ExamResultRepository.class),
                mock(AcademicYearRepository.class), semesters, subjects, programSubjects, classrooms,
                mock(StudentRepository.class), mock(StudentEnrollmentRepository.class),
                mock(FacultyRepository.class), mock(FacultySubjectRepository.class),
                mock(UserRepository.class), access);
        Department department = new Department();
        department.setId(4L);
        AcademicProgram program = new AcademicProgram();
        program.setId(5L);
        program.setDepartment(department);
        Semester semester = new Semester();
        semester.setId(6L);
        semester.setProgram(program);
        semester.setSemesterNumber(2);
        semester.setStartDate(java.time.LocalDate.of(2026, 12, 1));
        semester.setEndDate(java.time.LocalDate.of(2027, 1, 31));
        AcademicYear year = new AcademicYear();
        year.setId(7L);
        semester.setAcademicYear(year);
        Examination examination = new Examination();
        examination.setId(1L);
        examination.setSemester(semester);
        examination.setStartDate(java.time.LocalDate.of(2026, 12, 1));
        examination.setEndDate(java.time.LocalDate.of(2027, 1, 31));
        Subject subject = new Subject();
        subject.setId(8L);
        subject.setActive(true);
        com.smartcampus.backend.academic.entity.ProgramSubject mapping =
                new com.smartcampus.backend.academic.entity.ProgramSubject();
        mapping.setSubject(subject);
        com.smartcampus.backend.classroom.entity.Classroom room =
                new com.smartcampus.backend.classroom.entity.Classroom();
        room.setId(9L);
        room.setAvailable(true);
        Examination otherExamination = new Examination();
        otherExamination.setId(2L);
        otherExamination.setSemester(semester);
        ExamSchedule existing = new ExamSchedule();
        existing.setId(20L);
        existing.setExamination(otherExamination);
        existing.setSubject(subject);
        existing.setClassroom(room);
        existing.setExamDate(java.time.LocalDate.of(2026, 12, 15));
        existing.setStartTime(java.time.LocalTime.of(9, 0));
        existing.setDurationMinutes(60);
        existing.setStatus(ExamScheduleStatus.SCHEDULED);
        when(examinations.findById(1L)).thenReturn(Optional.of(examination));
        when(semesters.findByIdForUpdate(6L)).thenReturn(Optional.of(semester));
        when(classrooms.findByIdForUpdate(9L)).thenReturn(Optional.of(room));
        when(subjects.findById(8L)).thenReturn(Optional.of(subject));
        when(programSubjects.findByProgramIdAndSemesterNumber(5L, 2)).thenReturn(java.util.List.of(mapping));
        when(schedules.findAll()).thenReturn(java.util.List.of(existing));
        when(access.isAdmin()).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createSchedule(1L,
                new com.smartcampus.backend.examination.dto.ExaminationDtos.ScheduleRequest(
                        8L, 9L, java.time.LocalDate.of(2026, 12, 15),
                        java.time.LocalTime.of(9, 30), java.time.LocalTime.of(10, 30),
                        new BigDecimal("100"), new BigDecimal("40"))));
        verify(schedules, never()).save(any());
    }
}
