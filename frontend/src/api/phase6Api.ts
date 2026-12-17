import { axiosClient } from '@/api/axiosClient'
import type {
  AcademicProgramResponse,
  AdminDashboardResponse,
  AcademicYearResponse,
  DepartmentResponse,
  EnrollmentResponse,
  FacultyAvailabilityResponse,
  FacultyAvailabilityDashboardResponse,
  FacultyResponse,
  FacultySubjectResponse,
  GuardianResponse,
  PagedResponse,
  ProgramSubjectResponse,
  SemesterResponse,
  SubjectResponse,
  StudentResponse,
} from '@/types/phase6'

type Query = Record<string, string | number | boolean | undefined>

export const phase6Api = {
  adminDashboard: () => axiosClient.get<AdminDashboardResponse>('/api/dashboard/admin'),
  collegeAdminFacultyAvailability: () =>
    axiosClient.get<FacultyAvailabilityDashboardResponse>('/api/dashboard/college-admin/faculty-availability'),
  departments: (params: Query) =>
    axiosClient.get<PagedResponse<DepartmentResponse>>('/api/departments', { params }),
  department: (id: number) => axiosClient.get<DepartmentResponse>(`/api/departments/${id}`),
  createDepartment: (data: object) => axiosClient.post<DepartmentResponse>('/api/departments', data),
  updateDepartment: (id: number, data: object) => axiosClient.put<DepartmentResponse>(`/api/departments/${id}`, data),
  setDepartmentActive: (id: number, active: boolean) => axiosClient.patch<DepartmentResponse>(`/api/departments/${id}/status`, { active }),
  programs: (params: Query) =>
    axiosClient.get<PagedResponse<AcademicProgramResponse>>('/api/academic-programs', { params }),
  program: (id: number) => axiosClient.get<AcademicProgramResponse>(`/api/academic-programs/${id}`),
  createProgram: (data: object) => axiosClient.post<AcademicProgramResponse>('/api/academic-programs', data),
  updateProgram: (id: number, data: object) => axiosClient.put<AcademicProgramResponse>(`/api/academic-programs/${id}`, data),
  setProgramActive: (id: number, active: boolean) => axiosClient.patch<AcademicProgramResponse>(`/api/academic-programs/${id}/status`, { active }),
  academicYears: (params: Query) => axiosClient.get<PagedResponse<AcademicYearResponse>>('/api/academic-years', { params }),
  academicYear: (id: number) => axiosClient.get<AcademicYearResponse>(`/api/academic-years/${id}`),
  createAcademicYear: (data: object) => axiosClient.post<AcademicYearResponse>('/api/academic-years', data),
  updateAcademicYear: (id: number, data: object) => axiosClient.put<AcademicYearResponse>(`/api/academic-years/${id}`, data),
  setCurrentYear: (id: number) => axiosClient.patch<AcademicYearResponse>(`/api/academic-years/${id}/current`),
  semesters: (params: Query) => axiosClient.get<PagedResponse<SemesterResponse>>('/api/semesters', { params }),
  semester: (id: number) => axiosClient.get<SemesterResponse>(`/api/semesters/${id}`),
  createSemester: (data: object) => axiosClient.post<SemesterResponse>('/api/semesters', data),
  updateSemester: (id: number, data: object) => axiosClient.put<SemesterResponse>(`/api/semesters/${id}`, data),
  subjects: (params: Query) => axiosClient.get<PagedResponse<SubjectResponse>>('/api/subjects', { params }),
  subject: (id: number) => axiosClient.get<SubjectResponse>(`/api/subjects/${id}`),
  createSubject: (data: object) => axiosClient.post<SubjectResponse>('/api/subjects', data),
  updateSubject: (id: number, data: object) => axiosClient.put<SubjectResponse>(`/api/subjects/${id}`, data),
  setSubjectActive: (id: number, active: boolean) => axiosClient.patch<SubjectResponse>(`/api/subjects/${id}/status`, { active }),
  programSubjects: (programId: number, semesterNumber?: number) =>
    axiosClient.get<ProgramSubjectResponse[]>('/api/program-subjects', { params: { programId, semesterNumber } }),
  assignProgramSubject: (data: object) => axiosClient.post<ProgramSubjectResponse>('/api/program-subjects', data),
  updateProgramSubject: (id: number, data: object) => axiosClient.put<ProgramSubjectResponse>(`/api/program-subjects/${id}`, data),
  removeProgramSubject: (id: number) => axiosClient.delete(`/api/program-subjects/${id}`),
  students: (params: Query) =>
    axiosClient.get<PagedResponse<StudentResponse>>('/api/students', { params }),
  studentMe: () => axiosClient.get<StudentResponse>('/api/students/me'),
  student: (id: number) => axiosClient.get<StudentResponse>(`/api/students/${id}`),
  createStudent: (data: object) => axiosClient.post<StudentResponse>('/api/students', data),
  updateStudent: (id: number, data: object) => axiosClient.put<StudentResponse>(`/api/students/${id}`, data),
  setStudentStatus: (id: number, status: string) => axiosClient.patch<StudentResponse>(`/api/students/${id}/status`, null, { params: { status } }),
  guardians: (studentId: number) => axiosClient.get<GuardianResponse[]>(`/api/students/${studentId}/guardians`),
  addGuardian: (studentId: number, data: object) => axiosClient.post<GuardianResponse>(`/api/students/${studentId}/guardians`, data),
  updateGuardian: (studentId: number, guardianId: number, data: object) =>
    axiosClient.put<GuardianResponse>(`/api/students/${studentId}/guardians/${guardianId}`, data),
  removeGuardian: (studentId: number, guardianId: number) => axiosClient.delete(`/api/students/${studentId}/guardians/${guardianId}`),
  enrollments: (studentId: number) => axiosClient.get<EnrollmentResponse[]>(`/api/students/${studentId}/enrollments`),
  addEnrollment: (studentId: number, data: object) => axiosClient.post<EnrollmentResponse>(`/api/students/${studentId}/enrollments`, data),
  updateEnrollment: (studentId: number, enrollmentId: number, data: object) =>
    axiosClient.put<EnrollmentResponse>(`/api/students/${studentId}/enrollments/${enrollmentId}`, data),
  faculty: (params: Query) =>
    axiosClient.get<PagedResponse<FacultyResponse>>('/api/faculty', { params }),
  facultyMe: () => axiosClient.get<FacultyResponse>('/api/faculty/me'),
  facultyProfile: (id: number) => axiosClient.get<FacultyResponse>(`/api/faculty/${id}`),
  createFaculty: (data: object) => axiosClient.post<FacultyResponse>('/api/faculty', data),
  updateFaculty: (id: number, data: object) => axiosClient.put<FacultyResponse>(`/api/faculty/${id}`, data),
  setFacultyStatus: (id: number, status: string) => axiosClient.patch<FacultyResponse>(`/api/faculty/${id}/status`, null, { params: { status } }),
  facultySubjects: (id: number, academicYearId?: number) =>
    axiosClient.get<FacultySubjectResponse[]>(`/api/faculty/${id}/subjects`, { params: { academicYearId } }),
  assignFacultySubject: (id: number, data: object) => axiosClient.post<FacultySubjectResponse>(`/api/faculty/${id}/subjects`, data),
  updateFacultySubject: (id: number, assignmentId: number, data: object) =>
    axiosClient.put<FacultySubjectResponse>(`/api/faculty/${id}/subjects/${assignmentId}`, data),
  removeFacultySubject: (id: number, assignmentId: number) => axiosClient.delete(`/api/faculty/${id}/subjects/${assignmentId}`),
  facultyAvailability: (id: number, academicYearId?: number) =>
    axiosClient.get<FacultyAvailabilityResponse[]>(`/api/faculty/${id}/availability`, { params: { academicYearId } }),
  addFacultyAvailability: (id: number, data: object) => axiosClient.post<FacultyAvailabilityResponse>(`/api/faculty/${id}/availability`, data),
  updateFacultyAvailability: (id: number, availabilityId: number, data: object) =>
    axiosClient.put<FacultyAvailabilityResponse>(`/api/faculty/${id}/availability/${availabilityId}`, data),
  removeFacultyAvailability: (id: number, availabilityId: number) => axiosClient.delete(`/api/faculty/${id}/availability/${availabilityId}`),
}
