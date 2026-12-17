import type { PagedResponse } from '@/types/phase6'

export type AttendanceStatus = 'PRESENT' | 'ABSENT' | 'LATE' | 'EXCUSED'
export type AttendanceSessionStatus = 'SCHEDULED' | 'ACTIVE' | 'CLOSED' | 'CANCELLED'
export type TimetableStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED'
export type TimetableSlotType = 'LECTURE' | 'LAB' | 'TUTORIAL' | 'BREAK'
export type DayOfWeek = 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY'

export interface AttendanceSession {
  id: number
  sessionCode: string
  programId: number
  programName: string
  semesterId: number
  semesterNumber: number
  subjectId: number
  subjectCode: string
  subjectName: string
  facultyId: number
  facultyName: string
  classroomId?: number
  classroomName?: string
  sessionDate: string
  startTime: string
  endTime?: string
  status: AttendanceSessionStatus
  qrExpiresAt?: string
  presentCount: number
  absentCount: number
}

export interface AttendanceRecord {
  id: number
  sessionId: number
  studentId: number
  studentName: string
  enrollmentNumber: string
  subjectId: number
  subjectName: string
  sessionDate: string
  startTime: string
  status: AttendanceStatus
  markedAt: string
  source: string
  remarks?: string
}

export interface QrAttendance {
  sessionCode: string
  token: string
  imageDataUrl: string
  expiresAt: string
}

export interface StudentAttendanceSummary {
  studentId: number
  studentName: string
  enrollmentNumber: string
  requiredThresholdPercentage: number
  classesConducted: number
  classesAttended: number
  attendancePercentage: number
  additionalConsecutiveClassesToReachThreshold: number
  atRisk: boolean
}

export interface AttendanceAnalytics {
  requiredThresholdPercentage: number
  totalClassesConducted: number
  presentCount: number
  absentCount: number
  overallAttendancePercentage: number
  subjects: { subjectId: number; subjectName: string; classesConducted: number; presentRecords: number; absentRecords: number; attendancePercentage: number }[]
  students: StudentAttendanceSummary[]
  departments: { departmentId: number; departmentName: string; sessionsConducted: number; presentRecords: number; absentRecords: number; attendancePercentage: number }[]
}

export interface TimetablePeriod {
  id: number
  dayOfWeek: DayOfWeek
  periodNumber: number
  label: string
  startTime: string
  endTime: string
  slotType: TimetableSlotType
}

export interface TimetableEntry {
  id: number
  timetableId: number
  periodId?: number
  subjectId: number
  subjectCode: string
  subjectName: string
  facultyId: number
  facultyName: string
  classroomId: number
  classroomName: string
  dayOfWeek: DayOfWeek
  periodNumber?: number
  periodLabel?: string
  startTime: string
  endTime: string
  slotType: TimetableSlotType
}

export interface Timetable {
  id: number
  programId: number
  programName: string
  semesterId: number
  semesterNumber: number
  academicYearId: number
  academicYearCode: string
  title: string
  versionNumber: number
  status: TimetableStatus
  effectiveFrom: string
  effectiveTo?: string
  periods: TimetablePeriod[]
  entries: TimetableEntry[]
}

export interface Classroom {
  id: number
  roomNumber: string
  roomName?: string
  buildingName: string
  floorNumber: number
  capacity: number
  roomType: string
  available: boolean
}

export type TimetablePeriodInput = Omit<TimetablePeriod, 'id'>
export type TimetableEntryInput = {
  subjectId: number
  facultyId: number
  classroomId: number
  periodId: number
  slotType: Exclude<TimetableSlotType, 'BREAK'>
}

export type TimetableConflict = { hasConflict: boolean; conflicts: string[] }

export type AttendancePage = PagedResponse<AttendanceSession>
export type AttendanceRecordPage = PagedResponse<AttendanceRecord>
