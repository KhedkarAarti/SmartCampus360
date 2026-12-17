export interface PagedResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
  first: boolean
  last: boolean
}

export interface DepartmentResponse {
  id: number
  code: string
  name: string
  description?: string
  active: boolean
  headUserId?: number
  headUserName?: string
}

export interface AcademicProgramResponse {
  id: number
  code: string
  name: string
  departmentId: number
  departmentName: string
  degreeLevel: string
  durationYears: number
  totalSemesters: number
  active: boolean
}

export interface AcademicYearResponse {
  id: number
  yearCode: string
  startDate: string
  endDate: string
  current: boolean
  status: 'PLANNED' | 'ACTIVE' | 'COMPLETED' | 'ARCHIVED'
}

export interface SemesterResponse {
  id: number
  programId: number
  programCode: string
  programName: string
  departmentId: number
  departmentName: string
  academicYearId: number
  academicYearCode: string
  semesterNumber: number
  name: string
  startDate: string
  endDate: string
  status: 'UPCOMING' | 'ACTIVE' | 'COMPLETED'
}

export interface SubjectResponse {
  id: number
  departmentId: number
  departmentCode: string
  departmentName: string
  code: string
  name: string
  credits: number
  subjectType: string
  active: boolean
}

export interface ProgramSubjectResponse {
  id: number
  programId: number
  programCode: string
  programName: string
  subjectId: number
  subjectCode: string
  subjectName: string
  semesterNumber: number
  mandatory: boolean
}

export interface StudentResponse {
  id: number
  userId: number
  fullName: string
  email: string
  accountEnabled: boolean
  enrollmentNumber: string
  admissionDate: string
  admissionYear: number
  programId: number
  programName: string
  departmentId: number
  departmentName: string
  semesterId?: number
  semesterName?: string
  academicStatus: string
  dateOfBirth?: string
  gender?: string
  phone?: string
  addressLine1?: string
  addressLine2?: string
  city?: string
  state?: string
  postalCode?: string
}

export interface FacultyResponse {
  id: number
  userId: number
  fullName: string
  email: string
  accountEnabled: boolean
  employeeCode: string
  departmentId: number
  departmentName: string
  designation: string
  qualification?: string
  joiningDate: string
  employmentStatus: string
  phone?: string
}

export interface GuardianResponse {
  id: number
  fullName: string
  relationship: string
  phone: string
  email?: string
  occupation?: string
  primary: boolean
}

export interface EnrollmentResponse {
  id: number
  studentId: number
  programId: number
  programName: string
  academicYearId: number
  academicYearCode: string
  semesterId: number
  semesterNumber: number
  enrollmentDate: string
  status: string
  remarks?: string
}

export interface FacultySubjectResponse {
  id: number
  facultyId: number
  subjectId: number
  subjectCode: string
  subjectName: string
  academicYearId: number
  academicYearCode: string
  semesterId?: number
  semesterNumber?: number
  primary: boolean
}

export interface FacultyAvailabilityResponse {
  id: number
  facultyId: number
  academicYearId: number
  academicYearCode: string
  dayOfWeek: string
  startTime: string
  endTime: string
  available: boolean
  remarks?: string
}

export interface AdminDashboardResponse {
  totalStudents: number
  activeStudents: number
  totalFaculty: number
  activeFaculty: number
  totalDepartments: number
  totalAcademicPrograms: number
  totalUsers: number
  activeUsers: number
  studentsByDepartment: { departmentId: number; departmentName: string; studentCount: number }[]
  enrollmentsByAcademicYear: { academicYearId: number; academicYearCode: string; enrollmentCount: number }[]
  recentActivities: { type: string; recordId: number; label: string; createdAt: string }[]
}

export interface FacultyAvailabilityDashboardResponse {
  academicYearCode: string | null
  totalSlots: number
  availableSlots: number
  facultyWithAvailability: number
}
