import { Activity, LogIn } from 'lucide-react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from '@/auth/AuthContext'
import { ProtectedRoute } from '@/auth/ProtectedRoute'
import { RoleGuard } from '@/auth/RoleGuard'
import { useAuth } from '@/auth/useAuth'
import { AppShell } from '@/components/layout/AppShell'
import { Badge } from '@/components/ui/Badge'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import { ENV } from '@/config/env'
import type { NavItem } from '@/config/navigation'
import { AccountantDashboardPage } from '@/pages/dashboards/AccountantDashboardPage'
import { FacultyDashboardPage } from '@/pages/dashboards/FacultyDashboardPage'
import { HodDashboardPage } from '@/pages/dashboards/HodDashboardPage'
import { LibrarianDashboardPage } from '@/pages/dashboards/LibrarianDashboardPage'
import { PlacementOfficerDashboardPage } from '@/pages/dashboards/PlacementOfficerDashboardPage'
import { StudentDashboardPage } from '@/pages/dashboards/StudentDashboardPage'
import { AdminDashboardPage } from '@/pages/dashboards/AdminDashboardPage'
import { CollegeAdminDashboardPage } from '@/pages/dashboards/CollegeAdminDashboardPage'
import { Phase6ResourcePage } from '@/pages/phase6/Phase6ResourcePage'
import { StudentProfilePage } from '@/pages/phase6/StudentProfilePage'
import { FacultyProfilePage } from '@/pages/phase6/FacultyProfilePage'
import { AttendancePage } from '@/pages/phase7/AttendancePage'
import { TimetablePage } from '@/pages/phase7/TimetablePage'
import { ExaminationsPage } from '@/pages/phase8/ExaminationsPage'
import { LibraryPage } from '@/pages/phase8/LibraryPage'
import { FeesPage } from '@/pages/phase8/FeesPage'
import { PlacementPage } from '@/pages/phase9/PlacementPage'
import { RiskIntelligencePage } from '@/pages/phase10/RiskIntelligencePage'
import { SuperAdminUsersPage } from '@/pages/superAdmin/SuperAdminUsersPage'
import { LoginPage } from '@/pages/LoginPage'
import { NotFoundPage } from '@/pages/NotFoundPage'
import { SetupStatusPage } from '@/pages/SetupStatusPage'
import { UnauthorizedPage } from '@/pages/UnauthorizedPage'
import { ROLE_DASHBOARD_PATHS } from '@/types/auth'

const PUBLIC_NAV_ITEMS: NavItem[] = [
  { label: 'Sign In', to: '/login', icon: LogIn },
  { label: 'System Status', to: '/system-status', icon: Activity },
]

function RootRedirect() {
  const { status, isAuthenticated, user } = useAuth()

  if (status === 'checking') {
    return (
      <div className="flex min-h-screen items-center justify-center bg-canvas">
        <LoadingSpinner label="Loading workspace..." />
      </div>
    )
  }

  if (isAuthenticated && user) {
    return <Navigate to={ROLE_DASHBOARD_PATHS[user.role]} replace />
  }

  return <Navigate to="/login" replace />
}

export function AppRoutes() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/" element={<RootRedirect />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/unauthorized" element={<UnauthorizedPage />} />

          <Route
            path="/system-status"
            element={
              <AppShell
                title={ENV.APP_NAME}
                subtitle="System Health & Environment Status"
                navItems={PUBLIC_NAV_ITEMS}
                headerRight={<Badge tone="neutral">Diagnostics</Badge>}
              >
                <SetupStatusPage />
              </AppShell>
            }
          />

          <Route element={<ProtectedRoute />}>
            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN']} />}>
              <Route path={ROLE_DASHBOARD_PATHS.SUPER_ADMIN} element={<AdminDashboardPage />} />
              <Route path={ROLE_DASHBOARD_PATHS.COLLEGE_ADMIN} element={<CollegeAdminDashboardPage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN']} />}>
              <Route path="/super-admin/users" element={<SuperAdminUsersPage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['HOD']} />}>
              <Route path={ROLE_DASHBOARD_PATHS.HOD} element={<HodDashboardPage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'HOD', 'FACULTY', 'STUDENT']} />}>
              <Route path="/departments" element={<Phase6ResourcePage resource="departments" />} />
              <Route path="/academic-programs" element={<Phase6ResourcePage resource="programs" />} />
              <Route path="/academic-years" element={<Phase6ResourcePage resource="years" />} />
              <Route path="/semesters" element={<Phase6ResourcePage resource="semesters" />} />
              <Route path="/subjects" element={<Phase6ResourcePage resource="subjects" />} />
              <Route path="/program-subjects" element={<Phase6ResourcePage resource="program-subjects" />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'HOD', 'STUDENT']} />}>
              <Route path="/students" element={<Phase6ResourcePage resource="students" />} />
              <Route path="/students/:id" element={<StudentProfilePage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'HOD', 'FACULTY']} />}>
              <Route path="/faculty" element={<Phase6ResourcePage resource="faculty" />} />
              <Route path="/faculty/:id" element={<FacultyProfilePage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'HOD', 'FACULTY', 'STUDENT']} />}>
              <Route path="/attendance" element={<AttendancePage />} />
              <Route path="/timetables" element={<TimetablePage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'HOD', 'FACULTY', 'STUDENT']} />}>
              <Route path="/risk-intelligence" element={<RiskIntelligencePage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'HOD', 'FACULTY', 'STUDENT']} />}>
              <Route path="/examinations" element={<ExaminationsPage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'PLACEMENT_OFFICER', 'HOD', 'FACULTY']} />}>
              <Route path="/placement" element={<PlacementPage view="dashboard" />} />
              <Route path="/placement/jobs" element={<PlacementPage view="jobs" />} />
              <Route path="/placement/drives" element={<PlacementPage view="drives" />} />
              <Route path="/placement/drives/:id" element={<PlacementPage view="drive-details" />} />
              <Route path="/placement/applications" element={<PlacementPage view="applications" />} />
              <Route path="/placement/analytics" element={<PlacementPage view="analytics" />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'PLACEMENT_OFFICER']} />}>
              <Route path="/placement/companies" element={<PlacementPage view="companies" />} />
              <Route path="/placement/companies/:id" element={<PlacementPage view="company-profile" />} />
              <Route path="/placement/eligibility" element={<PlacementPage view="eligibility" />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['STUDENT']} />}>
              <Route path="/placement/opportunities" element={<PlacementPage view="opportunities" />} />
              <Route path="/placement/jobs/:id" element={<PlacementPage view="job-details" />} />
              <Route path="/placement/my-applications" element={<PlacementPage view="my-applications" />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'PLACEMENT_OFFICER', 'HOD', 'FACULTY', 'STUDENT']} />}>
              <Route path="/placement/results" element={<PlacementPage view="results" />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'LIBRARIAN', 'FACULTY', 'STUDENT']} />}>
              <Route path="/library" element={<LibraryPage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['SUPER_ADMIN', 'COLLEGE_ADMIN', 'ACCOUNTANT', 'STUDENT']} />}>
              <Route path="/fees" element={<FeesPage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['FACULTY']} />}>
              <Route path={ROLE_DASHBOARD_PATHS.FACULTY} element={<FacultyDashboardPage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['STUDENT']} />}>
              <Route path={ROLE_DASHBOARD_PATHS.STUDENT} element={<StudentDashboardPage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['LIBRARIAN']} />}>
              <Route path={ROLE_DASHBOARD_PATHS.LIBRARIAN} element={<LibrarianDashboardPage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['ACCOUNTANT']} />}>
              <Route path={ROLE_DASHBOARD_PATHS.ACCOUNTANT} element={<AccountantDashboardPage />} />
            </Route>

            <Route element={<RoleGuard allowedRoles={['PLACEMENT_OFFICER']} />}>
              <Route
                path={ROLE_DASHBOARD_PATHS.PLACEMENT_OFFICER}
                element={<PlacementOfficerDashboardPage />}
              />
            </Route>
          </Route>

          <Route
            path="*"
            element={
              <AppShell
                title={ENV.APP_NAME}
                subtitle={ENV.APP_TAGLINE}
                navItems={PUBLIC_NAV_ITEMS}
              >
                <NotFoundPage />
              </AppShell>
            }
          />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}
