package com.smartcampus.backend.placement.dto;

import com.smartcampus.backend.placement.entity.ApplicationStage;
import com.smartcampus.backend.placement.entity.DriveMode;
import com.smartcampus.backend.placement.entity.JobPostingStatus;
import com.smartcampus.backend.placement.entity.JobType;
import com.smartcampus.backend.placement.entity.OfferStatus;
import com.smartcampus.backend.placement.entity.PlacementDriveStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class PlacementDtos {
    private PlacementDtos() { }

    public record CompanyRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 80) String registrationNumber,
            @NotBlank @Size(max = 100) String industry,
            @Size(max = 255) String website,
            @Size(max = 150) String location,
            @Size(max = 120) String contactName,
            @Email @Size(max = 150) String contactEmail,
            @Size(max = 30) String contactPhone
    ) { }

    public record CompanyResponse(
            Long id, String name, String registrationNumber, String industry, String website,
            String location, String contactName, String contactEmail, String contactPhone, boolean active
    ) { }

    public record CompanyProfileResponse(
            CompanyResponse company, long totalJobPostings, long totalApplications,
            long totalStudentsPlaced, List<JobResponse> recentJobs
    ) { }

    public record PlacementLookups(
            List<CompanyLookup> companies,
            List<DepartmentLookup> departments,
            List<ProgramLookup> programs,
            List<AcademicYearLookup> academicYears
    ) { }

    public record CompanyLookup(Long id, String name) { }
    public record DepartmentLookup(Long id, String name) { }
    public record ProgramLookup(Long id, String name, Long departmentId, String departmentName) { }
    public record AcademicYearLookup(Long id, String yearCode) { }

    public record JobRequest(
            @NotNull Long companyId,
            @NotNull Long academicYearId,
            @NotBlank @Size(max = 150) String jobTitle,
            @NotBlank @Size(max = 12000) String jobDescription,
            @NotNull JobType jobType,
            @Size(max = 4000) String requiredSkills,
            @Size(max = 4000) String eligibilityCriteria,
            @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal minCgpa,
            @NotNull @PositiveOrZero Integer maxActiveBacklogs,
            @DecimalMin("0.00") BigDecimal salaryMinLpa,
            @DecimalMin("0.00") BigDecimal salaryMaxLpa,
            @Size(max = 150) String location,
            @NotNull Instant applicationDeadline,
            @NotNull JobPostingStatus status,
            @NotNull List<Long> eligibleDepartmentIds,
            @NotNull List<Long> eligibleProgramIds
    ) { }

    public record JobResponse(
            Long id, Long companyId, String companyName, String companyIndustry,
            Long academicYearId, String academicYear, String jobTitle, String jobDescription,
            JobType jobType, String requiredSkills, String eligibilityCriteria,
            BigDecimal minCgpa, Integer maxActiveBacklogs, BigDecimal salaryMinLpa,
            BigDecimal salaryMaxLpa, String location, Instant applicationDeadline,
            JobPostingStatus status, List<Long> eligibleDepartmentIds,
            List<String> eligibleDepartmentNames, List<Long> eligibleProgramIds,
            List<String> eligibleProgramNames, long applicationCount
    ) { }

    public record EligibleJobResponse(
            JobResponse job, boolean eligible, List<String> ineligibilityReasons
    ) { }

    public record DriveRequest(
            @NotNull Long jobPostingId,
            @NotBlank @Size(max = 150) String driveName,
            @NotNull LocalDate driveDate,
            @Size(max = 150) String venue,
            @NotNull DriveMode mode,
            @NotNull PlacementDriveStatus status,
            @NotNull Instant registrationOpensAt,
            @NotNull Instant registrationClosesAt,
            @NotNull @Size(min = 1, max = 12) List<@NotBlank @Size(max = 80) String> selectionStages
    ) { }

    public record DriveResponse(
            Long id, Long jobPostingId, String jobTitle, Long companyId, String companyName,
            String driveName, LocalDate driveDate, String venue, DriveMode mode,
            PlacementDriveStatus status, Instant registrationOpensAt,
            Instant registrationClosesAt, List<String> selectionStages,
            long applicationCount
    ) { }

    public record ApplicationRequest(@NotNull Long jobPostingId, Long placementDriveId) { }

    public record ApplicationResponse(
            Long id, Long jobPostingId, String jobTitle, String companyName,
            Long studentId, String studentName, String enrollmentNumber, Long departmentId,
            String departmentName, Long placementDriveId, String driveName,
            ApplicationStage stage, String currentSelectionStage,
            Instant appliedAt, String remarks
    ) { }

    public record ApplicationStatusRequest(
            @NotNull ApplicationStage stage,
            @Size(max = 80) String selectionStage,
            @Size(max = 255) String reason
    ) { }

    public record ApplicationHistoryResponse(
            Long id, String previousStage, String newStage, String selectionStage,
            Long modifiedByUserId, String modifiedByName, Instant modifiedAt, String reason
    ) { }

    public record StudentEligibilityRequest(
            @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal cumulativeGpa,
            @NotNull @PositiveOrZero Integer activeBacklogs
    ) { }

    public record StudentEligibilityResponse(
            Long studentId, String studentName, String enrollmentNumber,
            BigDecimal cumulativeGpa, Integer activeBacklogs,
            Long verifiedByUserId, String verifiedByName, Instant verifiedAt
    ) { }

    public record EligibleStudentResponse(
            Long studentId, String studentName, String enrollmentNumber,
            String departmentName, String programName, BigDecimal cumulativeGpa,
            Integer activeBacklogs
    ) { }

    public record PlacementResultRequest(
            @NotNull Long applicationId,
            Long placementDriveId,
            @NotNull @DecimalMin("0.00") BigDecimal offeredCtcLpa,
            @NotNull OfferStatus offerStatus,
            @NotNull LocalDate offerDate,
            LocalDate joiningDate
    ) { }

    public record PlacementResultResponse(
            Long id, Long applicationId, Long studentId, String studentName,
            String enrollmentNumber, String departmentName, String companyName,
            String jobTitle, Long placementDriveId, BigDecimal offeredCtcLpa,
            OfferStatus offerStatus, LocalDate offerDate, LocalDate joiningDate
    ) { }

    public record DepartmentPlacementCount(
            Long departmentId, String departmentName, long activeStudents, long placedStudents
    ) { }

    public record CompanyPlacementCount(
            Long companyId, String companyName, long applications, long selected
    ) { }

    public record DrivePerformance(
            Long driveId, String driveName, String companyName, LocalDate driveDate,
            long applications, long selected
    ) { }

    public record PlacementAnalytics(
            long registeredCompanies, long activeJobPostings, long totalApplications,
            long studentsPlaced, long activeStudentDenominator, BigDecimal placementPercentage,
            BigDecimal averagePackageLpa, BigDecimal maximumPackageLpa,
            List<DepartmentPlacementCount> departmentPlacements,
            List<CompanyPlacementCount> companySelections,
            List<DrivePerformance> drivePerformance,
            String placementPercentageDefinition
    ) { }
}
