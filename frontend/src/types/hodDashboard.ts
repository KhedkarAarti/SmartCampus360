export interface HodDashboardResponse {
  departmentId: number
  departmentCode: string
  departmentName: string
  totalStudents: number
  activeStudents: number
  totalFaculty: number
  activeFaculty: number
  totalPrograms: number
  totalSubjects: number
  currentAcademicYear: {
    id: number
    yearCode: string
    startDate: string
    endDate: string
  } | null
  currentSemesters: {
    id: number
    programId: number
    programName: string
    semesterNumber: number
    name: string
    status: string
    startDate: string
    endDate: string
  }[]
  studentsByProgram: {
    programId: number
    programName: string
    studentCount: number
  }[]
  studentsBySemester: {
    programId: number
    programName: string
    semesterId: number | null
    semesterName: string | null
    semesterNumber: number | null
    studentCount: number
  }[]
}
