import type { PagedResponse } from '@/types/phase6'

export type ExamType = 'INTERNAL' | 'PRACTICAL' | 'SEMESTER' | 'SUPPLEMENTARY'
export type ExaminationStatus = 'PLANNED' | 'SCHEDULED' | 'ONGOING' | 'COMPLETED' | 'PUBLISHED'
export type BookCopyStatus = 'AVAILABLE' | 'ISSUED' | 'RESERVED' | 'LOST' | 'DAMAGED'
export type BookIssueStatus = 'ISSUED' | 'RETURNED' | 'OVERDUE' | 'LOST'
export type FeeCategory = 'TUITION' | 'EXAM' | 'HOSTEL' | 'LIBRARY' | 'TRANSPORT' | 'LAB' | 'OTHER'
export type FeeStatus = 'PENDING' | 'PARTIALLY_PAID' | 'PAID' | 'OVERDUE' | 'WAIVED'
export type PaymentMethod = 'UPI' | 'NET_BANKING' | 'CARD_GATEWAY' | 'CHALLAN' | 'CASH'

export interface Examination {
  id: number
  name: string
  examCode: string
  examType: ExamType
  academicYearId: number
  academicYear: string
  semesterId: number
  semesterNumber: number
  programId: number
  programName: string
  departmentId: number
  departmentName: string
  startDate: string
  endDate: string
  status: ExaminationStatus
  active: boolean
}

export interface ExamSchedule {
  id: number
  examinationId: number
  subjectId: number
  subjectCode: string
  subjectName: string
  classroomId: number
  classroomName: string
  seatingCapacity: number
  examDate: string
  startTime: string
  endTime: string
  maxMarks: number
  passingMarks: number
  registrationCount: number
  status: 'SCHEDULED' | 'COMPLETED' | 'CANCELLED'
}

export interface ExamRegistration {
  id: number
  examinationName: string
  examCode: string
  studentId: number
  studentName: string
  enrollmentNumber: string
  seatNumber?: string
  status: string
}

export interface ExamResult {
  id: number
  examinationName: string
  scheduleId: number
  subjectName: string
  studentId: number
  studentName: string
  enrollmentNumber: string
  marksObtained: number
  maxMarks: number
  percentage: number
  resultStatus: 'PASS' | 'FAIL' | 'ABSENT' | 'WITHHELD'
  remarks?: string
  published: boolean
}

export interface ExaminationReport {
  examinations: number
  registeredStudents: number
  results: number
  passed: number
  failed: number
  averagePercentage: number
  subjectPerformance: {
    subjectId: number
    subjectCode: string
    subjectName: string
    resultCount: number
    passed: number
    failed: number
    averagePercentage: number
  }[]
  studentPerformance: {
    studentId: number
    studentName: string
    enrollmentNumber: string
    resultCount: number
    passed: number
    averagePercentage: number
  }[]
}

export interface Book {
  id: number
  isbn: string
  title: string
  author: string
  publisher?: string
  category: string
  publicationYear?: number
  edition?: string
  active: boolean
  totalCopies: number
  availableCopies: number
  issuedCopies: number
}

export interface BookCopy {
  id: number
  bookId: number
  accessionNumber: string
  shelfLocation?: string
  status: BookCopyStatus
}

export interface LibraryBorrower {
  userId: number
  name: string
  identifier: string
  role: 'STUDENT' | 'FACULTY'
}

export interface BookIssue {
  id: number
  copyId: number
  accessionNumber: string
  isbn: string
  title: string
  borrowerUserId: number
  borrowerName: string
  borrowerRole: 'STUDENT' | 'FACULTY'
  issuedByUserId?: number
  issueDate: string
  dueDate: string
  returnDate?: string | null
  status: BookIssueStatus
  fineAmount: number
  finePaid: boolean
  overdue: boolean
}

export interface LibraryReport {
  titles: number
  totalCopies: number
  availableCopies: number
  issuedCopies: number
  overdueIssues: number
  finesCollected: number
  finesPending: number
}

export interface FeeStructure {
  id: number
  programId: number
  programName: string
  academicYearId: number
  academicYear: string
  semesterNumber: number
  feeCategory: FeeCategory
  title: string
  amount: number
  dueDate: string
  applicableStudentCategory: string
  active: boolean
}

export interface FeeLookups {
  programs: { id: number; code: string; name: string }[]
  academicYears: { id: number; yearCode: string; startDate: string; endDate: string }[]
}

export interface EligibleFeeStudent {
  id: number
  fullName: string
  enrollmentNumber: string
  category: string
}

export interface StudentFee {
  id: number
  studentId: number
  studentName: string
  enrollmentNumber: string
  structureId: number
  feeTitle: string
  category: FeeCategory
  programName: string
  academicYear: string
  semesterNumber: number
  totalAmount: number
  amountPaid: number
  outstandingBalance: number
  dueDate: string
  status: FeeStatus
  payments: FeePayment[]
}

export interface FeePayment {
  id: number
  paymentReference: string
  amount: number
  paymentMethod: PaymentMethod
  status: string
  paidAt: string
  recordedBy?: string
}

export interface PaymentReceipt {
  receiptNumber: string
  studentName: string
  enrollmentNumber: string
  feeTitle: string
  amount: number
  paymentMethod: PaymentMethod
  paidAt: string
  paymentReference: string
  recordedBy?: string
}

export interface FeeReport {
  totalAssigned: number
  totalCollected: number
  totalPending: number
  totalOverdue: number
  programCollections: {
    programId: number
    programName: string
    assigned: number
    collected: number
    outstanding: number
  }[]
}

export type Phase8Paged<T> = PagedResponse<T>
