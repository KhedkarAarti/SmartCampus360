package com.smartcampus.backend.timetable.service;

import com.smartcampus.backend.academic.entity.*;
import com.smartcampus.backend.academic.repository.*;
import com.smartcampus.backend.classroom.entity.Classroom;
import com.smartcampus.backend.classroom.repository.ClassroomRepository;
import com.smartcampus.backend.common.exception.ConflictException;
import com.smartcampus.backend.common.exception.ForbiddenOperationException;
import com.smartcampus.backend.common.exception.ResourceNotFoundException;
import com.smartcampus.backend.faculty.entity.*;
import com.smartcampus.backend.faculty.repository.*;
import com.smartcampus.backend.security.CurrentUserService;
import com.smartcampus.backend.student.entity.EnrollmentStatus;
import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.student.repository.StudentEnrollmentRepository;
import com.smartcampus.backend.student.repository.StudentRepository;
import com.smartcampus.backend.timetable.dto.*;
import com.smartcampus.backend.timetable.entity.*;
import com.smartcampus.backend.timetable.repository.*;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class TimetableService {
    private static final int MAX_GENERATED_LECTURES = 200;
    private final TimetableRepository timetables;
    private final TimetableEntryRepository entries;
    private final TimetablePeriodRepository periods;
    private final AcademicProgramRepository programs;
    private final SemesterRepository semesters;
    private final AcademicYearRepository years;
    private final SubjectRepository subjects;
    private final ProgramSubjectRepository programSubjects;
    private final FacultyRepository facultyRepository;
    private final FacultySubjectRepository facultySubjects;
    private final FacultyAvailabilityRepository availabilityRepository;
    private final ClassroomRepository classrooms;
    private final StudentEnrollmentRepository enrollments;
    private final StudentRepository students;
    private final UserRepository users;
    private final CurrentUserService currentUser;
    private final Clock clock;
    private final int defaultMaxLecturesPerFaculty;

    public TimetableService(
            TimetableRepository timetables,
            TimetableEntryRepository entries,
            TimetablePeriodRepository periods,
            AcademicProgramRepository programs,
            SemesterRepository semesters,
            AcademicYearRepository years,
            SubjectRepository subjects,
            ProgramSubjectRepository programSubjects,
            FacultyRepository facultyRepository,
            FacultySubjectRepository facultySubjects,
            FacultyAvailabilityRepository availabilityRepository,
            ClassroomRepository classrooms,
            StudentEnrollmentRepository enrollments,
            StudentRepository students,
            UserRepository users,
            CurrentUserService currentUser,
            Clock clock,
            @Value("${app.timetable.default-max-weekly-lectures:20}") int defaultMaxLecturesPerFaculty
    ) {
        this.timetables = timetables;
        this.entries = entries;
        this.periods = periods;
        this.programs = programs;
        this.semesters = semesters;
        this.years = years;
        this.subjects = subjects;
        this.programSubjects = programSubjects;
        this.facultyRepository = facultyRepository;
        this.facultySubjects = facultySubjects;
        this.availabilityRepository = availabilityRepository;
        this.classrooms = classrooms;
        this.enrollments = enrollments;
        this.students = students;
        this.users = users;
        this.currentUser = currentUser;
        this.clock = clock;
        this.defaultMaxLecturesPerFaculty = defaultMaxLecturesPerFaculty;
        if (defaultMaxLecturesPerFaculty < 1) {
            throw new IllegalArgumentException("The default faculty workload must be positive.");
        }
    }

    @Transactional
    public TimetableResponse create(TimetableCreateRequest request) {
        requireManagementRole();
        Timetable timetable = createDraft(request.programId(), request.semesterId(), request.academicYearId(),
                request.title(), request.effectiveFrom(), request.effectiveTo(), request.periods());
        return toResponse(timetable, null);
    }

    @Transactional
    public TimetableResponse generate(TimetableGenerationRequest request) {
        requireManagementRole();
        Timetable timetable = createDraft(request.programId(), request.semesterId(), request.academicYearId(),
                request.title(), request.effectiveFrom(), request.effectiveTo(), request.periods());
        List<TimetablePeriod> lecturePeriods = periods.findByTimetableIdOrderByDayOfWeekAscPeriodNumberAsc(timetable.getId())
                .stream().filter(p -> p.getSlotType() != TimetableSlotType.BREAK)
                .sorted(periodOrder()).toList();
        List<GenerationTask> tasks = new ArrayList<>();
        for (SubjectLectureRequirement requirement : request.subjects()) {
            Subject subject = requireSubject(requirement.subjectId());
            Faculty faculty = requireFaculty(requirement.facultyId());
            validateSubjectAllocation(timetable, subject, faculty);
            for (int i = 0; i < requirement.lecturesPerWeek(); i++) {
                tasks.add(new GenerationTask(subject, faculty, requirement.preferredClassroomId()));
            }
        }
        if (tasks.isEmpty() || tasks.size() > MAX_GENERATED_LECTURES) {
            throw new IllegalArgumentException("Generated timetable must contain between 1 and "
                    + MAX_GENERATED_LECTURES + " weekly lectures.");
        }
        if (tasks.size() > lecturePeriods.size()) {
            throw new ConflictException("There are fewer lecture periods than required subject lectures.");
        }

        long classSize = enrollments.countBySemesterIdAndStatus(
                timetable.getSemester().getId(), EnrollmentStatus.ENROLLED);
        List<Classroom> availableRooms = classrooms.findByAvailableTrueOrderByCapacityAsc().stream()
                .filter(c -> c.getCapacity() >= classSize).toList();
        if (availableRooms.isEmpty()) {
            throw new ConflictException("No available classroom has capacity for the enrolled class.");
        }
        Map<Long, List<FacultyAvailability>> facultyAvailability = new HashMap<>();
        for (GenerationTask task : tasks) {
            facultyAvailability.computeIfAbsent(task.faculty().getId(), id ->
                    availabilityRepository.findByFacultyIdAndAcademicYearId(id, timetable.getAcademicYear().getId()));
        }
        tasks.stream().map(task -> task.faculty().getId()).distinct().sorted().forEach(this::lockFaculty);
        availableRooms.stream().map(Classroom::getId).sorted().forEach(this::lockClassroom);
        List<TimetableEntry> existingEntries = entries.findAll();
        int maxFacultyLoad = request.maxLecturesPerFacultyPerWeek() == null
                ? defaultMaxLecturesPerFaculty : request.maxLecturesPerFacultyPerWeek();
        if (maxFacultyLoad < 1 || maxFacultyLoad > 60) {
            throw new IllegalArgumentException("Maximum weekly faculty workload must be between 1 and 60.");
        }
        Map<Long, Integer> existingFacultyLoad = currentFacultyLoads(existingEntries, timetable);
        tasks.sort(Comparator.comparingInt((GenerationTask task) ->
                        availableSlotCount(task.faculty(), lecturePeriods, facultyAvailability))
                .thenComparing((GenerationTask task) -> task.preferredClassroomId() == null ? 1 : 0));
        List<PlannedEntry> planned = new ArrayList<>();
        if (!assignTasks(0, tasks, lecturePeriods, availableRooms, facultyAvailability, existingEntries,
                existingFacultyLoad, maxFacultyLoad, timetable, planned)) {
            throw new ConflictException("No valid timetable can be generated with the supplied availability, workload, room, and period constraints.");
        }
        for (PlannedEntry placement : planned) {
            saveEntry(timetable, placement.subject(), placement.faculty(), placement.classroom(),
                    placement.period(), placement.period().getSlotType());
        }
        return toResponse(timetable, null);
    }

    @Transactional(readOnly = true)
    public List<TimetableResponse> list(Long programId, Long semesterId) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.LIBRARIAN || role == RoleName.ACCOUNTANT || role == RoleName.PLACEMENT_OFFICER) {
            throw new ForbiddenOperationException("You do not have permission to view timetables.");
        }
        Long ownFacultyId = role == RoleName.FACULTY
                ? facultyRepository.findByUserId(currentUser.getCurrentUser().getId())
                    .orElseThrow(() -> new ForbiddenOperationException("Faculty profile is not configured.")).getId()
                : null;
        Long ownSemesterId = role == RoleName.STUDENT ? requireStudentSemester().getId() : null;
        return timetables.findAll().stream()
                .filter(t -> programId == null || t.getProgram().getId().equals(programId))
                .filter(t -> semesterId == null || t.getSemester().getId().equals(semesterId))
                .filter(t -> ownSemesterId == null || t.getSemester().getId().equals(ownSemesterId))
                .filter(t -> canRead(t))
                .filter(t -> ownFacultyId == null || hasFacultyEntry(t, ownFacultyId))
                .sorted(Comparator.comparing((Timetable t) -> t.getSemester().getStartDate()).reversed()
                        .thenComparing(Timetable::getVersionNumber, Comparator.reverseOrder()))
                .map(t -> toResponse(t, ownFacultyId))
                .toList();
    }

    @Transactional(readOnly = true)
    public TimetableResponse get(Long id) {
        Timetable timetable = requireTimetable(id);
        assertReadAccess(timetable);
        Long facultyId = currentUser.getCurrentUser().getRoleName() == RoleName.FACULTY
                ? facultyRepository.findByUserId(currentUser.getCurrentUser().getId())
                    .orElseThrow(() -> new ForbiddenOperationException("Faculty profile is not configured.")).getId()
                : null;
        return toResponse(timetable, facultyId);
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryResponse> listEntries(Long timetableId) {
        Timetable timetable = requireTimetable(timetableId);
        assertReadAccess(timetable);
        Long facultyId = currentUser.getCurrentUser().getRoleName() == RoleName.FACULTY
                ? facultyRepository.findByUserId(currentUser.getCurrentUser().getId())
                    .orElseThrow(() -> new ForbiddenOperationException("Faculty profile is not configured.")).getId()
                : null;
        return entries.findByTimetableIdOrderByDayOfWeekAscStartTimeAsc(timetableId).stream()
                .filter(e -> facultyId == null || e.getFaculty().getId().equals(facultyId))
                .map(this::toEntryResponse).toList();
    }

    @Transactional
    public TimetableResponse updatePeriods(Long timetableId, List<TimetablePeriodRequest> requestedPeriods) {
        Timetable timetable = requireTimetableForUpdate(timetableId);
        assertManagementAccess(timetable);
        requireDraft(timetable);
        if (!entries.findByTimetableIdOrderByDayOfWeekAscStartTimeAsc(timetableId).isEmpty()) {
            throw new ConflictException("Timetable periods cannot be changed after entries have been added.");
        }
        validatePeriods(requestedPeriods);
        periods.deleteByTimetableId(timetableId);
        savePeriods(timetable, requestedPeriods);
        return toResponse(timetable, null);
    }

    @Transactional
    public TimetableEntryResponse addEntry(Long timetableId, TimetableEntryRequest request) {
        Timetable timetable = requireTimetableForUpdate(timetableId);
        assertManagementAccess(timetable);
        requireDraft(timetable);
        TimetablePeriod period = requirePeriod(timetable, request.periodId());
        Faculty faculty = lockFaculty(request.facultyId());
        Classroom classroom = lockClassroom(request.classroomId());
        Subject subject = requireSubject(request.subjectId());
        validateEntry(timetable, subject, faculty, classroom, period, request.slotType());
        List<String> conflicts = findConflicts(timetable, subject, faculty, classroom, period, null);
        if (!conflicts.isEmpty()) throw new ConflictException(String.join(" ", conflicts));
        return toEntryResponse(saveEntry(timetable, subject, faculty, classroom, period, request.slotType()));
    }

    @Transactional
    public TimetableEntryResponse updateEntry(Long timetableId, Long entryId, TimetableEntryRequest request) {
        Timetable timetable = requireTimetableForUpdate(timetableId);
        assertManagementAccess(timetable);
        requireDraft(timetable);
        TimetableEntry existing = entries.findById(entryId)
                .filter(e -> e.getTimetable().getId().equals(timetableId))
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found."));
        TimetablePeriod period = requirePeriod(timetable, request.periodId());
        Faculty faculty = lockFaculty(request.facultyId());
        Classroom classroom = lockClassroom(request.classroomId());
        Subject subject = requireSubject(request.subjectId());
        validateEntry(timetable, subject, faculty, classroom, period, request.slotType());
        List<String> conflicts = findConflicts(timetable, subject, faculty, classroom, period, entryId);
        if (!conflicts.isEmpty()) throw new ConflictException(String.join(" ", conflicts));
        existing.setSubject(subject);
        existing.setFaculty(faculty);
        existing.setClassroom(classroom);
        existing.setDayOfWeek(period.getDayOfWeek());
        existing.setStartTime(period.getStartTime());
        existing.setEndTime(period.getEndTime());
        existing.setSlotType(request.slotType());
        return toEntryResponse(entries.save(existing));
    }

    @Transactional
    public void deleteEntry(Long timetableId, Long entryId) {
        Timetable timetable = requireTimetableForUpdate(timetableId);
        assertManagementAccess(timetable);
        requireDraft(timetable);
        TimetableEntry entry = entries.findById(entryId)
                .filter(e -> e.getTimetable().getId().equals(timetableId))
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found."));
        entries.delete(entry);
    }

    @Transactional(readOnly = true)
    public TimetableConflictResponse checkConflict(TimetableConflictRequest request) {
        Timetable timetable = requireTimetable(request.timetableId());
        assertManagementAccess(timetable);
        TimetableEntryRequest entryRequest = request.entry();
        TimetablePeriod period = requirePeriod(timetable, entryRequest.periodId());
        Subject subject = requireSubject(entryRequest.subjectId());
        Faculty faculty = requireFaculty(entryRequest.facultyId());
        Classroom classroom = classrooms.findById(entryRequest.classroomId())
                .orElseThrow(() -> new ResourceNotFoundException("Classroom not found."));
        validateEntry(timetable, subject, faculty, classroom, period, entryRequest.slotType());
        List<String> conflicts = findConflicts(timetable, subject, faculty, classroom, period, null);
        return new TimetableConflictResponse(!conflicts.isEmpty(), conflicts);
    }

    @Transactional
    public TimetableResponse approve(Long timetableId) {
        Timetable timetable = requireTimetableForUpdate(timetableId);
        assertManagementAccess(timetable);
        requireDraft(timetable);
        List<TimetableEntry> schedule = entries.findByTimetableIdOrderByDayOfWeekAscStartTimeAsc(timetableId);
        if (schedule.isEmpty()) throw new ConflictException("An empty timetable cannot be approved.");
        schedule.stream().map(entry -> entry.getFaculty().getId()).distinct().sorted().forEach(this::lockFaculty);
        schedule.stream().map(entry -> entry.getClassroom().getId()).distinct().sorted().forEach(this::lockClassroom);
        for (TimetableEntry entry : schedule) {
            TimetablePeriod period = periods.findByTimetableIdOrderByDayOfWeekAscPeriodNumberAsc(timetableId).stream()
                    .filter(p -> p.getDayOfWeek() == entry.getDayOfWeek()
                            && p.getStartTime().equals(entry.getStartTime())
                            && p.getEndTime().equals(entry.getEndTime()))
                    .findFirst().orElseThrow(() -> new ConflictException("Timetable entry has no configured period."));
            validateEntry(timetable, entry.getSubject(), entry.getFaculty(), entry.getClassroom(),
                    period, entry.getSlotType());
            List<String> conflicts = findConflicts(timetable, entry.getSubject(), entry.getFaculty(),
                    entry.getClassroom(), period, entry.getId());
            if (!conflicts.isEmpty()) throw new ConflictException(String.join(" ", conflicts));
        }
        for (Timetable other : timetables.findByProgramIdAndSemesterIdOrderByVersionNumberDesc(
                timetable.getProgram().getId(), timetable.getSemester().getId())) {
            if (!other.getId().equals(timetableId) && other.getStatus() == TimetableStatus.PUBLISHED) {
                other.setStatus(TimetableStatus.ARCHIVED);
                timetables.save(other);
            }
        }
        timetable.setStatus(TimetableStatus.PUBLISHED);
        timetable.setPublishedAt(clock.instant());
        return toResponse(timetables.save(timetable), null);
    }

    @Transactional(readOnly = true)
    public List<TimetableResponse> byFaculty(Long facultyId) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.FACULTY) {
            Long ownId = facultyRepository.findByUserId(currentUser.getCurrentUser().getId())
                    .orElseThrow(() -> new ForbiddenOperationException("Faculty profile is not configured.")).getId();
            if (!ownId.equals(facultyId)) throw new ForbiddenOperationException("Faculty can only view their own timetable.");
        } else if (role == RoleName.HOD) {
            Faculty faculty = requireFaculty(facultyId);
            currentUser.assertHodDepartmentAccess(faculty.getDepartment().getId());
        } else if (role != RoleName.SUPER_ADMIN && role != RoleName.COLLEGE_ADMIN) {
            throw new ForbiddenOperationException("You do not have permission to view faculty timetables.");
        }
        return timetables.findByStatus(TimetableStatus.PUBLISHED).stream()
                .filter(t -> hasFacultyEntry(t, facultyId))
                .map(t -> toResponse(t, facultyId)).toList();
    }

    @Transactional(readOnly = true)
    public List<TimetableResponse> byClassroom(Long classroomId) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role != RoleName.SUPER_ADMIN && role != RoleName.COLLEGE_ADMIN && role != RoleName.HOD) {
            throw new ForbiddenOperationException("Only administrators and HODs can view classroom timetables.");
        }
        classrooms.findById(classroomId).orElseThrow(() -> new ResourceNotFoundException("Classroom not found."));
        Long hodDepartmentId = role == RoleName.HOD ? currentUser.requireHodDepartmentId() : null;
        return timetables.findByStatus(TimetableStatus.PUBLISHED).stream()
                .filter(t -> hodDepartmentId == null
                        || t.getProgram().getDepartment().getId().equals(hodDepartmentId))
                .filter(t -> entries.findByClassroomId(classroomId).stream()
                        .anyMatch(e -> e.getTimetable().getId().equals(t.getId())))
                .map(t -> new TimetableResponse(t.getId(), t.getProgram().getId(), t.getProgram().getName(),
                        t.getSemester().getId(), t.getSemester().getSemesterNumber(),
                        t.getAcademicYear().getId(), t.getAcademicYear().getYearCode(), t.getTitle(),
                        t.getVersionNumber(), t.getStatus(), t.getEffectiveFrom(), t.getEffectiveTo(),
                        periodResponses(t), entries.findByTimetableIdOrderByDayOfWeekAscStartTimeAsc(t.getId()).stream()
                        .filter(e -> e.getClassroom().getId().equals(classroomId))
                        .map(this::toEntryResponse).toList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TimetableResponse> myTimetable() {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.STUDENT) {
            Semester semester = requireStudentSemester();
            return timetables.findBySemesterIdAndStatus(semester.getId(), TimetableStatus.PUBLISHED).stream()
                    .map(t -> toResponse(t, null)).toList();
        }
        if (role == RoleName.FACULTY) {
            Long facultyId = facultyRepository.findByUserId(currentUser.getCurrentUser().getId())
                    .orElseThrow(() -> new ForbiddenOperationException("Faculty profile is not configured.")).getId();
            return byFaculty(facultyId);
        }
        throw new ForbiddenOperationException("This endpoint is only for student and faculty accounts.");
    }

    private Timetable createDraft(Long programId, Long semesterId, Long academicYearId, String title,
                                  LocalDate effectiveFrom, LocalDate effectiveTo,
                                  List<TimetablePeriodRequest> requestedPeriods) {
        Semester semester = semesters.findByIdForUpdate(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));
        AcademicProgram program = programs.findById(programId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic program not found."));
        AcademicYear year = years.findById(academicYearId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found."));
        if (!semester.getProgram().getId().equals(programId)
                || !semester.getAcademicYear().getId().equals(academicYearId)) {
            throw new IllegalArgumentException("Program, semester, and academic year do not form a valid class scope.");
        }
        if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom)) {
            throw new IllegalArgumentException("Timetable end date must be on or after its effective start date.");
        }
        if (effectiveFrom.isBefore(semester.getStartDate())
                || effectiveFrom.isAfter(semester.getEndDate())
                || (effectiveTo != null && effectiveTo.isAfter(semester.getEndDate()))) {
            throw new IllegalArgumentException("Timetable effective dates must fall within the selected semester.");
        }
        currentUser.assertHodDepartmentAccess(program.getDepartment().getId());
        validatePeriods(requestedPeriods);
        List<Timetable> previous = timetables.findByProgramIdAndSemesterIdOrderByVersionNumberDesc(programId, semesterId);
        int nextVersion = previous.isEmpty() ? 1 : previous.get(0).getVersionNumber() + 1;
        Timetable timetable = new Timetable();
        timetable.setProgram(program);
        timetable.setSemester(semester);
        timetable.setAcademicYear(year);
        timetable.setTitle(title.trim());
        timetable.setVersionNumber(nextVersion);
        timetable.setStatus(TimetableStatus.DRAFT);
        timetable.setEffectiveFrom(effectiveFrom);
        timetable.setEffectiveTo(effectiveTo);
        timetable.setCreatedByUser(users.findById(currentUser.getCurrentUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found.")));
        timetable = timetables.save(timetable);
        savePeriods(timetable, requestedPeriods);
        return timetable;
    }

    private void savePeriods(Timetable timetable, List<TimetablePeriodRequest> requests) {
        List<TimetablePeriod> values = requests.stream().map(request -> {
            TimetablePeriod period = new TimetablePeriod();
            period.setTimetable(timetable);
            period.setDayOfWeek(request.dayOfWeek());
            period.setPeriodNumber(request.periodNumber());
            period.setLabel(request.label().trim());
            period.setStartTime(request.startTime());
            period.setEndTime(request.endTime());
            period.setSlotType(request.slotType());
            return period;
        }).toList();
        periods.saveAll(values);
    }

    private void validatePeriods(List<TimetablePeriodRequest> requestedPeriods) {
        if (requestedPeriods == null || requestedPeriods.isEmpty()) {
            throw new IllegalArgumentException("At least one timetable period or break is required.");
        }
        Set<String> periodKeys = new HashSet<>();
        Map<DayOfWeek, List<TimetablePeriodRequest>> byDay = new HashMap<>();
        for (TimetablePeriodRequest period : requestedPeriods) {
            if (!period.endTime().isAfter(period.startTime())) {
                throw new IllegalArgumentException("Every timetable period must end after it starts.");
            }
            String key = period.dayOfWeek() + ":" + period.periodNumber();
            if (!periodKeys.add(key)) throw new ConflictException("Period numbers must be unique for each working day.");
            byDay.computeIfAbsent(period.dayOfWeek(), ignored -> new ArrayList<>()).add(period);
        }
        for (List<TimetablePeriodRequest> dayPeriods : byDay.values()) {
            dayPeriods.sort(Comparator.comparing(TimetablePeriodRequest::startTime));
            for (int i = 1; i < dayPeriods.size(); i++) {
                if (dayPeriods.get(i).startTime().isBefore(dayPeriods.get(i - 1).endTime())) {
                    throw new ConflictException("Timetable periods and breaks cannot overlap.");
                }
            }
        }
    }

    private boolean assignTasks(int index, List<GenerationTask> tasks, List<TimetablePeriod> lecturePeriods,
                                List<Classroom> rooms, Map<Long, List<FacultyAvailability>> availability,
                                List<TimetableEntry> existingEntries, Map<Long, Integer> existingFacultyLoad,
                                int maxFacultyLoad, Timetable timetable, List<PlannedEntry> planned) {
        if (index == tasks.size()) return true;
        GenerationTask task = tasks.get(index);
        for (TimetablePeriod period : lecturePeriods) {
            if (!isFacultyAvailable(task.faculty(), period, availability)) continue;
            int currentLoad = existingFacultyLoad.getOrDefault(task.faculty().getId(), 0)
                    + (int) planned.stream().filter(p -> p.faculty().getId().equals(task.faculty().getId())).count();
            if (currentLoad >= maxFacultyLoad) continue;
            List<Classroom> orderedRooms = new ArrayList<>(rooms);
            if (task.preferredClassroomId() != null) {
                orderedRooms.sort(Comparator.comparing((Classroom c) ->
                        !c.getId().equals(task.preferredClassroomId())).thenComparing(Classroom::getCapacity));
            }
            for (Classroom room : orderedRooms) {
                if (hasLocalConflict(period, task.faculty(), room, planned)) continue;
                if (hasExistingConflict(timetable, task.faculty().getId(), room.getId(), period, existingEntries)) continue;
                planned.add(new PlannedEntry(task.subject(), task.faculty(), room, period));
                if (assignTasks(index + 1, tasks, lecturePeriods, rooms, availability, existingEntries,
                        existingFacultyLoad, maxFacultyLoad, timetable, planned)) return true;
                planned.remove(planned.size() - 1);
            }
        }
        return false;
    }

    private boolean hasLocalConflict(TimetablePeriod period, Faculty faculty, Classroom room,
                                     List<PlannedEntry> planned) {
        return planned.stream().anyMatch(existing -> sameDayOverlap(period, existing.period())
                && (existing.faculty().getId().equals(faculty.getId())
                    || existing.classroom().getId().equals(room.getId())));
    }

    private boolean hasExistingConflict(Timetable target, Long facultyId, Long classroomId,
                                        TimetablePeriod period, List<TimetableEntry> existingEntries) {
        return existingEntries.stream().anyMatch(existing -> {
            Timetable other = existing.getTimetable();
            if (other.getStatus() == TimetableStatus.ARCHIVED || sameClass(target, other)
                    || !effectiveDatesOverlap(target, other)) return false;
            boolean resourceConflict = existing.getFaculty().getId().equals(facultyId)
                    || existing.getClassroom().getId().equals(classroomId);
            return resourceConflict && existing.getDayOfWeek() == period.getDayOfWeek()
                    && overlaps(existing.getStartTime(), existing.getEndTime(),
                    period.getStartTime(), period.getEndTime());
        });
    }

    private Map<Long, Integer> currentFacultyLoads(List<TimetableEntry> existingEntries, Timetable target) {
        Map<Long, Integer> result = new HashMap<>();
        for (TimetableEntry entry : existingEntries) {
            Timetable timetable = entry.getTimetable();
            if (timetable.getStatus() != TimetableStatus.ARCHIVED && !sameClass(target, timetable)
                    && effectiveDatesOverlap(target, timetable)) {
                result.merge(entry.getFaculty().getId(), 1, Integer::sum);
            }
        }
        return result;
    }

    private int availableSlotCount(Faculty faculty, List<TimetablePeriod> periods,
                                   Map<Long, List<FacultyAvailability>> availability) {
        return (int) periods.stream().filter(p -> isFacultyAvailable(faculty, p, availability)).count();
    }

    private boolean isFacultyAvailable(Faculty faculty, TimetablePeriod period,
                                       Map<Long, List<FacultyAvailability>> availability) {
        return availability.getOrDefault(faculty.getId(), List.of()).stream()
                .anyMatch(a -> a.isAvailable() && a.getDayOfWeek() == period.getDayOfWeek()
                        && !a.getStartTime().isAfter(period.getStartTime())
                        && !a.getEndTime().isBefore(period.getEndTime()));
    }

    private List<String> findConflicts(Timetable timetable, Subject subject, Faculty faculty,
                                       Classroom classroom, TimetablePeriod period, Long excludeEntryId) {
        List<String> conflicts = new ArrayList<>();
        for (TimetableEntry existing : entries.findAll()) {
            if (excludeEntryId != null && existing.getId().equals(excludeEntryId)) continue;
            Timetable other = existing.getTimetable();
            if (other.getStatus() == TimetableStatus.ARCHIVED || sameClass(timetable, other)
                    || !effectiveDatesOverlap(timetable, other)
                    || existing.getDayOfWeek() != period.getDayOfWeek()
                    || !overlaps(existing.getStartTime(), existing.getEndTime(),
                        period.getStartTime(), period.getEndTime())) continue;
            if (existing.getFaculty().getId().equals(faculty.getId())) {
                conflicts.add("Faculty is already booked at this time.");
            }
            if (existing.getClassroom().getId().equals(classroom.getId())) {
                conflicts.add("Classroom is already booked at this time.");
            }
        }
        List<TimetableEntry> withinClass = entries.findByTimetableIdOrderByDayOfWeekAscStartTimeAsc(timetable.getId());
        if (withinClass.stream().anyMatch(existing -> !existing.getId().equals(excludeEntryId)
                && existing.getDayOfWeek() == period.getDayOfWeek()
                && overlaps(existing.getStartTime(), existing.getEndTime(),
                    period.getStartTime(), period.getEndTime()))) {
            conflicts.add("The program and semester already have a class in this period.");
        }
        return conflicts.stream().distinct().toList();
    }

    private void validateEntry(Timetable timetable, Subject subject, Faculty faculty, Classroom classroom,
                               TimetablePeriod period, TimetableSlotType slotType) {
        if (period.getSlotType() == TimetableSlotType.BREAK || slotType == TimetableSlotType.BREAK
                || period.getSlotType() != slotType) {
            throw new IllegalArgumentException("A timetable entry must use a matching non-break lecture period.");
        }
        validateSubjectAllocation(timetable, subject, faculty);
        if (!classroom.isAvailable()) throw new ConflictException("Selected classroom is not available.");
        long classSize = enrollments.countBySemesterIdAndStatus(
                timetable.getSemester().getId(), EnrollmentStatus.ENROLLED);
        if (classroom.getCapacity() < classSize) {
            throw new IllegalArgumentException("Classroom capacity is below the enrolled class size.");
        }
        Map<Long, List<FacultyAvailability>> availability = Map.of(faculty.getId(),
                availabilityRepository.findByFacultyIdAndAcademicYearId(
                        faculty.getId(), timetable.getAcademicYear().getId()));
        if (!isFacultyAvailable(faculty, period, availability)) {
            throw new ConflictException("Faculty is not available for the selected period.");
        }
    }

    private void validateSubjectAllocation(Timetable timetable, Subject subject, Faculty faculty) {
        if (!subject.getDepartment().getId().equals(timetable.getProgram().getDepartment().getId())
                || !faculty.getDepartment().getId().equals(timetable.getProgram().getDepartment().getId())) {
            throw new IllegalArgumentException("Subject and faculty must belong to the program department.");
        }
        boolean inProgram = programSubjects.findByProgramIdAndSemesterNumber(
                        timetable.getProgram().getId(), timetable.getSemester().getSemesterNumber()).stream()
                .anyMatch(mapping -> mapping.getSubject().getId().equals(subject.getId()));
        if (!inProgram) throw new IllegalArgumentException("Subject is not mapped to this program semester.");
        boolean assigned = facultySubjects.findByFacultyIdAndAcademicYearId(
                        faculty.getId(), timetable.getAcademicYear().getId()).stream()
                .anyMatch(mapping -> mapping.getSubject().getId().equals(subject.getId())
                        && (mapping.getSemester() == null
                            || mapping.getSemester().getId().equals(timetable.getSemester().getId())));
        if (!assigned) throw new IllegalArgumentException("Faculty is not assigned to this subject and semester.");
    }

    private TimetableEntry saveEntry(Timetable timetable, Subject subject, Faculty faculty, Classroom classroom,
                                     TimetablePeriod period, TimetableSlotType slotType) {
        TimetableEntry entry = new TimetableEntry();
        entry.setTimetable(timetable);
        entry.setSubject(subject);
        entry.setFaculty(faculty);
        entry.setClassroom(classroom);
        entry.setDayOfWeek(period.getDayOfWeek());
        entry.setStartTime(period.getStartTime());
        entry.setEndTime(period.getEndTime());
        entry.setSlotType(slotType);
        return entries.save(entry);
    }

    private TimetablePeriod requirePeriod(Timetable timetable, Long periodId) {
        TimetablePeriod period = periods.findById(periodId)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable period not found."));
        if (!period.getTimetable().getId().equals(timetable.getId())) {
            throw new IllegalArgumentException("Selected period does not belong to this timetable.");
        }
        return period;
    }

    private Timetable requireTimetable(Long id) {
        return timetables.findById(id).orElseThrow(() -> new ResourceNotFoundException("Timetable not found."));
    }

    private Timetable requireTimetableForUpdate(Long id) {
        return timetables.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable not found."));
    }

    private Faculty lockFaculty(Long id) {
        return facultyRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found."));
    }

    private Classroom lockClassroom(Long id) {
        return classrooms.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Classroom not found."));
    }

    private Subject requireSubject(Long id) {
        return subjects.findById(id).orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
    }

    private Faculty requireFaculty(Long id) {
        return facultyRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Faculty not found."));
    }

    private Semester requireStudentSemester() {
        Student student = students.findByUserId(currentUser.getCurrentUser().getId())
                .orElseThrow(() -> new ForbiddenOperationException("Student profile is not configured."));
        if (student.getCurrentSemester() == null) {
            throw new ResourceNotFoundException("Student is not assigned to a current semester.");
        }
        return student.getCurrentSemester();
    }

    private void requireManagementRole() {
        if (!currentUser.isAdmin() && !currentUser.isHod()) {
            throw new ForbiddenOperationException("Only administrators and HODs can manage timetables.");
        }
    }

    private void assertManagementAccess(Timetable timetable) {
        requireManagementRole();
        currentUser.assertHodDepartmentAccess(timetable.getProgram().getDepartment().getId());
    }

    private void assertReadAccess(Timetable timetable) {
        RoleName role = currentUser.getCurrentUser().getRoleName();
        if (role == RoleName.SUPER_ADMIN || role == RoleName.COLLEGE_ADMIN) return;
        if (role == RoleName.HOD) {
            currentUser.assertHodDepartmentAccess(timetable.getProgram().getDepartment().getId());
            return;
        }
        if (role == RoleName.STUDENT) {
            if (timetable.getStatus() == TimetableStatus.PUBLISHED
                    && timetable.getSemester().getId().equals(requireStudentSemester().getId())) return;
        } else if (role == RoleName.FACULTY && hasFacultyEntry(timetable,
                facultyRepository.findByUserId(currentUser.getCurrentUser().getId())
                        .map(Faculty::getId).orElse(-1L))) {
            return;
        }
        throw new ForbiddenOperationException("You do not have permission to view this timetable.");
    }

    private boolean canRead(Timetable timetable) {
        try {
            assertReadAccess(timetable);
            return true;
        } catch (ForbiddenOperationException ex) {
            return false;
        }
    }

    private void requireDraft(Timetable timetable) {
        if (timetable.getStatus() != TimetableStatus.DRAFT) {
            throw new ConflictException("Only draft timetables can be modified.");
        }
    }

    private boolean hasFacultyEntry(Timetable timetable, Long facultyId) {
        return entries.findByTimetableIdOrderByDayOfWeekAscStartTimeAsc(timetable.getId()).stream()
                .anyMatch(entry -> entry.getFaculty().getId().equals(facultyId));
    }

    private boolean sameClass(Timetable a, Timetable b) {
        return a.getProgram().getId().equals(b.getProgram().getId())
                && a.getSemester().getId().equals(b.getSemester().getId());
    }

    private boolean effectiveDatesOverlap(Timetable a, Timetable b) {
        LocalDate aEnd = a.getEffectiveTo() == null ? LocalDate.MAX : a.getEffectiveTo();
        LocalDate bEnd = b.getEffectiveTo() == null ? LocalDate.MAX : b.getEffectiveTo();
        return !a.getEffectiveFrom().isAfter(bEnd) && !b.getEffectiveFrom().isAfter(aEnd);
    }

    private boolean sameDayOverlap(TimetablePeriod a, TimetablePeriod b) {
        return a.getDayOfWeek() == b.getDayOfWeek()
                && overlaps(a.getStartTime(), a.getEndTime(), b.getStartTime(), b.getEndTime());
    }

    private boolean overlaps(LocalTime aStart, LocalTime aEnd, LocalTime bStart, LocalTime bEnd) {
        return aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
    }

    private Comparator<TimetablePeriod> periodOrder() {
        return Comparator.comparing(TimetablePeriod::getDayOfWeek)
                .thenComparing(TimetablePeriod::getStartTime);
    }

    private List<TimetablePeriodResponse> periodResponses(Timetable timetable) {
        return periods.findByTimetableIdOrderByDayOfWeekAscPeriodNumberAsc(timetable.getId()).stream()
                .map(p -> new TimetablePeriodResponse(p.getId(), p.getDayOfWeek(), p.getPeriodNumber(),
                        p.getLabel(), p.getStartTime(), p.getEndTime(), p.getSlotType()))
                .toList();
    }

    private TimetableResponse toResponse(Timetable timetable, Long facultyFilter) {
        List<TimetableEntryResponse> schedule = entries.findByTimetableIdOrderByDayOfWeekAscStartTimeAsc(
                        timetable.getId()).stream()
                .filter(e -> facultyFilter == null || e.getFaculty().getId().equals(facultyFilter))
                .map(this::toEntryResponse).toList();
        return new TimetableResponse(timetable.getId(), timetable.getProgram().getId(),
                timetable.getProgram().getName(), timetable.getSemester().getId(),
                timetable.getSemester().getSemesterNumber(), timetable.getAcademicYear().getId(),
                timetable.getAcademicYear().getYearCode(), timetable.getTitle(), timetable.getVersionNumber(),
                timetable.getStatus(), timetable.getEffectiveFrom(), timetable.getEffectiveTo(),
                periodResponses(timetable), schedule);
    }

    private TimetableEntryResponse toEntryResponse(TimetableEntry entry) {
        TimetablePeriod period = periods.findByTimetableIdOrderByDayOfWeekAscPeriodNumberAsc(
                        entry.getTimetable().getId()).stream()
                .filter(p -> p.getDayOfWeek() == entry.getDayOfWeek()
                        && p.getStartTime().equals(entry.getStartTime())
                        && p.getEndTime().equals(entry.getEndTime()))
                .findFirst().orElse(null);
        return new TimetableEntryResponse(entry.getId(), entry.getTimetable().getId(),
                period == null ? null : period.getId(), entry.getSubject().getId(), entry.getSubject().getCode(),
                entry.getSubject().getName(), entry.getFaculty().getId(), entry.getFaculty().getUser().getFullName(),
                entry.getClassroom().getId(), entry.getClassroom().getRoomNumber(), entry.getDayOfWeek(),
                period == null ? null : period.getPeriodNumber(), period == null ? null : period.getLabel(),
                entry.getStartTime(), entry.getEndTime(), entry.getSlotType());
    }

    private record GenerationTask(Subject subject, Faculty faculty, Long preferredClassroomId) {
    }

    private record PlannedEntry(Subject subject, Faculty faculty, Classroom classroom, TimetablePeriod period) {
    }
}
