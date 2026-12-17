export const USER_ROLES = [
  'SUPER_ADMIN',
  'COLLEGE_ADMIN',
  'HOD',
  'FACULTY',
  'STUDENT',
  'LIBRARIAN',
  'ACCOUNTANT',
  'PLACEMENT_OFFICER',
] as const

export type UserRole = (typeof USER_ROLES)[number]

export const ROLE_LABELS: Record<UserRole, string> = {
  SUPER_ADMIN: 'Super Admin',
  COLLEGE_ADMIN: 'College Admin',
  HOD: 'Head of Department',
  FACULTY: 'Faculty',
  STUDENT: 'Student',
  LIBRARIAN: 'Librarian',
  ACCOUNTANT: 'Accountant',
  PLACEMENT_OFFICER: 'Placement Officer',
}

export const ROLE_DASHBOARD_PATHS: Record<UserRole, string> = {
  SUPER_ADMIN: '/dashboard/super-admin',
  COLLEGE_ADMIN: '/dashboard/college-admin',
  HOD: '/dashboard/hod',
  FACULTY: '/dashboard/faculty',
  STUDENT: '/dashboard/student',
  LIBRARIAN: '/dashboard/librarian',
  ACCOUNTANT: '/dashboard/accountant',
  PLACEMENT_OFFICER: '/dashboard/placement-officer',
}

export interface AuthUser {
  id: number
  email: string
  fullName: string
  role: UserRole
  departmentName?: string
}

export interface LoginRequest {
  email: string
  password: string
  role: UserRole
  rememberMe?: boolean
}

export interface LoginResponse {
  accessToken: string
  tokenType?: string
  expiresIn?: number
  user: AuthUser
}

export type AuthStatus = 'checking' | 'authenticated' | 'unauthenticated'

export interface AuthContextValue {
  user: AuthUser | null
  token: string | null
  status: AuthStatus
  isAuthenticated: boolean
  isSubmitting: boolean
  login: (payload: LoginRequest) => Promise<AuthUser>
  logout: () => Promise<void>
  clearSession: () => void
}
