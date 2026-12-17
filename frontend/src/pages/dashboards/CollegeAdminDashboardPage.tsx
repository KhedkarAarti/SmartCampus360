import { useEffect, useState, type Dispatch, type ReactNode, type SetStateAction } from 'react'
import { Link } from 'react-router-dom'
import {
  Activity,
  ArrowRight,
  BookOpen,
  BriefcaseBusiness,
  Building2,
  CalendarDays,
  Clock3,
  GraduationCap,
  Library,
  RefreshCw,
  Users,
  Wallet,
  type LucideIcon,
} from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { normalizeApiError } from '@/api/axiosClient'
import { phase6Api } from '@/api/phase6Api'
import { phase8Api } from '@/api/phase8Api'
import { phase9Api } from '@/api/phase9Api'
import { useAuth } from '@/auth/useAuth'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import type {
  AdminDashboardResponse,
  FacultyAvailabilityDashboardResponse,
} from '@/types/phase6'
import type { ExaminationReport, FeeReport, LibraryReport } from '@/types/phase8'
import type { PlacementAnalytics } from '@/types/phase9'

type LoadState<T> =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'ready'; data: T }

type AcademicStructure = { academicYears: number; semesters: number }

interface DataViewProps<T> {
  state: LoadState<T>
  onRetry: () => void
  children: (data: T) => ReactNode
}

function DataView<T>({ state, onRetry, children }: DataViewProps<T>) {
  if (state.status === 'loading') {
    return <div className="flex min-h-32 items-center justify-center"><LoadingSpinner label="Loading live data..." /></div>
  }
  if (state.status === 'error') {
    return (
      <div role="alert" className="rounded-lg border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
        <p>{state.message}</p>
        <Button className="mt-3" size="sm" variant="outline" onClick={onRetry}>Retry</Button>
      </div>
    )
  }
  return children(state.data)
}

interface MetricCardProps {
  label: string
  value: string
  detail: string
  icon: LucideIcon
  href: string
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
  return (
    <Link
      to={href}
      className="block rounded-xl border border-slate-200 bg-white p-4 shadow-xs transition hover:border-slate-300 hover:shadow-sm sm:p-5"
    >
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="text-sm font-medium text-slate-500">{label}</p>
          <p className={`mt-2 break-words text-2xl font-semibold tracking-tight ${value === 'Unavailable' ? 'text-slate-400' : 'text-slate-900'}`}>
            {value}
          </p>
          <p className="mt-1 text-xs leading-5 text-slate-500">{detail}</p>
        </div>
        <span className={`rounded-xl p-3 ${metricTone[tone]}`}>
          <Icon className="h-5 w-5" aria-hidden="true" />
        </span>
      </div>
    </Link>
  )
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

function activityDescription(type: string) {
  switch (type) {
    case 'STUDENT': return 'Student profile created'
    case 'FACULTY': return 'Faculty profile created'
    case 'DEPARTMENT': return 'Department created'
    case 'PROGRAM': return 'Academic program created'
    default: return 'Academic record created'
  }
}

export function CollegeAdminDashboardPage() {
  const { user } = useAuth()
  const [refreshKey, setRefreshKey] = useState(0)
  const [summary, setSummary] = useState<LoadState<AdminDashboardResponse>>({ status: 'loading' })
  const [academicStructure, setAcademicStructure] = useState<LoadState<AcademicStructure>>({ status: 'loading' })
  const [facultyAvailability, setFacultyAvailability] = useState<LoadState<FacultyAvailabilityDashboardResponse>>({ status: 'loading' })
  const [examinations, setExaminations] = useState<LoadState<ExaminationReport>>({ status: 'loading' })
  const [fees, setFees] = useState<LoadState<FeeReport>>({ status: 'loading' })
  const [library, setLibrary] = useState<LoadState<LibraryReport>>({ status: 'loading' })
  const [placements, setPlacements] = useState<LoadState<PlacementAnalytics>>({ status: 'loading' })

  useEffect(() => {
    let active = true
    const load = async <T,>(
      request: () => Promise<{ data: T }>,
      setter: Dispatch<SetStateAction<LoadState<T>>>,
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
      load(async () => {
        const [academicYears, semesters] = await Promise.all([
          phase6Api.academicYears({ page: 0, size: 1 }),
          phase6Api.semesters({ page: 0, size: 1 }),
        ])
        return { data: { academicYears: academicYears.data.totalElements, semesters: semesters.data.totalElements } }
      }, setAcademicStructure),
      load(() => phase6Api.collegeAdminFacultyAvailability(), setFacultyAvailability),
      load(() => phase8Api.examReport(), setExaminations),
      load(() => phase8Api.feeReport(), setFees),
      load(() => phase8Api.libraryReport(), setLibrary),
      load(() => phase9Api.analytics(), setPlacements),
    ])

    return () => { active = false }
  }, [refreshKey])

  const now = new Date()
  const greeting = now.getHours() < 12 ? 'Good morning' : now.getHours() < 18 ? 'Good afternoon' : 'Good evening'
  const formattedDate = now.toLocaleDateString(undefined, {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
    year: 'numeric',
  })
  const retry = () => setRefreshKey((key) => key + 1)
  const summaryValue = (selector: (data: AdminDashboardResponse) => number) => (
    summary.status === 'loading' ? '...' : summary.status === 'error' ? 'Unavailable' : formatNumber(selector(summary.data))
  )
  return (
    <DashboardLayout role="COLLEGE_ADMIN">
      <div className="space-y-7">
        <section className="flex flex-col justify-between gap-5 rounded-2xl border border-slate-200 bg-white p-5 shadow-xs sm:p-7 lg:flex-row lg:items-end">
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <span className="rounded-full bg-brand-50 px-2.5 py-1 text-xs font-semibold uppercase tracking-wide text-brand-700">
                College Admin Overview
              </span>
              <span className="text-xs text-slate-500">{formattedDate}</span>
            </div>
            <h1 className="mt-3 text-2xl font-semibold tracking-tight text-slate-950 sm:text-3xl">
              {greeting}{user?.fullName ? `, ${user.fullName.split(' ')[0]}` : ''}
            </h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-600">
              College-wide academic and operational metrics from connected campus services.
            </p>
          </div>
          <Button variant="outline" onClick={retry} leftIcon={<RefreshCw className="h-4 w-4" aria-hidden="true" />}>
            Refresh data
          </Button>
        </section>

        <section aria-label="College overview metrics">
          <h2 className="mb-3 text-base font-semibold text-slate-900">Institutional overview</h2>
          <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
            <MetricCard label="Students" value={summaryValue((data) => data.totalStudents)}
              detail={summary.status === 'ready' ? `${formatNumber(summary.data.activeStudents)} active` : 'Student records'}
              icon={GraduationCap} href="/students" tone="blue" />
            <MetricCard label="Faculty" value={summaryValue((data) => data.totalFaculty)}
              detail={summary.status === 'ready' ? `${formatNumber(summary.data.activeFaculty)} active` : 'Faculty records'}
              icon={Users} href="/faculty" tone="teal" />
            <MetricCard label="Departments" value={summaryValue((data) => data.totalDepartments)}
              detail="Academic departments" icon={Building2} href="/departments" tone="violet" />
            <MetricCard label="Programs" value={summaryValue((data) => data.totalAcademicPrograms)}
              detail="Configured academic programs" icon={BookOpen} href="/academic-programs" tone="amber" />
          </div>
        </section>

        <section className="grid gap-4 xl:grid-cols-2" aria-label="Academic structure and faculty availability">
          <Card title="Academic structure" subtitle="Configured academic years and semesters">
            <DataView state={academicStructure} onRetry={retry}>
              {(data) => (
                <div className="space-y-3">
                  <SummaryLine label="Academic years" value={formatNumber(data.academicYears)} />
                  <SummaryLine label="Semesters" value={formatNumber(data.semesters)} />
                  <div className="flex flex-wrap gap-3 border-t border-slate-100 pt-3">
                    <Link to="/academic-years" className="text-sm font-medium text-brand-700 hover:text-brand-900">Manage academic years</Link>
                    <Link to="/semesters" className="text-sm font-medium text-brand-700 hover:text-brand-900">Manage semesters</Link>
                  </div>
                </div>
              )}
            </DataView>
          </Card>

          <Card title="Faculty availability" subtitle="Recorded slots for the current academic year">
            <DataView state={facultyAvailability} onRetry={retry}>
              {(data) => !data.academicYearCode
                ? <EmptyState title="No current academic year" description="Select a current academic year to summarize faculty availability." />
                : data.totalSlots === 0
                  ? <EmptyState title="No availability records" description={`No faculty availability slots are recorded for ${data.academicYearCode}.`} />
                  : <div className="grid items-center gap-4 sm:grid-cols-2">
                    <div className="h-56 w-full">
                      <ResponsiveContainer width="100%" height="100%">
                        <PieChart>
                          <Pie data={[
                            { name: 'Available slots', value: data.availableSlots },
                            { name: 'Unavailable slots', value: Math.max(data.totalSlots - data.availableSlots, 0) },
                          ]} dataKey="value" nameKey="name" innerRadius={55} outerRadius={85} paddingAngle={3}>
                            <Cell fill="#0f766e" />
                            <Cell fill="#f59e0b" />
                          </Pie>
                          <Tooltip />
                          <Legend />
                        </PieChart>
                      </ResponsiveContainer>
                    </div>
                    <div>
                      <p className="mb-2 text-sm font-semibold text-slate-900">{data.academicYearCode}</p>
                      <SummaryLine label="Available slots" value={formatNumber(data.availableSlots)} />
                      <SummaryLine label="Total recorded slots" value={formatNumber(data.totalSlots)} />
                      <SummaryLine label="Faculty with availability" value={formatNumber(data.facultyWithAvailability)} />
                      <Link to="/faculty" className="mt-3 inline-flex items-center gap-1 text-sm font-medium text-brand-700 hover:text-brand-900">
                        Manage faculty <ArrowRight className="h-4 w-4" />
                      </Link>
                    </div>
                  </div>}
            </DataView>
          </Card>
        </section>

        <section className="grid gap-4 xl:grid-cols-2" aria-label="Academic summaries">
          <Card title="Students by department" subtitle="Current student-program relationships">
            <DataView state={summary} onRetry={retry}>
              {(data) => data.studentsByDepartment.length === 0
                ? <EmptyState title="No student distribution" description="Department counts will appear when student records are available." />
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
                </div>}
            </DataView>
          </Card>

          <Card title="Student status" subtitle="Active compared with all other recorded academic statuses">
            <DataView state={summary} onRetry={retry}>
              {(data) => data.totalStudents === 0
                ? <EmptyState title="No student records" description="Status distribution will appear when student profiles are available." />
                : <div className="grid items-center gap-4 sm:grid-cols-2">
                  <div className="h-56 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <PieChart>
                        <Pie data={[
                          { name: 'Active', value: data.activeStudents },
                          { name: 'Other statuses', value: Math.max(data.totalStudents - data.activeStudents, 0) },
                        ]} dataKey="value" nameKey="name" innerRadius={55} outerRadius={85} paddingAngle={3}>
                          <Cell fill="#0f766e" />
                          <Cell fill="#cbd5e1" />
                        </Pie>
                        <Tooltip />
                        <Legend />
                      </PieChart>
                    </ResponsiveContainer>
                  </div>
                  <div>
                    <SummaryLine label="Active" value={formatNumber(data.activeStudents)} />
                    <SummaryLine label="Other statuses" value={formatNumber(Math.max(data.totalStudents - data.activeStudents, 0))} />
                    <p className="mt-3 text-xs leading-5 text-slate-500">Other statuses include graduated, suspended, and discontinued students.</p>
                  </div>
                </div>}
            </DataView>
          </Card>

          <Card title="Enrollments by academic year" subtitle="Recorded student semester enrollments" className="xl:col-span-2">
            <DataView state={summary} onRetry={retry}>
              {(data) => data.enrollmentsByAcademicYear.length === 0
                ? <EmptyState title="No enrollment data" description="Year-wise totals will appear when semester enrollments are recorded." />
                : <div className="h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={data.enrollmentsByAcademicYear} margin={{ top: 8, right: 12, bottom: 12, left: 0 }}>
                      <CartesianGrid strokeDasharray="3 3" vertical={false} />
                      <XAxis dataKey="academicYearCode" tick={{ fontSize: 11 }} />
                      <YAxis allowDecimals={false} />
                      <Tooltip />
                      <Bar dataKey="enrollmentCount" name="Enrollments" fill="#0f766e" radius={[5, 5, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>}
            </DataView>
          </Card>
        </section>

        <section className="grid gap-4 xl:grid-cols-2" aria-label="Examination overview">
          <Card title="Examination overview" subtitle="Registration and published result aggregates"
            action={<Link to="/examinations" className="text-sm font-medium text-brand-700 hover:text-brand-900">Open <ArrowRight className="inline h-4 w-4" /></Link>}>
            <DataView state={examinations} onRetry={retry}>
              {(data) => data.examinations === 0
                ? <EmptyState title="No examination activity" description="Examination metrics will appear when examinations are scheduled." />
                : <>
                  <div className="grid grid-cols-2 gap-3">
                    <SummaryLine label="Examinations" value={formatNumber(data.examinations)} />
                    <SummaryLine label="Registrations" value={formatNumber(data.registeredStudents)} />
                    <SummaryLine label="Results recorded" value={formatNumber(data.results)} />
                    <SummaryLine label="Students passed" value={formatNumber(data.passed)} />
                  </div>
                  {data.subjectPerformance.length > 0 && (
                    <div className="mt-4 h-56 w-full">
                      <ResponsiveContainer width="100%" height="100%">
                        <BarChart data={data.subjectPerformance} layout="vertical" margin={{ top: 4, right: 12, bottom: 4, left: 8 }}>
                          <CartesianGrid strokeDasharray="3 3" horizontal={false} />
                          <XAxis type="number" domain={[0, 100]} unit="%" />
                          <YAxis type="category" dataKey="subjectCode" width={76} tick={{ fontSize: 11 }} />
                          <Tooltip formatter={(value) => [`${Number(value).toFixed(1)}%`, 'Average']} />
                          <Bar dataKey="averagePercentage" name="Average percentage" fill="#7c3aed" radius={[0, 5, 5, 0]} />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  )}
                </>}
            </DataView>
          </Card>
        </section>

        <section className="grid gap-4 xl:grid-cols-2" aria-label="Operational and financial summaries">
          <Card title="Fee collection" subtitle="Recorded assigned, collected, pending, and overdue amounts"
            action={<Link to="/fees" className="text-sm font-medium text-brand-700 hover:text-brand-900">Open <ArrowRight className="inline h-4 w-4" /></Link>}>
            <DataView state={fees} onRetry={retry}>
              {(data) => data.totalAssigned === 0
                ? <EmptyState title="No fee assignments" description="Collection totals will appear after fees are assigned to students." />
                : <>
                  <SummaryLine label="Assigned" value={formatCurrency(data.totalAssigned)} />
                  <SummaryLine label="Collected" value={formatCurrency(data.totalCollected)} />
                  <SummaryLine label="Pending" value={formatCurrency(data.totalPending)} />
                  <SummaryLine label="Overdue" value={formatCurrency(data.totalOverdue)} />
                  {data.programCollections.length > 0 && (
                    <div className="mt-4 h-60 w-full">
                      <ResponsiveContainer width="100%" height="100%">
                        <BarChart data={data.programCollections} margin={{ top: 8, right: 12, bottom: 38, left: 0 }}>
                          <CartesianGrid strokeDasharray="3 3" vertical={false} />
                          <XAxis dataKey="programName" angle={-20} textAnchor="end" interval={0} height={52} tick={{ fontSize: 10 }} />
                          <YAxis />
                          <Tooltip formatter={(value) => formatCurrency(Number(value))} />
                          <Legend />
                          <Bar dataKey="collected" name="Collected" fill="#0f766e" />
                          <Bar dataKey="outstanding" name="Outstanding" fill="#f59e0b" />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  )}
                </>}
            </DataView>
          </Card>

          <Card title="Library overview" subtitle="Collection and circulation counts"
            action={<Link to="/library" className="text-sm font-medium text-brand-700 hover:text-brand-900">Open <ArrowRight className="inline h-4 w-4" /></Link>}>
            <DataView state={library} onRetry={retry}>
              {(data) => data.titles === 0
                ? <EmptyState title="No library titles" description="Library metrics will appear when books are catalogued." />
                : <>
                  <SummaryLine label="Book titles" value={formatNumber(data.titles)} />
                  <SummaryLine label="Total copies" value={formatNumber(data.totalCopies)} />
                  <SummaryLine label="Available copies" value={formatNumber(data.availableCopies)} />
                  <SummaryLine label="Issued copies" value={formatNumber(data.issuedCopies)} />
                  <SummaryLine label="Overdue issues" value={formatNumber(data.overdueIssues)} />
                  <div className="mt-4 h-48 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={[
                        { status: 'Available', copies: data.availableCopies },
                        { status: 'Issued', copies: data.issuedCopies },
                      ]} margin={{ top: 8, right: 12, bottom: 8, left: 0 }}>
                        <CartesianGrid strokeDasharray="3 3" vertical={false} />
                        <XAxis dataKey="status" />
                        <YAxis allowDecimals={false} />
                        <Tooltip />
                        <Bar dataKey="copies" name="Copies" fill="#2563eb" radius={[5, 5, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </>}
            </DataView>
          </Card>

          <Card title="Placement overview" subtitle="Recruitment, applications, and placement outcomes"
            action={<Link to="/placement" className="text-sm font-medium text-brand-700 hover:text-brand-900">Open <ArrowRight className="inline h-4 w-4" /></Link>}>
            <DataView state={placements} onRetry={retry}>
              {(data) => data.registeredCompanies === 0 && data.totalApplications === 0
                ? <EmptyState title="No placement activity" description="Metrics will appear when companies and applications are recorded." />
                : <>
                  <SummaryLine label="Registered companies" value={formatNumber(data.registeredCompanies)} />
                  <SummaryLine label="Active job postings" value={formatNumber(data.activeJobPostings)} />
                  <SummaryLine label="Applications" value={formatNumber(data.totalApplications)} />
                  <SummaryLine label="Students placed" value={formatNumber(data.studentsPlaced)} />
                  <SummaryLine label="Placement rate" value={formatPercentage(data.placementPercentage)} />
                  {data.departmentPlacements.length > 0 && (
                    <div className="mt-4 h-60 w-full">
                      <ResponsiveContainer width="100%" height="100%">
                        <BarChart data={data.departmentPlacements} margin={{ top: 8, right: 12, bottom: 38, left: 0 }}>
                          <CartesianGrid strokeDasharray="3 3" vertical={false} />
                          <XAxis dataKey="departmentName" angle={-20} textAnchor="end" interval={0} height={52} tick={{ fontSize: 10 }} />
                          <YAxis allowDecimals={false} />
                          <Tooltip />
                          <Legend />
                          <Bar dataKey="placedStudents" name="Placed students" fill="#0f766e" />
                          <Bar dataKey="activeStudents" name="Active students" fill="#cbd5e1" />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  )}
                  <p className="mt-3 border-t border-slate-100 pt-3 text-xs leading-5 text-slate-500">{data.placementPercentageDefinition}</p>
                </>}
            </DataView>
          </Card>

        </section>

        <section className="grid gap-4 xl:grid-cols-2" aria-label="Recent activity and alerts">
          <Card title="Recent academic activity" subtitle="Latest records reported by the admin dashboard API">
            <DataView state={summary} onRetry={retry}>
              {(data) => data.recentActivities.length === 0
                ? <EmptyState title="No recent activity" description="New academic records will appear here when available." icon={<Activity className="h-5 w-5 text-brand-600" />} />
                : <ul className="divide-y divide-slate-100">
                  {data.recentActivities.map((activity) => (
                    <li key={`${activity.type}-${activity.recordId}`} className="flex flex-col gap-1 py-3 first:pt-0 sm:flex-row sm:items-center sm:justify-between">
                      <span className="text-sm text-slate-800">{activityDescription(activity.type)}</span>
                      <time className="shrink-0 text-xs text-slate-500" dateTime={activity.createdAt}>
                        {new Date(activity.createdAt).toLocaleString()}
                      </time>
                    </li>
                  ))}
                </ul>}
            </DataView>
          </Card>
          <Card title="Notifications and alerts" subtitle="System-wide notifications">
            <EmptyState
              title="Notifications are unavailable"
              description="The current application API does not expose a notifications feed for this dashboard."
              icon={<Activity className="h-5 w-5 text-slate-500" aria-hidden="true" />}
            />
          </Card>
        </section>

        <section aria-label="College administration quick actions">
          <h2 className="mb-3 text-base font-semibold text-slate-900">Quick navigation</h2>
          <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
            <QuickAction to="/students" label="Manage students" icon={GraduationCap} />
            <QuickAction to="/faculty" label="Manage faculty" icon={Users} />
            <QuickAction to="/departments" label="Manage departments" icon={Building2} />
            <QuickAction to="/academic-programs" label="Academic programs" icon={BookOpen} />
            <QuickAction to="/academic-years" label="Academic years" icon={CalendarDays} />
            <QuickAction to="/semesters" label="Semesters" icon={Clock3} />
            <QuickAction to="/examinations" label="Examinations" icon={BookOpen} />
            <QuickAction to="/fees" label="Fees & finance" icon={Wallet} />
            <QuickAction to="/library" label="Library" icon={Library} />
            <QuickAction to="/placement" label="Placements" icon={BriefcaseBusiness} />
            <QuickAction to="/placement/analytics" label="Placement analytics" icon={Activity} />
            <QuickAction to="/timetables" label="Timetables" icon={CalendarDays} />
          </div>
        </section>
      </div>
    </DashboardLayout>
  )
}
