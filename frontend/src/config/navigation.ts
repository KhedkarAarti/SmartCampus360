import {
  Activity,
  Award,
  BarChart3,
  BookOpen,
  Briefcase,
  Building2,
  CalendarClock,
  ClipboardCheck,
  CreditCard,
  FileSpreadsheet,
  GraduationCap,
  LayoutDashboard,
  Megaphone,
  Shield,
  Sparkles,
  Users,
  type LucideIcon,
} from 'lucide-react'
import { ROLE_DASHBOARD_PATHS, type UserRole } from '@/types/auth'

export interface NavItem {
  label: string
  to: string
  icon: LucideIcon
}

export interface RoleModuleSummary {
  title: string
  description: string
  phase: string
  icon: LucideIcon
}

export interface RoleDashboardConfig {
  role: UserRole
  title: string
  subtitle: string
  navItems: NavItem[]
  modules: RoleModuleSummary[]
}

export const ROLE_DASHBOARD_CONFIGS: Record<UserRole, RoleDashboardConfig> = {
  SUPER_ADMIN: {
    role: 'SUPER_ADMIN',
    title: 'Super Admin Workspace',
    subtitle: 'System-wide governance, role control, and institutional analytics',
    navItems: [
      { label: 'Overview', to: ROLE_DASHBOARD_PATHS.SUPER_ADMIN, icon: LayoutDashboard },
      { label: 'Users & Roles', to: '/super-admin/users', icon: Shield },
      { label: 'Departments', to: '/departments', icon: Building2 },
      { label: 'Programs', to: '/academic-programs', icon: GraduationCap },
      { label: 'Academic Years', to: '/academic-years', icon: CalendarClock },
      { label: 'Semesters', to: '/semesters', icon: CalendarClock },
      { label: 'Subjects', to: '/subjects', icon: BookOpen },
      { label: 'Program Subjects', to: '/program-subjects', icon: BookOpen },
      { label: 'Students', to: '/students', icon: Users },
      { label: 'Faculty', to: '/faculty', icon: Award },
      { label: 'Attendance', to: '/attendance', icon: ClipboardCheck },
      { label: 'Risk Intelligence', to: '/risk-intelligence', icon: Sparkles },
      { label: 'Timetables', to: '/timetables', icon: CalendarClock },
      { label: 'Examinations', to: '/examinations', icon: FileSpreadsheet },
      { label: 'Library', to: '/library', icon: BookOpen },
      { label: 'Fees', to: '/fees', icon: CreditCard },
      { label: 'Placements', to: '/placement', icon: Briefcase },
      { label: 'Companies', to: '/placement/companies', icon: Building2 },
      { label: 'Job Postings', to: '/placement/jobs', icon: Briefcase },
      { label: 'Placement Drives', to: '/placement/drives', icon: CalendarClock },
      { label: 'Applications', to: '/placement/applications', icon: ClipboardCheck },
      { label: 'Placement Results', to: '/placement/results', icon: Award },
      { label: 'Placement Analytics', to: '/placement/analytics', icon: BarChart3 },
      { label: 'System Status', to: '/system-status', icon: Activity },
    ],
    modules: [
      {
        title: 'User & Role Administration',
        description: 'Review role assignments and manage eligible system account access.',
        phase: 'Phase 4',
        icon: Shield,
      },
      {
        title: 'Smart Admin Analytics',
        description: 'Institution-wide student, faculty, attendance, and placement metrics.',
        phase: 'Phase 12',
        icon: BarChart3,
      },
      {
        title: 'Student Risk Intelligence',
        description: 'Review explainable rule-based assessments using attendance and exam data.',
        phase: 'Phase 10',
        icon: Sparkles,
      },
      {
        title: 'Campus Announcements',
        description: 'Broadcast high-priority notifications across departments.',
        phase: 'Phase 12',
        icon: Megaphone,
      },
    ],
  },
  COLLEGE_ADMIN: {
    role: 'COLLEGE_ADMIN',
    title: 'College Admin Workspace',
    subtitle: 'Academic operations, departments, timetables, and campus coordination',
    navItems: [
      { label: 'Overview', to: ROLE_DASHBOARD_PATHS.COLLEGE_ADMIN, icon: LayoutDashboard },
      { label: 'Departments', to: '/departments', icon: Building2 },
      { label: 'Programs', to: '/academic-programs', icon: GraduationCap },
      { label: 'Academic Years', to: '/academic-years', icon: CalendarClock },
      { label: 'Semesters', to: '/semesters', icon: CalendarClock },
      { label: 'Subjects', to: '/subjects', icon: BookOpen },
      { label: 'Program Subjects', to: '/program-subjects', icon: BookOpen },
      { label: 'Students', to: '/students', icon: Users },
      { label: 'Faculty', to: '/faculty', icon: Award },
      { label: 'Attendance', to: '/attendance', icon: ClipboardCheck },
      { label: 'Risk Intelligence', to: '/risk-intelligence', icon: Sparkles },
      { label: 'Timetables', to: '/timetables', icon: CalendarClock },
      { label: 'Examinations', to: '/examinations', icon: FileSpreadsheet },
      { label: 'Library', to: '/library', icon: BookOpen },
      { label: 'Fees', to: '/fees', icon: CreditCard },
      { label: 'Placements', to: '/placement', icon: Briefcase },
      { label: 'Companies', to: '/placement/companies', icon: Building2 },
      { label: 'Job Postings', to: '/placement/jobs', icon: Briefcase },
      { label: 'Placement Drives', to: '/placement/drives', icon: CalendarClock },
      { label: 'Applications', to: '/placement/applications', icon: ClipboardCheck },
      { label: 'Placement Results', to: '/placement/results', icon: Award },
      { label: 'Placement Analytics', to: '/placement/analytics', icon: BarChart3 },
      { label: 'System Status', to: '/system-status', icon: Activity },
    ],
    modules: [
      {
        title: 'Student & Faculty Records',
        description: 'Manage student admissions, faculty profiles, and department allocations.',
        phase: 'Phase 6',
        icon: Users,
      },
      {
        title: 'Smart Timetable & Classrooms',
        description: 'Generate conflict-free schedules and allocate classrooms.',
        phase: 'Phase 7',
        icon: CalendarClock,
      },
      {
        title: 'Policy RAG Assistant',
        description: 'Upload college PDFs and policy documents for AI Q&A with citations.',
        phase: 'Phase 11',
        icon: Sparkles,
      },
      {
        title: 'Department Analytics',
        description: 'Track academic performance and attendance statistics across departments.',
        phase: 'Phase 12',
        icon: BarChart3,
      },
    ],
  },
  HOD: {
    role: 'HOD',
    title: 'Department HOD Workspace',
    subtitle: 'Department oversight, subject allocation, attendance, and risk alerts',
    navItems: [
      { label: 'Overview', to: ROLE_DASHBOARD_PATHS.HOD, icon: LayoutDashboard },
      { label: 'Departments', to: '/departments', icon: Building2 },
      { label: 'Programs', to: '/academic-programs', icon: GraduationCap },
      { label: 'Academic Years', to: '/academic-years', icon: CalendarClock },
      { label: 'Semesters', to: '/semesters', icon: CalendarClock },
      { label: 'Subjects', to: '/subjects', icon: BookOpen },
      { label: 'Program Subjects', to: '/program-subjects', icon: BookOpen },
      { label: 'Students', to: '/students', icon: Users },
      { label: 'Faculty', to: '/faculty', icon: Award },
      { label: 'Attendance', to: '/attendance', icon: ClipboardCheck },
      { label: 'Risk Intelligence', to: '/risk-intelligence', icon: Sparkles },
      { label: 'Timetables', to: '/timetables', icon: CalendarClock },
      { label: 'Examinations', to: '/examinations', icon: FileSpreadsheet },
      { label: 'Placements', to: '/placement', icon: Briefcase },
      { label: 'Placement Activity', to: '/placement/applications', icon: ClipboardCheck },
      { label: 'Placement Results', to: '/placement/results', icon: Award },
      { label: 'Placement Analytics', to: '/placement/analytics', icon: BarChart3 },
      { label: 'System Status', to: '/system-status', icon: Activity },
    ],
    modules: [
      {
        title: 'Department Faculty & Subjects',
        description: 'Assign subjects to faculty and monitor teaching availability.',
        phase: 'Phase 6',
        icon: Building2,
      },
      {
        title: 'Attendance & Shortage Alerts',
        description: 'Review department attendance percentages and shortage notifications.',
        phase: 'Phase 7',
        icon: ClipboardCheck,
      },
      {
        title: 'Academic Risk Predictions',
        description: 'Inspect explainable ML risk classifications for department students.',
        phase: 'Phase 10',
        icon: Sparkles,
      },
      {
        title: 'Exam Performance Reports',
        description: 'Monitor semester examination results across department subjects.',
        phase: 'Phase 8',
        icon: FileSpreadsheet,
      },
    ],
  },
  FACULTY: {
    role: 'FACULTY',
    title: 'Faculty Workspace',
    subtitle: 'Dynamic QR attendance sessions, schedules, marks, and mentoring',
    navItems: [
      { label: 'Overview', to: ROLE_DASHBOARD_PATHS.FACULTY, icon: LayoutDashboard },
      { label: 'My Faculty Profile', to: '/faculty', icon: Award },
      { label: 'Attendance', to: '/attendance', icon: ClipboardCheck },
      { label: 'Risk Intelligence', to: '/risk-intelligence', icon: Sparkles },
      { label: 'Timetable', to: '/timetables', icon: CalendarClock },
      { label: 'Examinations', to: '/examinations', icon: FileSpreadsheet },
      { label: 'Library', to: '/library', icon: BookOpen },
      { label: 'Placements', to: '/placement', icon: Briefcase },
      { label: 'Placement Activity', to: '/placement/applications', icon: ClipboardCheck },
      { label: 'Placement Results', to: '/placement/results', icon: Award },
      { label: 'System Status', to: '/system-status', icon: Activity },
    ],
    modules: [
      {
        title: 'Dynamic QR Attendance',
        description: 'Start live attendance sessions with rotating QR verification.',
        phase: 'Phase 7',
        icon: ClipboardCheck,
      },
      {
        title: 'Teaching Timetable',
        description: 'View assigned subjects, lecture slots, and classroom locations.',
        phase: 'Phase 7',
        icon: CalendarClock,
      },
      {
        title: 'Marks & Assessments',
        description: 'Enter and publish subject-wise examination marks.',
        phase: 'Phase 8',
        icon: FileSpreadsheet,
      },
      {
        title: 'Student Risk Insights',
        description: 'Identify at-risk students early via explainable ML indicators.',
        phase: 'Phase 10',
        icon: Sparkles,
      },
    ],
  },
  STUDENT: {
    role: 'STUDENT',
    title: 'Student Portal',
    subtitle: 'Attendance, timetable, results, fees, placements, and AI Campus Assistant',
    navItems: [
      { label: 'Overview', to: ROLE_DASHBOARD_PATHS.STUDENT, icon: LayoutDashboard },
      { label: 'My Student Profile', to: '/students', icon: GraduationCap },
      { label: 'Attendance', to: '/attendance', icon: ClipboardCheck },
      { label: 'Risk Intelligence', to: '/risk-intelligence', icon: Sparkles },
      { label: 'My Timetable', to: '/timetables', icon: CalendarClock },
      { label: 'Examinations', to: '/examinations', icon: FileSpreadsheet },
      { label: 'Library', to: '/library', icon: BookOpen },
      { label: 'Fees', to: '/fees', icon: CreditCard },
      { label: 'Job Opportunities', to: '/placement/opportunities', icon: Briefcase },
      { label: 'My Applications', to: '/placement/my-applications', icon: ClipboardCheck },
      { label: 'Placement Results', to: '/placement/results', icon: Award },
      { label: 'System Status', to: '/system-status', icon: Activity },
    ],
    modules: [
      {
        title: 'QR Attendance & History',
        description: 'Mark attendance via QR scan and track subject-wise percentages.',
        phase: 'Phase 7',
        icon: ClipboardCheck,
      },
      {
        title: 'Timetable & Exam Results',
        description: 'View class schedules, exam dates, and published marksheets.',
        phase: 'Phase 7–8',
        icon: GraduationCap,
      },
      {
        title: 'Library, Fees & Placements',
        description: 'Check borrowed books, pending fees, and eligible job drives.',
        phase: 'Phase 8–9',
        icon: Award,
      },
      {
        title: 'AI Campus Assistant',
        description: 'Ask college FAQ and policy questions with cited sources.',
        phase: 'Phase 11',
        icon: Sparkles,
      },
    ],
  },
  LIBRARIAN: {
    role: 'LIBRARIAN',
    title: 'Library Management Workspace',
    subtitle: 'Catalog control, book issue/return workflows, due dates, and fines',
    navItems: [
      { label: 'Overview', to: ROLE_DASHBOARD_PATHS.LIBRARIAN, icon: LayoutDashboard },
      { label: 'Library', to: '/library', icon: BookOpen },
      { label: 'System Status', to: '/system-status', icon: Activity },
    ],
    modules: [
      {
        title: 'Book Catalog Management',
        description: 'Add, update, search, and track available library inventory.',
        phase: 'Phase 8',
        icon: BookOpen,
      },
      {
        title: 'Issue & Return Transactions',
        description: 'Issue books to students, track due dates, and process returns.',
        phase: 'Phase 8',
        icon: ClipboardCheck,
      },
      {
        title: 'Overdue Fines & Reminders',
        description: 'Automatically calculate late fines and send due notifications.',
        phase: 'Phase 8 & 12',
        icon: Megaphone,
      },
    ],
  },
  ACCOUNTANT: {
    role: 'ACCOUNTANT',
    title: 'Accounts & Fees Workspace',
    subtitle: 'Fee structures, student payment records, dues, and financial reminders',
    navItems: [
      { label: 'Overview', to: ROLE_DASHBOARD_PATHS.ACCOUNTANT, icon: LayoutDashboard },
      { label: 'Fees', to: '/fees', icon: CreditCard },
      { label: 'System Status', to: '/system-status', icon: Activity },
    ],
    modules: [
      {
        title: 'Fee Structures',
        description: 'Configure department and semester fee schedules.',
        phase: 'Phase 8',
        icon: CreditCard,
      },
      {
        title: 'Student Fee Records & Payments',
        description: 'Record fee payments and monitor cleared vs. pending balances.',
        phase: 'Phase 8',
        icon: FileSpreadsheet,
      },
      {
        title: 'Pending Fee Alerts',
        description: 'Trigger automated reminders for overdue student installments.',
        phase: 'Phase 12',
        icon: Megaphone,
      },
    ],
  },
  PLACEMENT_OFFICER: {
    role: 'PLACEMENT_OFFICER',
    title: 'Training & Placement Workspace',
    subtitle: 'Recruiter management, job drives, eligibility screening, and placement stats',
    navItems: [
      { label: 'Overview', to: ROLE_DASHBOARD_PATHS.PLACEMENT_OFFICER, icon: LayoutDashboard },
      { label: 'Placement Dashboard', to: '/placement', icon: BarChart3 },
      { label: 'Companies', to: '/placement/companies', icon: Building2 },
      { label: 'Job Postings', to: '/placement/jobs', icon: Briefcase },
      { label: 'Placement Drives', to: '/placement/drives', icon: CalendarClock },
      { label: 'Applications', to: '/placement/applications', icon: ClipboardCheck },
      { label: 'Eligibility Records', to: '/placement/eligibility', icon: Users },
      { label: 'Placement Results', to: '/placement/results', icon: Award },
      { label: 'Analytics', to: '/placement/analytics', icon: BarChart3 },
      { label: 'System Status', to: '/system-status', icon: Activity },
    ],
    modules: [
      {
        title: 'Companies & Job Drives',
        description: 'Register recruiting companies and publish eligible job openings.',
        phase: 'Phase 9',
        icon: Briefcase,
      },
      {
        title: 'Student Eligibility Screening',
        description: 'Match students to drives based on academic and attendance criteria.',
        phase: 'Phase 9',
        icon: Users,
      },
      {
        title: 'Placement Records & Alerts',
        description: 'Track placement offers and notify eligible students of drives.',
        phase: 'Phase 9 & 12',
        icon: Award,
      },
    ],
  },
}
