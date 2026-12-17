import type { PagedResponse } from '@/types/phase6'

export type JobType = 'FULL_TIME' | 'INTERNSHIP' | 'APPRENTICESHIP' | 'CONTRACT'
export type JobStatus = 'DRAFT' | 'OPEN' | 'CLOSED' | 'CANCELLED'
export type DriveMode = 'ON_CAMPUS' | 'VIRTUAL' | 'POOL_CAMPUS'
export type DriveStatus = 'SCHEDULED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED'
export type ApplicationStage = 'APPLIED' | 'SHORTLISTED' | 'INTERVIEW' | 'SELECTED' | 'REJECTED' | 'WITHDRAWN'
export type OfferStatus = 'OFFERED' | 'ACCEPTED' | 'DECLINED' | 'REVOKED'

export interface Company {
  id: number
  name: string
  registrationNumber?: string | null
  industry: string
  website?: string | null
  location?: string | null
  contactName?: string | null
  contactEmail?: string | null
  contactPhone?: string | null
  active: boolean
}

export interface CompanyProfile {
  company: Company
  totalJobPostings: number
  totalApplications: number
  totalStudentsPlaced: number
  recentJobs: JobPosting[]
}

export interface PlacementLookups {
  companies: { id: number; name: string }[]
  departments: { id: number; name: string }[]
  programs: { id: number; name: string; departmentId: number; departmentName: string }[]
  academicYears: { id: number; yearCode: string }[]
}
export interface JobPosting {
  id: number
  companyId: number
  companyName: string
  companyIndustry: string
  academicYearId: number
  academicYear: string
  jobTitle: string
  jobDescription: string
  jobType: JobType
  requiredSkills?: string | null
  eligibilityCriteria?: string | null
  minCgpa?: number | null
  maxActiveBacklogs: number
  salaryMinLpa?: number | null
  salaryMaxLpa?: number | null
  location?: string | null
  applicationDeadline: string
  status: JobStatus
  eligibleDepartmentIds: number[]
  eligibleDepartmentNames: string[]
  eligibleProgramIds: number[]
  eligibleProgramNames: string[]
  applicationCount: number
}

export interface EligibleJob {
  job: JobPosting
  eligible: boolean
  ineligibilityReasons: string[]
}

export interface PlacementDrive {
  id: number
  jobPostingId: number
  jobTitle: string
  companyId: number
  companyName: string
  driveName: string
  driveDate: string
  venue?: string | null
  mode: DriveMode
  status: DriveStatus
  registrationOpensAt?: string | null
  registrationClosesAt?: string | null
  selectionStages: string[]
  applicationCount: number
}

export interface PlacementApplication {
  id: number
  jobPostingId: number
  jobTitle: string
  companyName: string
  studentId: number
  studentName: string
  enrollmentNumber: string
  departmentId: number
  departmentName: string
  placementDriveId?: number | null
  driveName?: string | null
  stage: ApplicationStage
  currentSelectionStage?: string | null
  appliedAt: string
  remarks?: string | null
}

export interface ApplicationHistory {
  id: number
  previousStage?: string | null
  newStage: string
  selectionStage?: string | null
  modifiedByUserId: number
  modifiedByName: string
  modifiedAt: string
  reason?: string | null
}

export interface StudentEligibility {
  studentId: number
  studentName: string
  enrollmentNumber: string
  cumulativeGpa?: number | null
  activeBacklogs?: number | null
  verifiedByUserId?: number | null
  verifiedByName?: string | null
  verifiedAt?: string | null
}

export interface EligibleStudent {
  studentId: number
  studentName: string
  enrollmentNumber: string
  departmentName: string
  programName: string
  cumulativeGpa?: number | null
  activeBacklogs?: number | null
}

export interface PlacementResult {
  id: number
  applicationId: number
  studentId: number
  studentName: string
  enrollmentNumber: string
  departmentName: string
  companyName: string
  jobTitle: string
  placementDriveId?: number | null
  offeredCtcLpa: number
  offerStatus: OfferStatus
  offerDate: string
  joiningDate?: string | null
}

export interface PlacementAnalytics {
  registeredCompanies: number
  activeJobPostings: number
  totalApplications: number
  studentsPlaced: number
  activeStudentDenominator: number
  placementPercentage: number
  averagePackageLpa: number
  maximumPackageLpa: number
  departmentPlacements: {
    departmentId: number
    departmentName: string
    activeStudents: number
    placedStudents: number
  }[]
  companySelections: {
    companyId: number
    companyName: string
    applications: number
    selected: number
  }[]
  drivePerformance: {
    driveId: number
    driveName: string
    companyName: string
    driveDate: string
    applications: number
    selected: number
  }[]
  placementPercentageDefinition: string
}

export type PlacementPage<T> = PagedResponse<T>
