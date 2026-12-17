package com.smartcampus.backend.placement.controller;

import com.smartcampus.backend.common.dto.PagedResponse;
import com.smartcampus.backend.placement.dto.PlacementDtos.*;
import com.smartcampus.backend.placement.entity.JobPostingStatus;
import com.smartcampus.backend.placement.entity.PlacementDriveStatus;
import com.smartcampus.backend.placement.service.PlacementService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/placement")
public class PlacementController {

    private final PlacementService placement;

    public PlacementController(PlacementService placement) {
        this.placement = placement;
    }

    @GetMapping("/companies")
    public PagedResponse<CompanyResponse> companies(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "name") Pageable pageable
    ) {
        return placement.listCompanies(search, active, pageable);
    }

    @PostMapping("/companies")
    @ResponseStatus(HttpStatus.CREATED)
    public CompanyResponse createCompany(@Valid @RequestBody CompanyRequest request) {
        return placement.createCompany(request);
    }

    @GetMapping("/companies/{companyId}")
    public CompanyResponse company(@PathVariable Long companyId) {
        return placement.getCompany(companyId);
    }

    @GetMapping("/companies/{companyId}/history")
    public CompanyProfileResponse companyHistory(@PathVariable Long companyId) {
        return placement.companyProfile(companyId);
    }

    @PutMapping("/companies/{companyId}")
    public CompanyResponse updateCompany(
            @PathVariable Long companyId, @Valid @RequestBody CompanyRequest request
    ) {
        return placement.updateCompany(companyId, request);
    }

    @PatchMapping("/companies/{companyId}/active")
    public CompanyResponse companyActive(@PathVariable Long companyId, @RequestParam boolean active) {
        return placement.setCompanyActive(companyId, active);
    }

    @GetMapping("/lookups")
    public PlacementLookups lookups() {
        return placement.lookups();
    }

    @GetMapping("/jobs")
    public PagedResponse<JobResponse> jobs(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) JobPostingStatus status,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        return placement.listJobs(search, status, pageable);
    }

    @PostMapping("/jobs")
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse createJob(@Valid @RequestBody JobRequest request) {
        return placement.createJob(request);
    }

    @GetMapping("/jobs/{jobId}")
    public JobResponse job(@PathVariable Long jobId) {
        return placement.getJob(jobId);
    }

    @PutMapping("/jobs/{jobId}")
    public JobResponse updateJob(@PathVariable Long jobId, @Valid @RequestBody JobRequest request) {
        return placement.updateJob(jobId, request);
    }

    @PatchMapping("/jobs/{jobId}/status")
    public JobResponse jobStatus(
            @PathVariable Long jobId, @RequestParam JobPostingStatus status
    ) {
        return placement.setJobStatus(jobId, status);
    }

    @GetMapping("/jobs/{jobId}/eligibility")
    public EligibleJobResponse checkEligibility(@PathVariable Long jobId) {
        return placement.checkJobEligibility(jobId);
    }

    @GetMapping("/jobs/{jobId}/drives")
    public List<DriveResponse> jobDrives(@PathVariable Long jobId) {
        return placement.drivesForEligibleStudentJob(jobId);
    }

    @GetMapping("/eligible-jobs")
    public PagedResponse<EligibleJobResponse> eligibleJobs(
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return placement.eligibleJobs(pageable);
    }

    @GetMapping("/drives")
    public PagedResponse<DriveResponse> drives(
            @RequestParam(required = false) PlacementDriveStatus status,
            @PageableDefault(size = 20, sort = "driveDate") Pageable pageable
    ) {
        return placement.listDrives(status, pageable);
    }

    @PostMapping("/drives")
    @ResponseStatus(HttpStatus.CREATED)
    public DriveResponse createDrive(@Valid @RequestBody DriveRequest request) {
        return placement.createDrive(request);
    }

    @GetMapping("/drives/{driveId}")
    public DriveResponse drive(@PathVariable Long driveId) {
        return placement.getDrive(driveId);
    }

    @PutMapping("/drives/{driveId}")
    public DriveResponse updateDrive(
            @PathVariable Long driveId, @Valid @RequestBody DriveRequest request
    ) {
        return placement.updateDrive(driveId, request);
    }

    @PatchMapping("/drives/{driveId}/status")
    public DriveResponse driveStatus(
            @PathVariable Long driveId, @RequestParam PlacementDriveStatus status
    ) {
        return placement.setDriveStatus(driveId, status);
    }

    @GetMapping("/drives/{driveId}/applications")
    public PagedResponse<ApplicationResponse> driveApplications(
            @PathVariable Long driveId,
            @PageableDefault(size = 20, sort = "appliedAt") Pageable pageable
    ) {
        return placement.listApplications(driveId, pageable);
    }

    @PostMapping("/drives/{driveId}/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse applyToDrive(
            @PathVariable Long driveId, @Valid @RequestBody ApplicationRequest request
    ) {
        return placement.apply(new ApplicationRequest(request.jobPostingId(), driveId));
    }

    @GetMapping("/drives/{driveId}/eligible-students")
    public PagedResponse<EligibleStudentResponse> eligibleStudents(
            @PathVariable Long driveId,
            @PageableDefault(size = 20, sort = "studentName") Pageable pageable
    ) {
        return placement.eligibleStudents(driveId, pageable);
    }

    @GetMapping("/applications")
    public PagedResponse<ApplicationResponse> applications(
            @RequestParam(required = false) Long driveId,
            @PageableDefault(size = 20, sort = "appliedAt") Pageable pageable
    ) {
        return placement.listApplications(driveId, pageable);
    }

    @PostMapping("/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse apply(@Valid @RequestBody ApplicationRequest request) {
        return placement.apply(request);
    }

    @GetMapping("/applications/{applicationId}")
    public ApplicationResponse application(@PathVariable Long applicationId) {
        return placement.getApplication(applicationId);
    }

    @PatchMapping("/applications/{applicationId}/status")
    public ApplicationResponse applicationStatus(
            @PathVariable Long applicationId, @Valid @RequestBody ApplicationStatusRequest request
    ) {
        return placement.updateApplicationStatus(applicationId, request);
    }

    @GetMapping("/applications/{applicationId}/history")
    public List<ApplicationHistoryResponse> applicationHistory(@PathVariable Long applicationId) {
        return placement.applicationHistory(applicationId);
    }

    @GetMapping("/students/{studentId}/eligibility")
    public StudentEligibilityResponse studentEligibility(@PathVariable Long studentId) {
        return placement.getStudentEligibility(studentId);
    }

    @GetMapping("/students/eligibility")
    public PagedResponse<StudentEligibilityResponse> studentsEligibility(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return placement.listStudentEligibility(search, pageable);
    }

    @PutMapping("/students/{studentId}/eligibility")
    public StudentEligibilityResponse updateStudentEligibility(
            @PathVariable Long studentId, @Valid @RequestBody StudentEligibilityRequest request
    ) {
        return placement.updateStudentEligibility(studentId, request);
    }

    @GetMapping("/results")
    public PagedResponse<PlacementResultResponse> results(
            @PageableDefault(size = 20, sort = "offerDate") Pageable pageable
    ) {
        return placement.listResults(pageable);
    }

    @PostMapping("/results")
    @ResponseStatus(HttpStatus.CREATED)
    public PlacementResultResponse createResult(@Valid @RequestBody PlacementResultRequest request) {
        return placement.saveResult(request);
    }

    @PutMapping("/results")
    public PlacementResultResponse updateResult(@Valid @RequestBody PlacementResultRequest request) {
        return placement.saveResult(request);
    }

    @GetMapping("/analytics")
    public PlacementAnalytics analytics() {
        return placement.analytics();
    }

    @GetMapping("/my-applications")
    public PagedResponse<ApplicationResponse> myApplications(
            @PageableDefault(size = 20, sort = "appliedAt") Pageable pageable
    ) {
        return placement.myApplications(pageable);
    }
}
