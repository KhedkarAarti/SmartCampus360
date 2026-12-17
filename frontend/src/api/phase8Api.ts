import { axiosClient } from '@/api/axiosClient'
import type { PagedResponse } from '@/types/phase6'
import type {
  Book,
  BookCopy,
  BookIssue,
  Examination,
  ExaminationReport,
  EligibleFeeStudent,
  ExamRegistration,
  ExamResult,
  ExamSchedule,
  FeeReport,
  FeeLookups,
  FeeStructure,
  LibraryReport,
  LibraryBorrower,
  PaymentReceipt,
  StudentFee,
} from '@/types/phase8'

type Query = Record<string, string | number | boolean | undefined>

export const phase8Api = {
  examinations: (params: Query = {}) =>
    axiosClient.get<PagedResponse<Examination>>('/api/examinations', { params }),
  createExamination: (data: object) => axiosClient.post<Examination>('/api/examinations', data),
  updateExamination: (id: number, data: object) =>
    axiosClient.put<Examination>(`/api/examinations/${id}`, data),
  setExaminationActive: (id: number, active: boolean) =>
    axiosClient.patch<Examination>(`/api/examinations/${id}/active`, null, { params: { active } }),
  schedules: (id: number) => axiosClient.get<ExamSchedule[]>(`/api/examinations/${id}/schedules`),
  createSchedule: (id: number, data: object) =>
    axiosClient.post<ExamSchedule>(`/api/examinations/${id}/schedules`, data),
  updateSchedule: (id: number, scheduleId: number, data: object) =>
    axiosClient.put<ExamSchedule>(`/api/examinations/${id}/schedules/${scheduleId}`, data),
  cancelSchedule: (id: number, scheduleId: number) =>
    axiosClient.delete(`/api/examinations/${id}/schedules/${scheduleId}`),
  registrations: (id: number, params: Query = {}) =>
    axiosClient.get<PagedResponse<ExamRegistration>>(`/api/examinations/${id}/registrations`, { params }),
  registerStudent: (id: number, studentId: number) =>
    axiosClient.post<ExamRegistration>(`/api/examinations/${id}/registrations`, { studentId }),
  results: (id: number, params: Query = {}) =>
    axiosClient.get<PagedResponse<ExamResult>>(`/api/examinations/${id}/results`, { params }),
  recordResult: (id: number, data: object) =>
    axiosClient.post<ExamResult>(`/api/examinations/${id}/results`, data),
  updateResult: (id: number, data: object) =>
    axiosClient.put<ExamResult>(`/api/examinations/${id}/results`, data),
  publishExamination: (id: number) =>
    axiosClient.post<Examination>(`/api/examinations/${id}/publish`),
  myResults: (params: Query = {}) =>
    axiosClient.get<PagedResponse<ExamResult>>('/api/examinations/my-results', { params }),
  myRegistrations: (params: Query = {}) =>
    axiosClient.get<PagedResponse<ExamRegistration>>('/api/examinations/my-registrations', { params }),
  examReport: (examinationId?: number) =>
    axiosClient.get<ExaminationReport>('/api/examinations/reports', { params: { examinationId } }),

  books: (params: Query = {}) => axiosClient.get<PagedResponse<Book>>('/api/library/books', { params }),
  searchBooks: (params: Query = {}) => axiosClient.get<PagedResponse<Book>>('/api/library/search', { params }),
  createBook: (data: object) => axiosClient.post<Book>('/api/library/books', data),
  updateBook: (id: number, data: object) => axiosClient.put<Book>(`/api/library/books/${id}`, data),
  setBookActive: (id: number, active: boolean) =>
    axiosClient.patch<Book>(`/api/library/books/${id}/active`, null, { params: { active } }),
  bookCopies: (id: number) => axiosClient.get<BookCopy[]>(`/api/library/books/${id}/copies`),
  borrowers: (search?: string) =>
    axiosClient.get<LibraryBorrower[]>('/api/library/borrowers', { params: { search } }),
  addBookCopy: (id: number, data: object) =>
    axiosClient.post<BookCopy>(`/api/library/books/${id}/copies`, data),
  updateBookCopy: (bookId: number, copyId: number, status: string) =>
    axiosClient.patch<BookCopy>(`/api/library/books/${bookId}/copies/${copyId}`, { status }),
  issues: (params: Query = {}) => axiosClient.get<PagedResponse<BookIssue>>('/api/library/issues', { params }),
  issueBook: (data: object) => axiosClient.post<BookIssue>('/api/library/issues', data),
  returnBook: (id: number) => axiosClient.post<BookIssue>(`/api/library/issues/${id}/return`),
  markFinePaid: (id: number) => axiosClient.post<BookIssue>(`/api/library/issues/${id}/fine-payment`),
  myIssues: (params: Query = {}) =>
    axiosClient.get<PagedResponse<BookIssue>>('/api/library/my-issues', { params }),
  libraryReport: () => axiosClient.get<LibraryReport>('/api/library/reports'),

  feeStructures: (params: Query = {}) =>
    axiosClient.get<PagedResponse<FeeStructure>>('/api/fees/structures', { params }),
  feeStructure: (id: number) => axiosClient.get<FeeStructure>(`/api/fees/structures/${id}`),
  feeLookups: () => axiosClient.get<FeeLookups>('/api/fees/lookups'),
  eligibleFeeStudents: (structureId: number) =>
    axiosClient.get<EligibleFeeStudent[]>(`/api/fees/structures/${structureId}/eligible-students`),
  createFeeStructure: (data: object) => axiosClient.post<FeeStructure>('/api/fees/structures', data),
  updateFeeStructure: (id: number, data: object) =>
    axiosClient.put<FeeStructure>(`/api/fees/structures/${id}`, data),
  setFeeStructureActive: (id: number, active: boolean) =>
    axiosClient.patch<FeeStructure>(`/api/fees/structures/${id}/active`, null, { params: { active } }),
  studentFees: (params: Query = {}) =>
    axiosClient.get<PagedResponse<StudentFee>>('/api/fees/students', { params }),
  studentStatement: (studentId: number) =>
    axiosClient.get<StudentFee[]>(`/api/fees/students/${studentId}`),
  assignFee: (studentId: number, feeStructureId: number) =>
    axiosClient.post<StudentFee>(`/api/fees/students/${studentId}`, { feeStructureId }),
  recordFeePayment: (data: object) => axiosClient.post('/api/fees/payments', data),
  paymentReceipt: (id: number) =>
    axiosClient.get<PaymentReceipt>(`/api/fees/payments/${id}/receipt`),
  feeReport: () => axiosClient.get<FeeReport>('/api/fees/reports'),
}
