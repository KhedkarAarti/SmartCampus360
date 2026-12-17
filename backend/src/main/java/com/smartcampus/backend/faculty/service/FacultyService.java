package com.smartcampus.backend.faculty.service;

import com.smartcampus.backend.academic.entity.*;
import com.smartcampus.backend.academic.repository.*;
import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.exception.*;
import com.smartcampus.backend.faculty.dto.*;
import com.smartcampus.backend.faculty.entity.*;
import com.smartcampus.backend.faculty.repository.*;
import com.smartcampus.backend.security.CurrentUserService;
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
public class FacultyService {
    private final FacultyRepository facultyRepository;
    private final FacultySubjectRepository subjectAssignments;
    private final FacultyAvailabilityRepository availabilityRepository;
    private final DepartmentRepository departments;
    private final SubjectRepository subjects;
    private final AcademicYearRepository years;
    private final SemesterRepository semesters;
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUser;

    public FacultyService(FacultyRepository facultyRepository, FacultySubjectRepository subjectAssignments,
                          FacultyAvailabilityRepository availabilityRepository, DepartmentRepository departments,
                          SubjectRepository subjects, AcademicYearRepository years, SemesterRepository semesters,
                          UserRepository users, RoleRepository roles, PasswordEncoder passwordEncoder,
                          CurrentUserService currentUser) {
        this.facultyRepository=facultyRepository; this.subjectAssignments=subjectAssignments;
        this.availabilityRepository=availabilityRepository; this.departments=departments;
        this.subjects=subjects; this.years=years; this.semesters=semesters;
        this.users=users; this.roles=roles; this.passwordEncoder=passwordEncoder; this.currentUser=currentUser;
    }

    @Transactional(readOnly=true)
    public PagedResponse<FacultyResponse> list(String search, Long departmentId, EmploymentStatus status, Pageable pageable) {
        RoleName role=currentUser.getCurrentUser().getRoleName();
        if(role==RoleName.STUDENT) throw new ForbiddenOperationException("Students cannot list faculty.");
        Specification<Faculty> spec=(root,query,cb)->{
            List<Predicate> p=new ArrayList<>();
            if(search!=null&&!search.isBlank()){
                String x="%"+search.trim().toLowerCase()+"%";
                p.add(cb.or(cb.like(cb.lower(root.get("employeeCode")),x),
                        cb.like(cb.lower(root.get("user").get("fullName")),x)));
            }
            if(departmentId!=null) p.add(cb.equal(root.get("department").get("id"),departmentId));
            if(status!=null) p.add(cb.equal(root.get("employmentStatus"),status));
            if(role==RoleName.HOD) p.add(cb.equal(root.get("department").get("id"),currentUser.requireHodDepartmentId()));
            if(role==RoleName.FACULTY) p.add(cb.equal(root.get("user").get("id"),currentUser.getCurrentUser().getId()));
            return cb.and(p.toArray(Predicate[]::new));
        };
        return PagedResponse.from(facultyRepository.findAll(spec,pageable).map(this::toFaculty));
    }

    @Transactional(readOnly=true)
    public FacultyResponse get(Long id){
        Faculty f=facultyRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Faculty not found: "+id));
        assertAccess(f); return toFaculty(f);
    }

    @Transactional(readOnly=true)
    public FacultyResponse getSelf(){
        Faculty f=facultyRepository.findByUserId(currentUser.getCurrentUser().getId())
                .orElseThrow(()->new ResourceNotFoundException("Faculty profile not found."));
        return toFaculty(f);
    }

    @Transactional
    public FacultyResponse create(FacultyRequest r){
        if(!currentUser.isAdmin()&&currentUser.getCurrentUser().getRoleName()!=RoleName.HOD)
            throw new ForbiddenOperationException("Only administrators and HODs can create faculty.");
        if(r.userId()==null&&(r.password()==null||r.password().isBlank()))
            throw new IllegalArgumentException("Password is required when creating a faculty account.");
        if(facultyRepository.findByEmployeeCodeIgnoreCase(r.employeeCode()).isPresent())
            throw new ConflictException("Employee code already exists.");
        Department department=departments.findById(r.departmentId())
                .orElseThrow(()->new ResourceNotFoundException("Department not found."));
        if(currentUser.getCurrentUser().getRoleName()==RoleName.HOD)
            currentUser.assertHodDepartmentAccess(department.getId());
        User u;
        if(r.userId()==null){
            if(users.existsByEmailIgnoreCase(r.email().trim())) throw new ConflictException("Email already exists.");
            Role role=roles.findByName(RoleName.FACULTY).orElseThrow(()->new ResourceNotFoundException("FACULTY role not found."));
            u=User.builder().fullName(r.fullName().trim()).email(r.email().trim().toLowerCase())
                    .passwordHash(passwordEncoder.encode(r.password())).role(role).enabled(true).accountNonLocked(true).build();
            u=users.save(u);
        }else{
            u=users.findById(r.userId()).orElseThrow(()->new ResourceNotFoundException("User account not found."));
            if(u.getRole().getName()!=RoleName.FACULTY)
                throw new IllegalArgumentException("An existing account must already have the FACULTY role.");
            if(facultyRepository.findByUserId(u.getId()).isPresent())
                throw new ConflictException("This account is already linked to a faculty profile.");
            if(!u.getEmail().equalsIgnoreCase(r.email().trim())||!u.getFullName().equals(r.fullName().trim()))
                throw new IllegalArgumentException("The selected user ID must match the supplied name and email.");
        }
        Faculty f=new Faculty(); f.setUser(u); f.setEmployeeCode(r.employeeCode().trim().toUpperCase());
        f.setDepartment(department); f.setDesignation(r.designation().trim());
        f.setQualification(trim(r.qualification())); f.setJoiningDate(r.joiningDate());
        f.setEmploymentStatus(r.employmentStatus()==null?EmploymentStatus.ACTIVE:r.employmentStatus());
        f.setPhone(trim(r.phone()));
        return toFaculty(facultyRepository.save(f));
    }

    @Transactional
    public FacultyResponse update(Long id,FacultyRequest r){
        Faculty f=facultyRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Faculty not found: "+id));
        assertManagementAccess(f);
        if(r.userId()!=null&&!r.userId().equals(f.getUser().getId()))
            throw new IllegalArgumentException("A faculty profile cannot be relinked to another account.");
        if(facultyRepository.findByEmployeeCodeIgnoreCase(r.employeeCode())
                .filter(x->!x.getId().equals(id)).isPresent()) throw new ConflictException("Employee code already exists.");
        Department department=departments.findById(r.departmentId()).orElseThrow(()->new ResourceNotFoundException("Department not found."));
        if(currentUser.getCurrentUser().getRoleName()==RoleName.HOD) currentUser.assertHodDepartmentAccess(department.getId());
        User u=f.getUser();
        if(users.findByEmailIgnoreCase(r.email().trim()).filter(x->!x.getId().equals(u.getId())).isPresent())
            throw new ConflictException("Email already exists.");
        u.setFullName(r.fullName().trim()); u.setEmail(r.email().trim().toLowerCase());
        if(r.password()!=null&&!r.password().isBlank()) u.setPasswordHash(passwordEncoder.encode(r.password()));
        users.save(u);
        f.setEmployeeCode(r.employeeCode().trim().toUpperCase()); f.setDepartment(department);
        f.setDesignation(r.designation().trim()); f.setQualification(trim(r.qualification()));
        f.setJoiningDate(r.joiningDate());
        if(r.employmentStatus()!=null) f.setEmploymentStatus(r.employmentStatus());
        f.setPhone(trim(r.phone())); return toFaculty(facultyRepository.save(f));
    }

    @Transactional
    public FacultyResponse setStatus(Long id,EmploymentStatus status){
        Faculty f=facultyRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Faculty not found: "+id));
        assertManagementAccess(f); f.setEmploymentStatus(status);
        f.getUser().setEnabled(status==EmploymentStatus.ACTIVE); users.save(f.getUser());
        return toFaculty(facultyRepository.save(f));
    }

    @Transactional(readOnly=true)
    public List<FacultySubjectResponse> listSubjects(Long facultyId, Long academicYearId){
        Faculty f=requireFaculty(facultyId); assertAccess(f);
        List<FacultySubject> items=academicYearId==null
                ? subjectAssignments.findByFacultyIdOrderByIdAsc(facultyId)
                : subjectAssignments.findByFacultyIdAndAcademicYearId(facultyId,academicYearId);
        return items.stream().map(this::toAssignment).toList();
    }

    @Transactional
    public FacultySubjectResponse assignSubject(Long facultyId,FacultySubjectRequest r){
        Faculty f=requireFaculty(facultyId); assertManagementAccess(f);
        Subject subject=subjects.findById(r.subjectId()).orElseThrow(()->new ResourceNotFoundException("Subject not found."));
        if(!subject.getDepartment().getId().equals(f.getDepartment().getId()))
            throw new IllegalArgumentException("Subject must belong to the faculty department.");
        AcademicYear year=years.findById(r.academicYearId()).orElseThrow(()->new ResourceNotFoundException("Academic year not found."));
        Semester semester=r.semesterId()==null?null:semesters.findById(r.semesterId())
                .orElseThrow(()->new ResourceNotFoundException("Semester not found."));
        if(semester!=null&&!semester.getAcademicYear().getId().equals(year.getId()))
            throw new IllegalArgumentException("Semester must belong to the selected academic year.");
        if(subjectAssignments.findByFacultyIdAndAcademicYearId(facultyId,r.academicYearId()).stream()
                .anyMatch(x->x.getSubject().getId().equals(r.subjectId())))
            throw new ConflictException("Duplicate subject assignment.");
        FacultySubject assignment=new FacultySubject();
        assignment.setFaculty(f); assignment.setSubject(subject); assignment.setAcademicYear(year);
        assignment.setSemester(semester); assignment.setPrimary(r.primary());
        return toAssignment(subjectAssignments.save(assignment));
    }

    @Transactional
    public void removeSubject(Long facultyId,Long assignmentId){
        Faculty f=requireFaculty(facultyId); assertManagementAccess(f);
        FacultySubject assignment=subjectAssignments.findById(assignmentId)
                .orElseThrow(()->new ResourceNotFoundException("Subject assignment not found."));
        if(!assignment.getFaculty().getId().equals(facultyId))
            throw new ResourceNotFoundException("Subject assignment not found for faculty.");
        subjectAssignments.delete(assignment);
    }

    @Transactional
    public FacultySubjectResponse updateSubject(Long facultyId, Long assignmentId, FacultySubjectRequest r) {
        Faculty f = requireFaculty(facultyId);
        assertManagementAccess(f);
        FacultySubject assignment = subjectAssignments.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject assignment not found."));
        if (!assignment.getFaculty().getId().equals(facultyId))
            throw new ResourceNotFoundException("Subject assignment not found for faculty.");
        Subject subject = subjects.findById(r.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        if (!subject.getDepartment().getId().equals(f.getDepartment().getId()))
            throw new IllegalArgumentException("Subject must belong to the faculty department.");
        AcademicYear year = years.findById(r.academicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found."));
        Semester semester = r.semesterId() == null ? null : semesters.findById(r.semesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found."));
        if (semester != null && !semester.getAcademicYear().getId().equals(year.getId()))
            throw new IllegalArgumentException("Semester must belong to the selected academic year.");
        if (subjectAssignments.findByFacultyIdAndAcademicYearId(facultyId, year.getId()).stream()
                .anyMatch(existing -> !existing.getId().equals(assignmentId)
                        && existing.getSubject().getId().equals(subject.getId())))
            throw new ConflictException("Duplicate subject assignment.");
        assignment.setSubject(subject);
        assignment.setAcademicYear(year);
        assignment.setSemester(semester);
        assignment.setPrimary(r.primary());
        return toAssignment(subjectAssignments.save(assignment));
    }

    @Transactional(readOnly=true)
    public List<FacultyAvailabilityResponse> listAvailability(Long facultyId,Long academicYearId){
        Faculty f=requireFaculty(facultyId); assertAccess(f);
        List<FacultyAvailability> items=academicYearId==null
                ? availabilityRepository.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(facultyId)
                : availabilityRepository.findByFacultyIdAndAcademicYearId(facultyId,academicYearId);
        return items.stream().map(this::toAvailability).toList();
    }

    @Transactional
    public FacultyAvailabilityResponse addAvailability(Long facultyId,FacultyAvailabilityRequest r){
        Faculty f=requireFaculty(facultyId); assertManagementAccess(f);
        if(!r.endTime().isAfter(r.startTime()))
            throw new IllegalArgumentException("Availability end time must be after start time.");
        AcademicYear year=years.findById(r.academicYearId()).orElseThrow(()->new ResourceNotFoundException("Academic year not found."));
        List<FacultyAvailability> slots=availabilityRepository.findByFacultyIdAndAcademicYearId(facultyId,r.academicYearId());
        boolean conflict=slots.stream().anyMatch(x->x.getDayOfWeek()==r.dayOfWeek()
                && r.startTime().isBefore(x.getEndTime()) && r.endTime().isAfter(x.getStartTime()));
        if(conflict) throw new ConflictException("Conflicting faculty availability slot.");
        FacultyAvailability slot=new FacultyAvailability();
        slot.setFaculty(f); slot.setAcademicYear(year); slot.setDayOfWeek(r.dayOfWeek());
        slot.setStartTime(r.startTime()); slot.setEndTime(r.endTime()); slot.setAvailable(r.available());
        slot.setRemarks(trim(r.remarks()));
        return toAvailability(availabilityRepository.save(slot));
    }

    @Transactional
    public void removeAvailability(Long facultyId,Long availabilityId){
        Faculty f=requireFaculty(facultyId); assertManagementAccess(f);
        FacultyAvailability slot=availabilityRepository.findById(availabilityId)
                .orElseThrow(()->new ResourceNotFoundException("Availability not found."));
        if(!slot.getFaculty().getId().equals(facultyId))
            throw new ResourceNotFoundException("Availability not found for faculty.");
        availabilityRepository.delete(slot);
    }

    @Transactional
    public FacultyAvailabilityResponse updateAvailability(Long facultyId, Long availabilityId,
                                                           FacultyAvailabilityRequest r) {
        Faculty f = requireFaculty(facultyId);
        assertManagementAccess(f);
        FacultyAvailability slot = availabilityRepository.findById(availabilityId)
                .orElseThrow(() -> new ResourceNotFoundException("Availability not found."));
        if (!slot.getFaculty().getId().equals(facultyId))
            throw new ResourceNotFoundException("Availability not found for faculty.");
        if (!r.endTime().isAfter(r.startTime()))
            throw new IllegalArgumentException("Availability end time must be after start time.");
        AcademicYear year = years.findById(r.academicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found."));
        boolean conflict = availabilityRepository.findByFacultyIdAndAcademicYearId(facultyId, year.getId()).stream()
                .filter(existing -> !existing.getId().equals(availabilityId))
                .anyMatch(existing -> existing.getDayOfWeek() == r.dayOfWeek()
                        && r.startTime().isBefore(existing.getEndTime())
                        && r.endTime().isAfter(existing.getStartTime()));
        if (conflict) throw new ConflictException("Conflicting faculty availability slot.");
        slot.setAcademicYear(year);
        slot.setDayOfWeek(r.dayOfWeek());
        slot.setStartTime(r.startTime());
        slot.setEndTime(r.endTime());
        slot.setAvailable(r.available());
        slot.setRemarks(trim(r.remarks()));
        return toAvailability(availabilityRepository.save(slot));
    }

    private Faculty requireFaculty(Long id){
        return facultyRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Faculty not found: "+id));
    }

    private void assertAccess(Faculty f){
        RoleName role=currentUser.getCurrentUser().getRoleName();
        if(role==RoleName.SUPER_ADMIN||role==RoleName.COLLEGE_ADMIN) return;
        if(role==RoleName.HOD) currentUser.assertHodDepartmentAccess(f.getDepartment().getId());
        else if(role==RoleName.FACULTY){
            if(!f.getUser().getId().equals(currentUser.getCurrentUser().getId()))
                throw new ForbiddenOperationException("You can only access your own faculty profile.");
        } else throw new ForbiddenOperationException("You do not have permission to access faculty records.");
    }

    private void assertManagementAccess(Faculty f){
        if(currentUser.isAdmin()) return;
        if(currentUser.isHod()){
            currentUser.assertHodDepartmentAccess(f.getDepartment().getId());
            return;
        }
        throw new ForbiddenOperationException("Faculty and staff have read-only access to faculty records.");
    }

    private FacultyResponse toFaculty(Faculty f){
        return new FacultyResponse(f.getId(),f.getUser().getId(),f.getUser().getFullName(),f.getUser().getEmail(),
                f.getUser().isEnabled(),f.getEmployeeCode(),f.getDepartment().getId(),f.getDepartment().getName(),
                f.getDesignation(),f.getQualification(),f.getJoiningDate(),f.getEmploymentStatus(),f.getPhone());
    }

    private FacultySubjectResponse toAssignment(FacultySubject x){
        Semester sem=x.getSemester();
        return new FacultySubjectResponse(x.getId(),x.getFaculty().getId(),x.getSubject().getId(),
                x.getSubject().getCode(),x.getSubject().getName(),x.getAcademicYear().getId(),
                x.getAcademicYear().getYearCode(),sem==null?null:sem.getId(),sem==null?null:sem.getSemesterNumber(),
                x.isPrimary());
    }

    private FacultyAvailabilityResponse toAvailability(FacultyAvailability x){
        return new FacultyAvailabilityResponse(x.getId(),x.getFaculty().getId(),x.getAcademicYear().getId(),
                x.getAcademicYear().getYearCode(),x.getDayOfWeek(),x.getStartTime(),x.getEndTime(),
                x.isAvailable(),x.getRemarks());
    }

    private String trim(String x){ return x==null||x.isBlank()?null:x.trim(); }
}
