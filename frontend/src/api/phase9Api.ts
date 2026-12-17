import { axiosClient } from '@/api/axiosClient'
import type { PagedResponse } from '@/types/phase6'
import type {
  ApplicationHistory,
  ApplicationStage,
  Company,
  CompanyProfile,
  DriveStatus,
  EligibleJob,
  EligibleStudent,
  JobPosting,
  JobStatus,
  PlacementAnalytics,
  PlacementApplication,
  PlacementDrive,
  PlacementResult,
  PlacementLookups,
  StudentEligibility,
} from '@/types/phase9'

type Query = Record<string, string | number | boolean | undefined>

export const phase9Api = {
  companies: (params: Query = {}) =>
    axiosClient.get<PagedResponse<Company>>('/api/placement/companies', { params }),
  company: (id: number) => axiosClient.get<Company>(`/api/placement/companies/${id}`),
  companyHistory: (id: number) => axiosClient.get<CompanyProfile>(`/api/placement/companies/${id}/history`),
  createCompany: (data: object) => axiosClient.post<Company>('/api/placement/companies', data),
  updateCompany: (id: number, data: object) =>
    axiosClient.put<Company>(`/api/placement/companies/${id}`, data),
  setCompanyActive: (id: number, active: boolean) =>
    axiosClient.patch<Company>(`/api/placement/companies/${id}/active`, null, { params: { active } }),
  lookups: () => axiosClient.get<PlacementLookups>('/api/placement/lookups'),

  jobs: (params: Query = {}) =>
    axiosClient.get<PagedResponse<JobPosting>>('/api/placement/jobs', { params }),
  job: (id: number) => axiosClient.get<JobPosting>(`/api/placement/jobs/${id}`),
  createJob: (data: object) => axiosClient.post<JobPosting>('/api/placement/jobs', data),
  updateJob: (id: number, data: object) =>
    axiosClient.put<JobPosting>(`/api/placement/jobs/${id}`, data),
  setJobStatus: (id: number, status: JobStatus) =>
    axiosClient.patch<JobPosting>(`/api/placement/jobs/${id}/status`, null, { params: { status } }),
  eligibleJobs: (params: Query = {}) =>
    axiosClient.get<PagedResponse<EligibleJob>>('/api/placement/eligible-jobs', { params }),
  checkJobEligibility: (id: number) =>
    axiosClient.get<EligibleJob>(`/api/placement/jobs/${id}/eligibility`),
  jobDrives: (id: number) =>
    axiosClient.get<PlacementDrive[]>(`/api/placement/jobs/${id}/drives`),

  drives: (params: Query = {}) =>
    axiosClient.get<PagedResponse<PlacementDrive>>('/api/placement/drives', { params }),
  drive: (id: number) => axiosClient.get<PlacementDrive>(`/api/placement/drives/${id}`),
  createDrive: (data: object) => axiosClient.post<PlacementDrive>('/api/placement/drives', data),
  updateDrive: (id: number, data: object) =>
    axiosClient.put<PlacementDrive>(`/api/placement/drives/${id}`, data),
  setDriveStatus: (id: number, status: DriveStatus) =>
    axiosClient.patch<PlacementDrive>(`/api/placement/drives/${id}/status`, null, { params: { status } }),
  driveApplications: (id: number, params: Query = {}) =>
    axiosClient.get<PagedResponse<PlacementApplication>>(`/api/placement/drives/${id}/applications`, { params }),
  driveEligibleStudents: (id: number, params: Query = {}) =>
    axiosClient.get<PagedResponse<EligibleStudent>>(`/api/placement/drives/${id}/eligible-students`, { params }),

  applications: (params: Query = {}) =>
    axiosClient.get<PagedResponse<PlacementApplication>>('/api/placement/applications', { params }),
  application: (id: number) =>
    axiosClient.get<PlacementApplication>(`/api/placement/applications/${id}`),
  apply: (jobPostingId: number, placementDriveId?: number) =>
    axiosClient.post<PlacementApplication>('/api/placement/applications', { jobPostingId, placementDriveId }),
  applyToDrive: (driveId: number, jobPostingId: number) =>
    axiosClient.post<PlacementApplication>(`/api/placement/drives/${driveId}/applications`, { jobPostingId }),
  updateApplicationStatus: (
    id: number,
    stage: ApplicationStage,
    reason?: string,
    selectionStage?: string,
  ) => axiosClient.patch<PlacementApplication>(`/api/placement/applications/${id}/status`, {
    stage, reason, selectionStage,
  }),
  applicationHistory: (id: number) =>
    axiosClient.get<ApplicationHistory[]>(`/api/placement/applications/${id}/history`),
  myApplications: (params: Query = {}) =>
    axiosClient.get<PagedResponse<PlacementApplication>>('/api/placement/my-applications', { params }),

  studentEligibility: (studentId: number) =>
    axiosClient.get<StudentEligibility>(`/api/placement/students/${studentId}/eligibility`),
  studentsEligibility: (params: Query = {}) =>
    axiosClient.get<PagedResponse<StudentEligibility>>('/api/placement/students/eligibility', { params }),
  updateStudentEligibility: (studentId: number, data: object) =>
    axiosClient.put<StudentEligibility>(`/api/placement/students/${studentId}/eligibility`, data),
  results: (params: Query = {}) =>
    axiosClient.get<PagedResponse<PlacementResult>>('/api/placement/results', { params }),
  saveResult: (data: object) => axiosClient.post<PlacementResult>('/api/placement/results', data),
  updateResult: (data: object) => axiosClient.put<PlacementResult>('/api/placement/results', data),
  analytics: () => axiosClient.get<PlacementAnalytics>('/api/placement/analytics'),
}
