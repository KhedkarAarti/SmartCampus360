import { axiosClient } from '@/api/axiosClient'
import type { PagedResponse } from '@/types/phase6'
import type {
  AttendanceAnalytics,
  AttendancePage,
  AttendanceRecord,
  AttendanceRecordPage,
  AttendanceSession,
  Classroom,
  QrAttendance,
  StudentAttendanceSummary,
  Timetable,
  TimetableConflict,
  TimetableEntry,
  TimetableEntryInput,
  TimetablePeriodInput,
} from '@/types/phase7'

type Query = Record<string, string | number | undefined>

export const phase7Api = {
  sessions: (params: Query) => axiosClient.get<AttendancePage>('/api/attendance/sessions', { params }),
  createSession: (data: object) => axiosClient.post<AttendanceSession>('/api/attendance/sessions', data),
  sessionStudents: (id: number) =>
    axiosClient.get<{ id: number; fullName: string; enrollmentNumber: string }[]>(`/api/attendance/sessions/${id}/students`),
  startSession: (id: number) => axiosClient.post<AttendanceSession>(`/api/attendance/sessions/${id}/start`),
  closeSession: (id: number) => axiosClient.post<AttendanceSession>(`/api/attendance/sessions/${id}/close`),
  cancelSession: (id: number) => axiosClient.post<AttendanceSession>(`/api/attendance/sessions/${id}/cancel`),
  qr: (id: number) => axiosClient.get<QrAttendance>(`/api/attendance/sessions/${id}/qr`),
  markAttendance: (qrPayload: string) => axiosClient.post<AttendanceRecord>('/api/attendance/mark', { qrPayload }),
  manualAttendance: (sessionId: number, data: object) =>
    axiosClient.post<AttendanceRecord>(`/api/attendance/sessions/${sessionId}/records`, data),
  records: (params: Query) =>
    axiosClient.get<AttendanceRecordPage>('/api/attendance/records', { params }),
  updateRecord: (id: number, data: object) =>
    axiosClient.put<AttendanceRecord>(`/api/attendance/records/${id}`, data),
  analytics: (semesterId?: number) =>
    axiosClient.get<AttendanceAnalytics>('/api/attendance/analytics', { params: { semesterId } }),
  studentSummary: (studentId: number) =>
    axiosClient.get<StudentAttendanceSummary>(`/api/attendance/students/${studentId}`),
  timetables: (params: Query = {}) => axiosClient.get<Timetable[]>('/api/timetables', { params }),
  myTimetable: () => axiosClient.get<Timetable[]>('/api/timetables/me'),
  timetable: (id: number) => axiosClient.get<Timetable>(`/api/timetables/${id}`),
  createTimetable: (data: object) => axiosClient.post<Timetable>('/api/timetables', data),
  generateTimetable: (data: object) => axiosClient.post<Timetable>('/api/timetables/generate', data),
  updatePeriods: (id: number, data: TimetablePeriodInput[]) =>
    axiosClient.put<Timetable>(`/api/timetables/${id}/periods`, data),
  approveTimetable: (id: number) => axiosClient.post<Timetable>(`/api/timetables/${id}/approve`),
  timetableEntries: (id: number) => axiosClient.get<TimetableEntry[]>(`/api/timetables/${id}/entries`),
  addTimetableEntry: (id: number, data: TimetableEntryInput) =>
    axiosClient.post<TimetableEntry>(`/api/timetables/${id}/entries`, data),
  updateTimetableEntry: (id: number, entryId: number, data: TimetableEntryInput) =>
    axiosClient.put<TimetableEntry>(`/api/timetables/${id}/entries/${entryId}`, data),
  deleteTimetableEntry: (id: number, entryId: number) =>
    axiosClient.delete(`/api/timetables/${id}/entries/${entryId}`),
  checkConflict: (timetableId: number, entry: TimetableEntryInput) =>
    axiosClient.post<TimetableConflict>('/api/timetables/conflicts', { timetableId, entry }),
  facultyTimetable: (facultyId: number) =>
    axiosClient.get<Timetable[]>(`/api/timetables/faculty/${facultyId}`),
  classroomTimetable: (classroomId: number) =>
    axiosClient.get<Timetable[]>(`/api/timetables/classrooms/${classroomId}`),
  classrooms: () => axiosClient.get<Classroom[]>('/api/classrooms'),
  faculty: (params: Query = {}) =>
    axiosClient.get<PagedResponse<{ id: number; fullName: string }>>('/api/faculty', { params }),
}
