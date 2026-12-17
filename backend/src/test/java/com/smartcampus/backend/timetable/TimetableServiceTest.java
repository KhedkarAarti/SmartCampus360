package com.smartcampus.backend.timetable;

import com.smartcampus.backend.academic.entity.*;
import com.smartcampus.backend.academic.repository.*;
import com.smartcampus.backend.classroom.repository.ClassroomRepository;
import com.smartcampus.backend.classroom.entity.Classroom;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.faculty.entity.*;
import com.smartcampus.backend.faculty.repository.*;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.security.CustomUserDetails;
import com.smartcampus.backend.student.repository.*;
import com.smartcampus.backend.student.entity.EnrollmentStatus;
import com.smartcampus.backend.timetable.dto.TimetableCreateRequest;
import com.smartcampus.backend.timetable.dto.SubjectLectureRequirement;
import com.smartcampus.backend.timetable.dto.TimetableConflictRequest;
import com.smartcampus.backend.timetable.dto.TimetableEntryRequest;
import com.smartcampus.backend.timetable.dto.TimetableGenerationRequest;
import com.smartcampus.backend.timetable.dto.TimetablePeriodRequest;
import com.smartcampus.backend.timetable.entity.*;
import com.smartcampus.backend.timetable.entity.TimetableSlotType;
import com.smartcampus.backend.timetable.repository.*;
import com.smartcampus.backend.timetable.service.TimetableService;
import com.smartcampus.backend.user.entity.Role;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class TimetableServiceTest {

    @Test
    void overlappingLectureAndBreakPeriodsAreRejectedBeforePersistence() {
        AcademicProgram program = new AcademicProgram();
        program.setId(3L);
        Department department = new Department();
        department.setId(2L);
        program.setDepartment(department);
        AcademicYear year = new AcademicYear();
        year.setId(4L);
        Semester semester = new Semester();
        semester.setId(5L);
        semester.setProgram(program);
        semester.setAcademicYear(year);
        semester.setStartDate(LocalDate.of(2026, 9, 1));
        semester.setEndDate(LocalDate.of(2027, 1, 31));

        SemesterRepository semesters = mock(SemesterRepository.class);
        AcademicProgramRepository programs = mock(AcademicProgramRepository.class);
        AcademicYearRepository years = mock(AcademicYearRepository.class);
        TimetableRepository timetables = mock(TimetableRepository.class);
        TimetablePeriodRepository periods = mock(TimetablePeriodRepository.class);
        CurrentUserService currentUser = mock(CurrentUserService.class);
        when(currentUser.isAdmin()).thenReturn(true);
        when(semesters.findByIdForUpdate(5L)).thenReturn(Optional.of(semester));
        when(programs.findById(3L)).thenReturn(Optional.of(program));
        when(years.findById(4L)).thenReturn(Optional.of(year));

        TimetableService service = new TimetableService(
                timetables, mock(TimetableEntryRepository.class), periods,
                programs, semesters, years, mock(SubjectRepository.class), mock(ProgramSubjectRepository.class),
                mock(FacultyRepository.class), mock(FacultySubjectRepository.class),
                mock(FacultyAvailabilityRepository.class), mock(ClassroomRepository.class),
                mock(StudentEnrollmentRepository.class), mock(StudentRepository.class),
                mock(UserRepository.class), currentUser, Clock.systemUTC(), 20);
        List<TimetablePeriodRequest> overlapping = List.of(
                new TimetablePeriodRequest(DayOfWeek.MONDAY, 1, "Lecture", LocalTime.of(9, 0),
                        LocalTime.of(10, 0), TimetableSlotType.LECTURE),
                new TimetablePeriodRequest(DayOfWeek.MONDAY, 2, "Break", LocalTime.of(9, 45),
                        LocalTime.of(10, 15), TimetableSlotType.BREAK));

        assertThrows(ConflictException.class, () -> service.create(new TimetableCreateRequest(
                3L, 5L, 4L, "Test timetable", LocalDate.of(2026, 9, 1), null, overlapping)));
        verify(timetables, never()).save(any());
        verify(periods, never()).saveAll(any());
    }

    @Test
    void backtrackingGeneratorPlacesAClassWhenAllConstraintsPermitIt() {
        Fixture fixture = new Fixture();
        fixture.configureGeneration();
        TimetablePeriodRequest period = new TimetablePeriodRequest(DayOfWeek.MONDAY, 1, "Period 1",
                LocalTime.of(9, 0), LocalTime.of(10, 0), TimetableSlotType.LECTURE);
        TimetableGenerationRequest request = new TimetableGenerationRequest(
                3L, 5L, 4L, "Generated schedule", LocalDate.of(2026, 9, 1), null,
                List.of(period), List.of(new SubjectLectureRequirement(9L, 12L, 1, null)), 10);

        var result = fixture.service.generate(request);

        org.junit.jupiter.api.Assertions.assertEquals(TimetableStatus.DRAFT, result.status());
        org.junit.jupiter.api.Assertions.assertEquals(1, result.entries().size());
        org.junit.jupiter.api.Assertions.assertEquals("Algorithms", result.entries().get(0).subjectName());
        org.junit.jupiter.api.Assertions.assertEquals("Room 101", result.entries().get(0).classroomName());
    }

    @Test
    void conflictCheckReportsFacultyDoubleBookingAcrossClasses() {
        Fixture fixture = new Fixture();
        Timetable target = fixture.targetTimetable(100L);
        Timetable other = fixture.targetTimetable(101L);
        AcademicProgram otherProgram = new AcademicProgram();
        otherProgram.setId(30L);
        other.setProgram(otherProgram);
        Semester otherSemester = new Semester();
        otherSemester.setId(50L);
        other.setSemester(otherSemester);
        other.setStatus(TimetableStatus.PUBLISHED);

        TimetablePeriod targetPeriod = fixture.period(target, 77L, LocalTime.of(9, 0), LocalTime.of(10, 0));
        TimetableEntry existing = new TimetableEntry();
        existing.setTimetable(other);
        existing.setFaculty(fixture.faculty);
        existing.setClassroom(fixture.room);
        existing.setDayOfWeek(DayOfWeek.MONDAY);
        existing.setStartTime(LocalTime.of(9, 30));
        existing.setEndTime(LocalTime.of(10, 30));

        when(fixture.timetables.findById(100L)).thenReturn(Optional.of(target));
        when(fixture.periods.findById(77L)).thenReturn(Optional.of(targetPeriod));
        when(fixture.programSubjects.findByProgramIdAndSemesterNumber(3L, 3))
                .thenReturn(List.of(fixture.mapping));
        when(fixture.facultySubjects.findByFacultyIdAndAcademicYearId(12L, 4L))
                .thenReturn(List.of(fixture.assignment));
        when(fixture.enrollments.countBySemesterIdAndStatus(5L, EnrollmentStatus.ENROLLED)).thenReturn(20L);
        when(fixture.availability.findByFacultyIdAndAcademicYearId(12L, 4L))
                .thenReturn(List.of(fixture.availabilitySlot));
        when(fixture.entries.findAll()).thenReturn(List.of(existing));
        when(fixture.entries.findByTimetableIdOrderByDayOfWeekAscStartTimeAsc(100L)).thenReturn(List.of());
        Classroom room2 = new Classroom();
        room2.setId(51L);
        room2.setRoomNumber("Room 102");
        room2.setCapacity(30);
        room2.setAvailable(true);
        when(fixture.classrooms.findById(51L)).thenReturn(Optional.of(room2));

        var result = fixture.service.checkConflict(new TimetableConflictRequest(100L,
                new TimetableEntryRequest(9L, 12L, 51L, 77L, TimetableSlotType.LECTURE)));

        org.junit.jupiter.api.Assertions.assertTrue(result.hasConflict());
        org.junit.jupiter.api.Assertions.assertTrue(result.conflicts().stream()
                .anyMatch(message -> message.contains("Faculty is already booked")));
    }

    private static class Fixture {
        private final TimetableRepository timetables = mock(TimetableRepository.class);
        private final TimetableEntryRepository entries = mock(TimetableEntryRepository.class);
        private final TimetablePeriodRepository periods = mock(TimetablePeriodRepository.class);
        private final AcademicProgramRepository programs = mock(AcademicProgramRepository.class);
        private final SemesterRepository semesters = mock(SemesterRepository.class);
        private final AcademicYearRepository years = mock(AcademicYearRepository.class);
        private final SubjectRepository subjects = mock(SubjectRepository.class);
        private final ProgramSubjectRepository programSubjects = mock(ProgramSubjectRepository.class);
        private final FacultyRepository facultyRepository = mock(FacultyRepository.class);
        private final FacultySubjectRepository facultySubjects = mock(FacultySubjectRepository.class);
        private final FacultyAvailabilityRepository availability = mock(FacultyAvailabilityRepository.class);
        private final ClassroomRepository classrooms = mock(ClassroomRepository.class);
        private final StudentEnrollmentRepository enrollments = mock(StudentEnrollmentRepository.class);
        private final StudentRepository students = mock(StudentRepository.class);
        private final UserRepository users = mock(UserRepository.class);
        private final CurrentUserService currentUser = mock(CurrentUserService.class);
        private final List<TimetablePeriod> savedPeriods = new ArrayList<>();
        private final List<TimetableEntry> savedEntries = new ArrayList<>();
        private final AcademicProgram program;
        private final Semester semester;
        private final AcademicYear year;
        private final Subject subject;
        private final Faculty faculty;
        private final Classroom room;
        private final ProgramSubject mapping;
        private final FacultySubject assignment;
        private final FacultyAvailability availabilitySlot;
        private final User actor;
        private final TimetableService service;

        private Fixture() {
            Department department = new Department();
            department.setId(2L);
            department.setName("Computing");
            program = new AcademicProgram();
            program.setId(3L);
            program.setName("Computer Science");
            program.setDepartment(department);
            year = new AcademicYear();
            year.setId(4L);
            year.setYearCode("2026-27");
            semester = new Semester();
            semester.setId(5L);
            semester.setProgram(program);
            semester.setAcademicYear(year);
            semester.setSemesterNumber(3);
            semester.setStartDate(LocalDate.of(2026, 9, 1));
            semester.setEndDate(LocalDate.of(2027, 1, 31));
            subject = new Subject();
            subject.setId(9L);
            subject.setCode("CS301");
            subject.setName("Algorithms");
            subject.setDepartment(department);
            User facultyUser = User.builder().id(13L).fullName("Assigned Faculty").email("faculty@example.test")
                    .passwordHash("not-used").role(Role.builder().name(RoleName.FACULTY).build()).build();
            faculty = new Faculty();
            faculty.setId(12L);
            faculty.setUser(facultyUser);
            faculty.setDepartment(department);
            room = new Classroom();
            room.setId(50L);
            room.setRoomNumber("Room 101");
            room.setCapacity(30);
            room.setAvailable(true);
            mapping = new ProgramSubject();
            mapping.setProgram(program);
            mapping.setSubject(subject);
            mapping.setSemesterNumber(3);
            assignment = new FacultySubject();
            assignment.setFaculty(faculty);
            assignment.setSubject(subject);
            assignment.setAcademicYear(year);
            assignment.setSemester(semester);
            availabilitySlot = new FacultyAvailability();
            availabilitySlot.setFaculty(faculty);
            availabilitySlot.setAcademicYear(year);
            availabilitySlot.setDayOfWeek(DayOfWeek.MONDAY);
            availabilitySlot.setStartTime(LocalTime.of(8, 0));
            availabilitySlot.setEndTime(LocalTime.of(12, 0));
            availabilitySlot.setAvailable(true);
            actor = User.builder().id(1L).fullName("Administrator").email("admin@example.test")
                    .passwordHash("not-used").role(Role.builder().name(RoleName.SUPER_ADMIN).build()).build();
            when(currentUser.isAdmin()).thenReturn(true);
            when(currentUser.getCurrentUser()).thenReturn(new CustomUserDetails(actor));
            when(semesters.findByIdForUpdate(5L)).thenReturn(Optional.of(semester));
            when(programs.findById(3L)).thenReturn(Optional.of(program));
            when(years.findById(4L)).thenReturn(Optional.of(year));
            when(users.findById(1L)).thenReturn(Optional.of(actor));
            when(timetables.save(any(Timetable.class))).thenAnswer(invocation -> {
                Timetable timetable = invocation.getArgument(0);
                if (timetable.getId() == null) timetable.setId(100L);
                return timetable;
            });
            when(periods.saveAll(anyList())).thenAnswer(invocation -> {
                Iterable<TimetablePeriod> submitted = invocation.getArgument(0);
                for (TimetablePeriod period : submitted) {
                    if (period.getId() == null) period.setId(77L + savedPeriods.size());
                    savedPeriods.add(period);
                }
                return savedPeriods;
            });
            when(periods.findByTimetableIdOrderByDayOfWeekAscPeriodNumberAsc(anyLong()))
                    .thenAnswer(invocation -> savedPeriods);
            when(entries.findByTimetableIdOrderByDayOfWeekAscStartTimeAsc(anyLong()))
                    .thenAnswer(invocation -> savedEntries);
            when(entries.save(any(TimetableEntry.class))).thenAnswer(invocation -> {
                TimetableEntry entry = invocation.getArgument(0);
                entry.setId((long) savedEntries.size() + 1);
                savedEntries.add(entry);
                return entry;
            });
            when(facultyRepository.findById(12L)).thenReturn(Optional.of(faculty));
            when(facultyRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(faculty));
            when(subjects.findById(9L)).thenReturn(Optional.of(subject));
            when(classrooms.findByAvailableTrueOrderByCapacityAsc()).thenReturn(List.of(room));
            when(classrooms.findById(50L)).thenReturn(Optional.of(room));
            when(classrooms.findByIdForUpdate(50L)).thenReturn(Optional.of(room));
            when(enrollments.countBySemesterIdAndStatus(5L, EnrollmentStatus.ENROLLED)).thenReturn(20L);
            when(programSubjects.findByProgramIdAndSemesterNumber(3L, 3)).thenReturn(List.of(mapping));
            when(facultySubjects.findByFacultyIdAndAcademicYearId(12L, 4L)).thenReturn(List.of(assignment));
            when(availability.findByFacultyIdAndAcademicYearId(12L, 4L)).thenReturn(List.of(availabilitySlot));
            service = new TimetableService(timetables, entries, periods, programs, semesters, years, subjects,
                    programSubjects, facultyRepository, facultySubjects, availability, classrooms, enrollments,
                    students, users, currentUser, Clock.fixed(Instant.parse("2026-09-01T00:00:00Z"), ZoneOffset.UTC), 20);
        }

        private void configureGeneration() {
            when(timetables.findByProgramIdAndSemesterIdOrderByVersionNumberDesc(3L, 5L)).thenReturn(List.of());
        }

        private Timetable targetTimetable(Long id) {
            Timetable timetable = new Timetable();
            timetable.setId(id);
            timetable.setProgram(program);
            timetable.setSemester(semester);
            timetable.setAcademicYear(year);
            timetable.setStatus(TimetableStatus.DRAFT);
            timetable.setEffectiveFrom(LocalDate.of(2026, 9, 1));
            timetable.setEffectiveTo(LocalDate.of(2027, 1, 31));
            return timetable;
        }

        private TimetablePeriod period(Timetable timetable, Long id, LocalTime start, LocalTime end) {
            TimetablePeriod period = new TimetablePeriod();
            period.setId(id);
            period.setTimetable(timetable);
            period.setDayOfWeek(DayOfWeek.MONDAY);
            period.setPeriodNumber(1);
            period.setLabel("Period 1");
            period.setStartTime(start);
            period.setEndTime(end);
            period.setSlotType(TimetableSlotType.LECTURE);
            return period;
        }
    }
}
