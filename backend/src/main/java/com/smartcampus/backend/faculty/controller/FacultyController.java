package com.smartcampus.backend.faculty.controller;

import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.common.util.PaginationUtils;
import com.smartcampus.backend.faculty.dto.*;
import com.smartcampus.backend.faculty.entity.EmploymentStatus;
import com.smartcampus.backend.faculty.service.FacultyService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/faculty")
public class FacultyController {
    private final FacultyService service;

    public FacultyController(FacultyService service){this.service=service;}

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public PagedResponse<FacultyResponse> list(@RequestParam(required=false) String search,
            @RequestParam(required=false) Long departmentId,@RequestParam(required=false) EmploymentStatus status,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,
            @RequestParam(defaultValue="id") String sortBy,@RequestParam(defaultValue="asc") String sortDir){
        return service.list(search,departmentId,status,
                PaginationUtils.toPageable(page,size,sortBy,sortDir,"id",
                        Set.of("id","employeeCode","designation","joiningDate","employmentStatus")));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('FACULTY')")
    public FacultyResponse me(){return service.getSelf();}

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public FacultyResponse get(@PathVariable Long id){return service.get(id);}

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<FacultyResponse> create(@Valid @RequestBody FacultyRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public FacultyResponse update(@PathVariable Long id,@Valid @RequestBody FacultyRequest request){
        return service.update(id,request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public FacultyResponse status(@PathVariable Long id,@RequestParam EmploymentStatus status){
        return service.setStatus(id,status);
    }

    @GetMapping("/{id}/subjects")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public List<FacultySubjectResponse> subjects(@PathVariable Long id,@RequestParam(required=false) Long academicYearId){
        return service.listSubjects(id,academicYearId);
    }

    @PostMapping("/{id}/subjects")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<FacultySubjectResponse> assignSubject(@PathVariable Long id,@Valid @RequestBody FacultySubjectRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(service.assignSubject(id,request));
    }

    @PutMapping("/{id}/subjects/{assignmentId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public FacultySubjectResponse updateSubject(@PathVariable Long id, @PathVariable Long assignmentId,
                                                @Valid @RequestBody FacultySubjectRequest request) {
        return service.updateSubject(id, assignmentId, request);
    }

    @DeleteMapping("/{id}/subjects/{assignmentId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<Void> removeSubject(@PathVariable Long id,@PathVariable Long assignmentId){
        service.removeSubject(id,assignmentId); return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/availability")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD','FACULTY')")
    public List<FacultyAvailabilityResponse> availability(@PathVariable Long id,@RequestParam(required=false) Long academicYearId){
        return service.listAvailability(id,academicYearId);
    }

    @PostMapping("/{id}/availability")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<FacultyAvailabilityResponse> addAvailability(@PathVariable Long id,@Valid @RequestBody FacultyAvailabilityRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addAvailability(id,request));
    }

    @PutMapping("/{id}/availability/{availabilityId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public FacultyAvailabilityResponse updateAvailability(@PathVariable Long id, @PathVariable Long availabilityId,
                                                          @Valid @RequestBody FacultyAvailabilityRequest request) {
        return service.updateAvailability(id, availabilityId, request);
    }

    @DeleteMapping("/{id}/availability/{availabilityId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','COLLEGE_ADMIN','HOD')")
    public ResponseEntity<Void> removeAvailability(@PathVariable Long id,@PathVariable Long availabilityId){
        service.removeAvailability(id,availabilityId); return ResponseEntity.noContent().build();
    }
}
