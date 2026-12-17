import { useEffect, useState, type Dispatch, type ReactNode, type SetStateAction } from 'react'
import { Link } from 'react-router-dom'
import {
  Activity,
  ArrowRight,
  Bell,
  BookOpen,
  BookOpenCheck,
  BriefcaseBusiness,
  Building2,
  CalendarDays,
  CheckCircle2,
  CircleDollarSign,
  ClipboardCheck,
  Clock3,
  GraduationCap,
  Library,
  RefreshCw,
  Users,
  Wallet,
  type LucideIcon,
} from 'lucide-react'
import {
  Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts'
import { phase6Api } from '@/api/phase6Api'
import { normalizeApiError } from '@/api/axiosClient'
import { phase7Api } from '@/api/phase7Api'
import { phase8Api } from '@/api/phase8Api'
import { phase9Api } from '@/api/phase9Api'
import { useAuth } from '@/auth/useAuth'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import type { UserRole } from '@/types/auth'
import type { PagedResponse, AdminDashboardResponse, SubjectResponse } from '@/types/phase6'
import type { AttendanceAnalytics, Timetable } from '@/types/phase7'
import type { ExaminationReport, FeeReport, LibraryReport } from '@/types/phase8'
import type { PlacementAnalytics } from '@/types/phase9'

type AsyncState<T> =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'ready'; data: T }

interface DashboardDataState<T> {
  state: AsyncState<T>
  children: (data: T) => ReactNode
  emptyTitle?: string
  emptyDescription?: string
}

function DashboardData<T>({
  state,
  children,
  emptyTitle,
  emptyDescription,
}: DashboardDataState<T>) {
  if (state.status === 'loading') {
    return <div className="flex min-h-32 items-center justify-center"><LoadingSpinner label="Loading live data..." /></div>
  }
  if (state.status === 'error') {
    return (
      <div role="alert" className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
        <p className="font-medium">This section could not be loaded.</p>
        <p className="mt-1 break-words text-amber-800">{state.message}</p>
      </div>
    )
  }
  if (emptyTitle && Array.isArray(state.data) && state.data.length === 0) {
    return <EmptyState title={emptyTitle} description={emptyDescription ?? 'Records will appear here when available.'} />
  }
  return children(state.data)
}

interface MetricCardProps {
  label: string
  value: string
  detail: string
  icon: LucideIcon
  href?: string
  tone: 'blue' | 'teal' | 'violet' | 'amber' | 'slate'
}

const metricTone: Record<MetricCardProps['tone'], string> = {
  blue: 'bg-blue-50 text-blue-700',
  teal: 'bg-teal-50 text-teal-700',
  violet: 'bg-violet-50 text-violet-700',
  amber: 'bg-amber-50 text-amber-700',
  slate: 'bg-slate-100 text-slate-600',
}

function MetricCard({ label, value, detail, icon: Icon, href, tone }: MetricCardProps) {
  const content = (
    <>
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="text-sm font-medium text-slate-500">{label}</p>
          <p className={`mt-2 text-3xl font-semibold tracking-tight ${value === 'Unavailable' ? 'text-slate-400' : 'text-slate-900'}`}>
            {value}
          </p>
          <p className="mt-1 text-xs leading-5 text-slate-500">{detail}</p>
        </div>
        <span className={`rounded-xl p-3 ${metricTone[tone]}`}>
          <Icon className="h-5 w-5" aria-hidden="true" />
        </span>
      </div>
    </>
  )
  const className = 'block rounded-xl border border-slate-200 bg-white p-5 shadow-xs transition hover:border-slate-300 hover:shadow-sm'

  return href
    ? <Link className={className} to={href}>{content}</Link>
    : <div className={className}>{content}</div>
}

interface ModuleCardProps {
  title: string
  subtitle: string
  href: string
  icon: LucideIcon
  children: ReactNode
}

function ModuleCard({ title, subtitle, href, icon: Icon, children }: ModuleCardProps) {
  return (
    <Card
      title={title}
      subtitle={subtitle}
      action={
        <Link to={href} className="inline-flex items-center gap-1 text-sm font-medium text-brand-700 hover:text-brand-800">
          Open <ArrowRight className="h-4 w-4" aria-hidden="true" />
        </Link>
      }
    >
      <div className="mb-4 inline-flex rounded-lg bg-slate-100 p-2 text-slate-600">
        <Icon className="h-4 w-4" aria-hidden="true" />
      </div>
      {children}
    </Card>
  )
}

function SummaryLine({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="flex items-center justify-between gap-3 border-t border-slate-100 py-2.5 first:border-0 first:pt-0 last:pb-0">
      <span className="text-sm text-slate-600">{label}</span>
      <span className="text-sm font-semibold tabular-nums text-slate-900">{value}</span>
    </div>
  )
}

function formatNumber(value: number) {
  return value.toLocaleString()
}

function formatCurrency(value: number) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(value)
}

function formatPercentage(value: number) {
  return Number.isFinite(value) ? `${value.toFixed(1)}%` : '—'
}

function QuickAction({ to, label, icon: Icon }: { to: string; label: string; icon: LucideIcon }) {
  return (
    <Link
      to={to}
      className="group flex items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm font-medium text-slate-700 transition hover:border-brand-200 hover:bg-brand-50/50 hover:text-brand-800"
    >
      <span className="flex items-center gap-3">
        <Icon className="h-4 w-4 text-slate-500 group-hover:text-brand-700" aria-hidden="true" />
        {label}
      </span>
      <ArrowRight className="h-4 w-4 text-slate-400 group-hover:text-brand-700" aria-hidden="true" />
    </Link>
  )
}

export function AdminDashboardPage() {
  const { user } = useAuth()
  const role: UserRole = user?.role === 'COLLEGE_ADMIN' ? 'COLLEGE_ADMIN' : 'SUPER_ADMIN'
  const [refreshKey, setRefreshKey] = useState(0)
  const [summary, setSummary] = useState<AsyncState<AdminDashboardResponse>>({ status: 'loading' })
  const [subjects, setSubjects] = useState<AsyncState<PagedResponse<SubjectResponse>>>({ status: 'loading' })
  const [attendance, setAttendance] = useState<AsyncState<AttendanceAnalytics>>({ status: 'loading' })
  const [timetables, setTimetables] = useState<AsyncState<Timetable[]>>({ status: 'loading' })
  const [exams, setExams] = useState<AsyncState<ExaminationReport>>({ status: 'loading' })
  const [library, setLibrary] = useState<AsyncState<LibraryReport>>({ status: 'loading' })
  const [fees, setFees] = useState<AsyncState<FeeReport>>({ status: 'loading' })
  const [placements, setPlacements] = useState<AsyncState<PlacementAnalytics>>({ status: 'loading' })

  useEffect(() => {
    let active = true
    const load = async <T,>(
      request: () => Promise<{ data: T }>,
      setter: Dispatch<SetStateAction<AsyncState<T>>>,
    ) => {
      setter({ status: 'loading' })
      try {
        const response = await request()
        if (active) setter({ status: 'ready', data: response.data })
      } catch (cause) {
        if (active) setter({ status: 'error', message: normalizeApiError(cause).message })
      }
    }

    void Promise.all([
      load(() => phase6Api.adminDashboard(), setSummary),
      load(() => phase6Api.subjects({ page: 0, size: 1 }), setSubjects),
      load(() => phase7Api.analytics(), setAttendance),
      load(() => phase7Api.timetables(), setTimetables),
      load(() => phase8Api.examReport(), setExams),
      load(() => phase8Api.libraryReport(), setLibrary),
      load(() => phase8Api.feeReport(), setFees),
      load(() => phase9Api.analytics(), setPlacements),
    ])

    return () => { active = false }
  }, [refreshKey])

  const summaryData = summary.status === 'ready' ? summary.data : undefined
  const subjectCount = subjects.status === 'ready' ? formatNumber(subjects.data.totalElements) : '—'
  const summaryCount = (value: number | undefined) => (
    summary.status === 'loading' ? '...' : value === undefined ? '—' : formatNumber(value)
  )
  const now = new Date()
  const greeting = now.getHours() < 12 ? 'Good morning' : now.getHours() < 18 ? 'Good afternoon' : 'Good evening'
  const formattedDate = now.toLocaleDateString(undefined, {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
    year: 'numeric',
  })

  return (
    <DashboardLayout role={role} collapsibleSidebar={role === 'SUPER_ADMIN'}>
      <div className="space-y-7">
        <section className="flex flex-col justify-between gap-5 rounded-2xl border border-slate-200 bg-white p-5 shadow-xs sm:p-7 lg:flex-row lg:items-end">
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <span className="rounded-full bg-brand-50 px-2.5 py-1 text-xs font-semibold uppercase tracking-wide text-brand-700">
                {role === 'SUPER_ADMIN' ? 'Super Admin' : 'College Admin'} Overview
              </span>
              <span className="text-xs text-slate-500">{formattedDate}</span>
            </div>
            <h1 className="mt-3 text-2xl font-semibold tracking-tight text-slate-950 sm:text-3xl">
              {greeting}{user?.fullName ? `, ${user.fullName.split(' ')[0]}` : ''}
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-600">
              Your campus at a glance. Figures below are loaded from the connected campus services.
            </p>
          </div>
          <div className="flex shrink-0 flex-wrap gap-2">
            <button
              type="button"
              onClick={() => setRefreshKey((key) => key + 1)}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              <RefreshCw className="h-4 w-4" aria-hidden="true" />
              Refresh data
            </button>
            <Link
              to="/students"
              className="inline-flex items-center gap-2 rounded-lg bg-brand-700 px-3.5 py-2.5 text-sm font-medium text-white hover:bg-brand-800"
            >
              <GraduationCap className="h-4 w-4" aria-hidden="true" />
              Manage students
            </Link>
          </div>
        </section>

        <section aria-label="Campus overview metrics">
          <div className="mb-3 flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">Campus overview</h2>
            <span className="text-xs text-slate-500">Live institutional totals</span>
          </div>
          <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-6">
            <MetricCard
              label="Students"
              value={summaryCount(summaryData?.totalStudents)}
              detail={summaryData ? `${formatNumber(summaryData.activeStudents)} currently active` : 'Student records'}
              icon={GraduationCap}
              href="/students"
              tone="blue"
            />
            <MetricCard
              label="Faculty"
              value={summaryCount(summaryData?.totalFaculty)}
              detail={summaryData ? `${formatNumber(summaryData.activeFaculty)} currently active` : 'Faculty records'}
              icon={Users}
              href="/faculty"
              tone="teal"
            />
            <MetricCard
              label="Departments"
              value={summaryCount(summaryData?.totalDepartments)}
              detail="Academic units"
              icon={Building2}
              href="/departments"
              tone="violet"
            />
            <MetricCard
              label="Subjects"
              value={subjects.status === 'loading' ? '...' : subjectCount}
              detail={subjects.status === 'error' ? 'Subject catalogue unavailable' : 'Subjects in the catalogue'}
              icon={BookOpenCheck}
              href="/subjects"
              tone="amber"
            />
            <MetricCard
              label="Academic programs"
              value={summaryCount(summaryData?.totalAcademicPrograms)}
              detail="Configured programs"
              icon={BookOpen}
              href="/academic-programs"
              tone="violet"
            />
            {role === 'SUPER_ADMIN' && (
              <MetricCard
                label="Active users"
                value={summaryCount(summaryData?.activeUsers)}
                detail={summaryData ? `${formatNumber(summaryData.totalUsers)} total accounts · enabled and unlocked` : 'All system accounts'}
                icon={Users}
                href="/super-admin/users"
                tone="slate"
              />
            )}
          </div>
          {(summary.status === 'error' || subjects.status === 'error') && (
            <p role="status" className="mt-3 text-xs text-amber-800">
              Some overview totals could not be loaded. Open the relevant module or refresh to try again.
            </p>
          )}
          {subjects.status === 'error' && (
            <p role="alert" className="mt-2 text-xs text-amber-800">
              Subject catalogue error: {subjects.message}
            </p>
          )}
        </section>

        <section aria-label="Student and faculty analytics">
          <div className="mb-3">
            <h2 className="text-base font-semibold text-slate-900">People & academic trends</h2>
            <p className="mt-1 text-sm text-slate-500">Student distribution, faculty status, and recorded enrollments.</p>
          </div>
          <div className="grid gap-4 xl:grid-cols-2">
            <Card title="Students by department" subtitle="Distribution from current student-program relationships">
              <DashboardData
                state={summary}
                emptyTitle="No student distribution"
                emptyDescription="Department-wise counts will appear when student records are available."
              >
                {(data) => (
                  data.studentsByDepartment.length === 0
                    ? <EmptyState title="No student distribution" description="Department-wise counts will appear when student records are available." />
                    : <div className="h-72 w-full">
                      <ResponsiveContainer width="100%" height="100%">
                        <BarChart data={data.studentsByDepartment} margin={{ top: 8, right: 12, bottom: 42, left: 0 }}>
                          <CartesianGrid strokeDasharray="3 3" vertical={false} />
                          <XAxis dataKey="departmentName" angle={-25} textAnchor="end" interval={0} height={60} tick={{ fontSize: 11 }} />
                          <YAxis allowDecimals={false} />
                          <Tooltip />
                          <Bar dataKey="studentCount" name="Students" fill="#2563eb" radius={[5, 5, 0, 0]} />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                )}
              </DashboardData>
            </Card>

            <Card title="Faculty account status" subtitle="Active and non-active faculty counts from the admin summary">
              <DashboardData state={summary}>
                {(data) => data.totalFaculty === 0
                  ? <EmptyState title="No faculty records" description="Faculty status analytics will appear when faculty records are available." />
                  : <div className="h-72 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart
                        data={[
                          { status: 'Active', facultyCount: data.activeFaculty },
                          { status: 'Not active', facultyCount: Math.max(data.totalFaculty - data.activeFaculty, 0) },
                        ]}
                        margin={{ top: 8, right: 12, bottom: 12, left: 0 }}
                      >
                        <CartesianGrid strokeDasharray="3 3" vertical={false} />
                        <XAxis dataKey="status" tick={{ fontSize: 12 }} />
                        <YAxis allowDecimals={false} />
                        <Tooltip />
                        <Bar dataKey="facultyCount" name="Faculty" fill="#0f766e" radius={[5, 5, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>}
              </DashboardData>
            </Card>

            <Card title="Enrollments by academic year" subtitle="Recorded student semester enrollments" className="xl:col-span-2">
              <DashboardData
                state={summary}
                emptyTitle="No enrollment data"
                emptyDescription="Enrollment counts will appear when student enrollments are recorded."
              >
                {(data) => data.enrollmentsByAcademicYear.length === 0
                  ? <EmptyState title="No enrollment data" description="Enrollment counts will appear when student enrollments are recorded." />
                  : <div className="h-64 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={data.enrollmentsByAcademicYear} margin={{ top: 8, right: 12, bottom: 16, left: 0 }}>
                        <CartesianGrid strokeDasharray="3 3" vertical={false} />
                        <XAxis dataKey="academicYearCode" tick={{ fontSize: 11 }} />
                        <YAxis allowDecimals={false} />
                        <Tooltip />
                        <Bar dataKey="enrollmentCount" name="Enrollments" fill="#0f766e" radius={[5, 5, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>}
              </DashboardData>
            </Card>
          </div>
        </section>

        <section aria-label="Campus operations">
          <div className="mb-3">
            <h2 className="text-base font-semibold text-slate-900">Campus operations</h2>
            <p className="mt-1 text-sm text-slate-500">Current attendance, schedules, exams, library, finance, and placement data.</p>
          </div>
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            <ModuleCard title="Attendance" subtitle="Campus attendance overview" href="/attendance" icon={ClipboardCheck}>
              <DashboardData state={attendance}>
                {(data) => data.totalClassesConducted === 0
                  ? <EmptyState title="No attendance activity" description="Attendance metrics will appear after sessions are conducted." />
                  : <>
                  <div className="mb-3 rounded-lg bg-brand-50 px-3 py-3">
                    <p className="text-xs font-medium text-brand-800">Overall attendance</p>
                    <p className="mt-1 text-2xl font-semibold text-brand-900">{formatPercentage(data.overallAttendancePercentage)}</p>
                  </div>
                  <SummaryLine label="Classes conducted" value={formatNumber(data.totalClassesConducted)} />
                  <SummaryLine label="Present records" value={formatNumber(data.presentCount)} />
                  <SummaryLine label="Absent records" value={formatNumber(data.absentCount)} />
                  <p className="mt-3 text-xs text-slate-500">Attendance aggregates reflect the scope returned by the existing API.</p>
                </>}
              </DashboardData>
            </ModuleCard>

            <ModuleCard title="Timetables" subtitle="Published and draft schedules" href="/timetables" icon={CalendarDays}>
              <DashboardData state={timetables}>
                {(data) => data.length === 0
                  ? <EmptyState title="No timetables" description="Schedules will appear here when they are created." />
                  : <>
                  <SummaryLine label="Total timetables" value={formatNumber(data.length)} />
                  <SummaryLine label="Published" value={formatNumber(data.filter((timetable) => timetable.status === 'PUBLISHED').length)} />
                  <SummaryLine label="Draft" value={formatNumber(data.filter((timetable) => timetable.status === 'DRAFT').length)} />
                  <SummaryLine label="Scheduled entries" value={formatNumber(data.reduce((total, timetable) => total + timetable.entries.length, 0))} />
                </>}
              </DashboardData>
            </ModuleCard>

            <ModuleCard title="Examinations" subtitle="Registration and result activity" href="/examinations" icon={BookOpen}>
              <DashboardData state={exams}>
                {(data) => data.examinations === 0
                  ? <EmptyState title="No examination activity" description="Examination statistics will appear when examinations are scheduled." />
                  : <>
                  <SummaryLine label="Examinations" value={formatNumber(data.examinations)} />
                  <SummaryLine label="Registered students" value={formatNumber(data.registeredStudents)} />
                  <SummaryLine label="Results recorded" value={formatNumber(data.results)} />
                  <SummaryLine label="Students passed" value={formatNumber(data.passed)} />
                </>}
              </DashboardData>
            </ModuleCard>

            <ModuleCard title="Library" subtitle="Collection and circulation" href="/library" icon={Library}>
              <DashboardData state={library}>
                {(data) => data.titles === 0
                  ? <EmptyState title="No library titles" description="Collection and circulation metrics will appear when books are catalogued." />
                  : <>
                  <SummaryLine label="Book titles" value={formatNumber(data.titles)} />
                  <SummaryLine label="Total copies" value={formatNumber(data.totalCopies)} />
                  <SummaryLine label="Available copies" value={formatNumber(data.availableCopies)} />
                  <SummaryLine label="Overdue issues" value={formatNumber(data.overdueIssues)} />
                </>}
              </DashboardData>
            </ModuleCard>

            <ModuleCard title="Fees & finance" subtitle="Recorded fee collections" href="/fees" icon={Wallet}>
              <DashboardData state={fees}>
                {(data) => data.totalAssigned === 0
                  ? <EmptyState title="No fee assignments" description="Finance totals will appear after fees are assigned to students." />
                  : <>
                  <SummaryLine label="Assigned" value={formatCurrency(data.totalAssigned)} />
                  <SummaryLine label="Collected" value={formatCurrency(data.totalCollected)} />
                  <SummaryLine label="Pending" value={formatCurrency(data.totalPending)} />
                  <SummaryLine label="Overdue" value={formatCurrency(data.totalOverdue)} />
                </>}
              </DashboardData>
            </ModuleCard>

            <ModuleCard title="Placements" subtitle="Recruitment and selection activity" href="/placement" icon={BriefcaseBusiness}>
              <DashboardData state={placements}>
                {(data) => data.registeredCompanies === 0 && data.totalApplications === 0
                  ? <EmptyState title="No placement activity" description="Recruitment metrics will appear when companies and applications are recorded." />
                  : <>
                  <SummaryLine label="Registered companies" value={formatNumber(data.registeredCompanies)} />
                  <SummaryLine label="Active job postings" value={formatNumber(data.activeJobPostings)} />
                  <SummaryLine label="Applications" value={formatNumber(data.totalApplications)} />
                  <SummaryLine label="Students placed" value={formatNumber(data.studentsPlaced)} />
                  <SummaryLine label="Placement rate" value={formatPercentage(data.placementPercentage)} />
                  <p className="mt-3 border-t border-slate-100 pt-3 text-xs leading-5 text-slate-500">
                    {data.placementPercentageDefinition}
                  </p>
                </>}
              </DashboardData>
            </ModuleCard>
          </div>
        </section>

        <section className="grid gap-4 xl:grid-cols-2" aria-label="Recent activity and notifications">
          <Card
            title="Recent academic activity"
            subtitle="Latest department, program, student, and faculty records"
            action={summary.status === 'ready' ? (
              <span className="inline-flex items-center gap-1 text-xs font-medium text-emerald-700">
                <CheckCircle2 className="h-4 w-4" aria-hidden="true" /> Live
              </span>
            ) : undefined}
          >
            <DashboardData state={summary}>
              {(data) => data.recentActivities.length === 0
                ? <EmptyState title="No recent activity" description="New records will be listed here as they are created." icon={<Activity className="h-5 w-5 text-brand-600" />} />
                : <ul className="divide-y divide-slate-100">
                  {data.recentActivities.map((activity) => (
                    <li key={`${activity.type}-${activity.recordId}`} className="flex flex-col gap-1 py-3 first:pt-0 sm:flex-row sm:items-center sm:justify-between">
                      <span className="text-sm text-slate-800">{activity.label}</span>
                      <time className="shrink-0 text-xs text-slate-500" dateTime={activity.createdAt}>
                        {new Date(activity.createdAt).toLocaleString()}
                      </time>
                    </li>
                  ))}
                </ul>}
            </DashboardData>
          </Card>

          <Card title="Notifications" subtitle="Campus-wide alerts and announcements">
            <EmptyState
              title="Notifications are unavailable"
              description="The current application API does not expose a notifications feed for this dashboard."
              icon={<Bell className="h-5 w-5 text-slate-500" />}
            />
          </Card>
        </section>

        <section aria-label="Quick actions">
          <div className="mb-3">
            <h2 className="text-base font-semibold text-slate-900">Quick actions</h2>
            <p className="mt-1 text-sm text-slate-500">Jump directly into common campus workflows.</p>
          </div>
          <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
            <QuickAction to="/students" label="Manage students" icon={GraduationCap} />
            {role === 'SUPER_ADMIN' && <QuickAction to="/super-admin/users" label="Users & roles" icon={Users} />}
            <QuickAction to="/faculty" label="Manage faculty" icon={Users} />
            <QuickAction to="/departments" label="Manage departments" icon={Building2} />
            <QuickAction to="/academic-programs" label="Academic programs" icon={BookOpenCheck} />
            <QuickAction to="/attendance" label="Attendance records" icon={ClipboardCheck} />
            <QuickAction to="/timetables" label="Timetable schedules" icon={Clock3} />
            <QuickAction to="/examinations" label="Examination reports" icon={BookOpen} />
            <QuickAction to="/library" label="Library overview" icon={Library} />
            <QuickAction to="/fees" label="Fees & finance" icon={CircleDollarSign} />
            <QuickAction to="/placement" label="Placement overview" icon={BriefcaseBusiness} />
          </div>
        </section>
      </div>
    </DashboardLayout>
  )
}
