import { useEffect, useState, type Dispatch, type ReactNode, type SetStateAction } from 'react'
import { Link } from 'react-router-dom'
import {
  Activity,
  ArrowRight,
  Award,
  BookOpen,
  CalendarDays,
  Clock3,
  GraduationCap,
  RefreshCw,
  Users,
  type LucideIcon,
} from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { normalizeApiError } from '@/api/axiosClient'
import { hodDashboardApi } from '@/api/hodDashboardApi'
import { phase6Api } from '@/api/phase6Api'
import { phase7Api } from '@/api/phase7Api'
import { phase8Api } from '@/api/phase8Api'
import { phase10Api } from '@/api/phase10Api'
import { useAuth } from '@/auth/useAuth'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import type { FacultyResponse, FacultySubjectResponse } from '@/types/phase6'
import type { HodDashboardResponse } from '@/types/hodDashboard'
import type { AttendanceAnalytics, Timetable } from '@/types/phase7'
import type { Examination, ExaminationReport, ExamSchedule } from '@/types/phase8'
import type { RiskDashboard } from '@/types/phase10'

type LoadState<T> =
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'ready'; data: T }

interface DataViewProps<T> {
  state: LoadState<T>
  onRetry: () => void
  children: (data: T) => ReactNode
}

function DataView<T>({ state, onRetry, children }: DataViewProps<T>) {
  if (state.status === 'loading') {
    return <div className="flex min-h-32 items-center justify-center"><LoadingSpinner label="Loading department data..." /></div>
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
    <Link to={href} className="block rounded-xl border border-slate-200 bg-white p-4 shadow-xs transition hover:border-slate-300 hover:shadow-sm">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="text-sm font-medium text-slate-500">{label}</p>
          <p className={`mt-2 break-words text-2xl font-semibold tracking-tight ${value === 'Unavailable' ? 'text-slate-400' : 'text-slate-900'}`}>{value}</p>
          <p className="mt-1 text-xs leading-5 text-slate-500">{detail}</p>
        </div>
        <span className={`rounded-xl p-3 ${metricTone[tone]}`}>
          <Icon className="h-5 w-5" aria-hidden="true" />
        </span>
      </div>
    </Link>
  )
}

function SummaryLine({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="flex items-center justify-between gap-3 border-t border-slate-100 py-2.5 first:border-0 first:pt-0 last:pb-0">
      <span className="text-sm text-slate-600">{label}</span>
      <span className="text-right text-sm font-semibold tabular-nums text-slate-900">{value}</span>
    </div>
  )
}

function QuickAction({ to, label, icon: Icon }: { to: string; label: string; icon: LucideIcon }) {
  return (
    <Link to={to} className="group flex items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm font-medium text-slate-700 transition hover:border-brand-200 hover:bg-brand-50/50 hover:text-brand-800">
      <span className="flex items-center gap-3"><Icon className="h-4 w-4 text-slate-500 group-hover:text-brand-700" aria-hidden="true" />{label}</span>
      <ArrowRight className="h-4 w-4 text-slate-400 group-hover:text-brand-700" aria-hidden="true" />
    </Link>
  )
}

function formatNumber(value: number) {
  return value.toLocaleString()
}

function formatPercentage(value: number) {
  return Number.isFinite(value) ? `${value.toFixed(1)}%` : '—'
}

function formatDate(value: string) {
  return new Date(`${value}T00:00:00`).toLocaleDateString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  })
}

function localDateKey(date: Date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

interface FacultyDashboardItem {
  faculty: FacultyResponse
  assignments: FacultySubjectResponse[]
  availableSlots: number | null
  totalSlots: number | null
}

interface FacultyDashboardData {
  items: FacultyDashboardItem[]
  totalCount: number
  currentYearConfigured: boolean
}

interface ExaminationDashboardData {
  examinations: Examination[]
  totalExaminations: number
  report: ExaminationReport
  scheduledSubjects: { examinationName: string; examCode: string; schedule: ExamSchedule }[]
}

export function HodDashboardPage() {
  const { user } = useAuth()
  const [refreshKey, setRefreshKey] = useState(0)
  const [summary, setSummary] = useState<LoadState<HodDashboardResponse>>({ status: 'loading' })
  const [facultyDirectory, setFacultyDirectory] = useState<LoadState<{ items: FacultyResponse[]; totalCount: number }>>({ status: 'loading' })
  const [facultyOverview, setFacultyOverview] = useState<LoadState<FacultyDashboardData>>({ status: 'loading' })
  const [attendance, setAttendance] = useState<LoadState<AttendanceAnalytics>>({ status: 'loading' })
  const [timetables, setTimetables] = useState<LoadState<Timetable[]>>({ status: 'loading' })
  const [examinations, setExaminations] = useState<LoadState<ExaminationDashboardData>>({ status: 'loading' })
  const [risks, setRisks] = useState<LoadState<RiskDashboard>>({ status: 'loading' })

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

    void load(() => hodDashboardApi.dashboard(), setSummary)
    void load(async () => {
      const response = await phase6Api.faculty({ page: 0, size: 8 })
      return { data: { items: response.data.content, totalCount: response.data.totalElements } }
    }, setFacultyDirectory)
    void load(() => phase7Api.analytics(), setAttendance)
    void load(() => phase7Api.timetables(), setTimetables)
    void load(async () => {
      const [examPage, report] = await Promise.all([
        phase8Api.examinations({ page: 0, size: 100 }),
        phase8Api.examReport(),
      ])
      const today = localDateKey(new Date())
      const relevantExaminations = examPage.data.content
        .filter((exam) => exam.endDate >= today)
        .slice(0, 6)
      const schedules = await Promise.all(relevantExaminations.map((exam) => phase8Api.schedules(exam.id)))
      return {
        data: {
          examinations: examPage.data.content,
          totalExaminations: examPage.data.totalElements,
          report: report.data,
          scheduledSubjects: schedules.flatMap((response, index) =>
            response.data
              .filter((schedule) => schedule.status !== 'CANCELLED')
              .map((schedule) => ({
                examinationName: relevantExaminations[index].name,
                examCode: relevantExaminations[index].examCode,
                schedule,
              }))),
        },
      }
    }, setExaminations)
    void load(() => phase10Api.dashboard(), setRisks)

    return () => { active = false }
  }, [refreshKey])

  useEffect(() => {
    if (summary.status !== 'ready' || facultyDirectory.status !== 'ready') return

    let active = true
    const currentYearId = summary.data.currentAcademicYear?.id
    const populateFaculty = async () => {
      await Promise.resolve()
      if (active) setFacultyOverview({ status: 'loading' })
      try {
        const items = await Promise.all(facultyDirectory.data.items.map(async (faculty) => {
          if (currentYearId == null) {
            return { faculty, assignments: [], availableSlots: null, totalSlots: null }
          }
          const [assignments, availability] = await Promise.all([
            phase6Api.facultySubjects(faculty.id, currentYearId),
            phase6Api.facultyAvailability(faculty.id, currentYearId),
          ])
          return {
            faculty,
            assignments: assignments.data,
            availableSlots: availability.data.filter((slot) => slot.available).length,
            totalSlots: availability.data.length,
          }
        }))
        if (active) setFacultyOverview({
          status: 'ready',
          data: {
            items,
            totalCount: facultyDirectory.data.totalCount,
            currentYearConfigured: currentYearId != null,
          },
        })
      } catch (cause) {
        if (active) setFacultyOverview({ status: 'error', message: normalizeApiError(cause).message })
      }
    }
    void populateFaculty()
    return () => { active = false }
  }, [summary, facultyDirectory])

  const retry = () => setRefreshKey((key) => key + 1)
  const retryFaculty = () => {
    setFacultyOverview({ status: 'loading' })
    retry()
  }
  const now = new Date()
  const greeting = now.getHours() < 12 ? 'Good morning' : now.getHours() < 18 ? 'Good afternoon' : 'Good evening'

  const workloadByFaculty = new Map<number, number>()
  if (timetables.status === 'ready') {
    const currentYearId = summary.status === 'ready' ? summary.data.currentAcademicYear?.id : null
    if (currentYearId != null) {
      for (const timetable of timetables.data) {
        if (timetable.academicYearId !== currentYearId || timetable.status !== 'PUBLISHED') continue
        for (const entry of timetable.entries) {
          workloadByFaculty.set(entry.facultyId, (workloadByFaculty.get(entry.facultyId) ?? 0) + 1)
        }
      }
    }
  }

  const todayKey = localDateKey(now)
  const upcomingSchedules = examinations.status === 'ready'
    ? examinations.data.scheduledSubjects
      .filter(({ schedule }) => schedule.examDate >= todayKey)
      .sort((left, right) => left.schedule.examDate.localeCompare(right.schedule.examDate))
      .slice(0, 8)
    : []
  const facultyOverviewState: LoadState<FacultyDashboardData> =
    summary.status === 'loading' || facultyDirectory.status === 'loading'
      ? { status: 'loading' }
      : summary.status === 'error'
        ? { status: 'error', message: summary.message }
        : facultyDirectory.status === 'error'
          ? { status: 'error', message: facultyDirectory.message }
          : facultyOverview

  return (
    <DashboardLayout role="HOD">
      <div className="space-y-7">
        <section className="flex flex-col justify-between gap-5 rounded-2xl border border-slate-200 bg-white p-5 shadow-xs sm:p-7 lg:flex-row lg:items-end">
          <div className="min-w-0">
            <span className="rounded-full bg-brand-50 px-2.5 py-1 text-xs font-semibold uppercase tracking-wide text-brand-700">Department HOD Overview</span>
            <h1 className="mt-3 text-2xl font-semibold tracking-tight text-slate-950 sm:text-3xl">
              {greeting}{user?.fullName ? `, ${user.fullName.split(' ')[0]}` : ''}
            </h1>
            <DataView state={summary} onRetry={retry}>
              {(data) => (
                <p className="mt-2 text-sm text-slate-600">
                  {data.departmentName} <span className="font-medium text-slate-500">({data.departmentCode})</span>
                  {data.currentAcademicYear ? ` · ${data.currentAcademicYear.yearCode}` : ' · No current academic year configured'}
                </p>
              )}
            </DataView>
          </div>
          <Button variant="outline" onClick={retry} leftIcon={<RefreshCw className="h-4 w-4" aria-hidden="true" />}>Refresh data</Button>
        </section>

        <section aria-label="Department overview">
          <h2 className="mb-3 text-base font-semibold text-slate-900">Department overview</h2>
          <DataView state={summary} onRetry={retry}>
            {(data) => (
              <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-6">
                <MetricCard label="Students" value={formatNumber(data.totalStudents)} detail={`${formatNumber(data.activeStudents)} active`} icon={GraduationCap} href="/students" tone="blue" />
                <MetricCard label="Active students" value={formatNumber(data.activeStudents)} detail="Active academic status" icon={Users} href="/students" tone="teal" />
                <MetricCard label="Faculty" value={formatNumber(data.totalFaculty)} detail={`${formatNumber(data.activeFaculty)} active`} icon={Award} href="/faculty" tone="violet" />
                <MetricCard label="Programs" value={formatNumber(data.totalPrograms)} detail="Assigned department programs" icon={BookOpen} href="/academic-programs" tone="amber" />
                <MetricCard label="Subjects" value={formatNumber(data.totalSubjects)} detail="Department subjects" icon={BookOpen} href="/subjects" tone="slate" />
                <MetricCard label="Academic year" value={data.currentAcademicYear?.yearCode ?? 'Not set'} detail={`${formatNumber(data.currentSemesters.length)} department semesters`} icon={CalendarDays} href="/academic-years" tone="blue" />
              </div>
            )}
          </DataView>
        </section>

        <section className="grid gap-4 xl:grid-cols-2" aria-label="Academic year and semester overview">
          <Card title="Current academic year" subtitle="Institutional academic calendar, scoped to this department's semesters">
            <DataView state={summary} onRetry={retry}>
              {(data) => !data.currentAcademicYear
                ? <EmptyState title="No current academic year" description="No academic year is marked current in the records." />
                : <>
                  <SummaryLine label="Academic year" value={data.currentAcademicYear.yearCode} />
                  <SummaryLine label="Starts" value={formatDate(data.currentAcademicYear.startDate)} />
                  <SummaryLine label="Ends" value={formatDate(data.currentAcademicYear.endDate)} />
                  {data.currentSemesters.length === 0
                    ? <p className="mt-3 text-sm text-slate-500">No semesters are configured for this department in the current year.</p>
                    : <ul className="mt-3 divide-y divide-slate-100 border-t border-slate-100">
                      {data.currentSemesters.map((semester) => (
                        <li key={semester.id} className="flex flex-col gap-1 py-3 sm:flex-row sm:items-center sm:justify-between">
                          <span className="text-sm font-medium text-slate-800">{semester.programName} · {semester.name}</span>
                          <span className="text-xs text-slate-500">{semester.status} · {formatDate(semester.startDate)} – {formatDate(semester.endDate)}</span>
                        </li>
                      ))}
                    </ul>}
                </>}
            </DataView>
          </Card>

          <Card title="Student distribution by program" subtitle="Current program relationships for department students">
            <DataView state={summary} onRetry={retry}>
              {(data) => data.studentsByProgram.length === 0
                ? <EmptyState title="No student distribution" description="Program counts will appear when department student records are available." />
                : <div className="h-72 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={data.studentsByProgram} margin={{ top: 8, right: 12, bottom: 40, left: 0 }}>
                      <CartesianGrid strokeDasharray="3 3" vertical={false} />
                      <XAxis dataKey="programName" angle={-20} textAnchor="end" interval={0} height={55} tick={{ fontSize: 10 }} />
                      <YAxis allowDecimals={false} />
                      <Tooltip />
                      <Bar dataKey="studentCount" name="Students" fill="#2563eb" radius={[5, 5, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>}
            </DataView>
          </Card>

          <Card title="Student distribution by semester" subtitle="Based on each student's recorded current semester" className="xl:col-span-2">
            <DataView state={summary} onRetry={retry}>
              {(data) => data.studentsBySemester.length === 0
                ? <EmptyState title="No semester distribution" description="Semester counts will appear when students are assigned to a current semester." />
                : <div className="h-72 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={data.studentsBySemester.map((row) => ({
                      ...row,
                      label: `${row.programName} · ${row.semesterNumber == null ? 'Unassigned' : `Sem ${row.semesterNumber}`}`,
                    }))} margin={{ top: 8, right: 12, bottom: 55, left: 0 }}>
                      <CartesianGrid strokeDasharray="3 3" vertical={false} />
                      <XAxis dataKey="label" angle={-25} textAnchor="end" interval={0} height={68} tick={{ fontSize: 10 }} />
                      <YAxis allowDecimals={false} />
                      <Tooltip />
                      <Bar dataKey="studentCount" name="Students" fill="#0f766e" radius={[5, 5, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>}
            </DataView>
          </Card>
        </section>

        <section className="grid gap-4 xl:grid-cols-2" aria-label="Faculty overview">
          <Card title="Department faculty" subtitle="Faculty list with current-year subject assignments, availability, and scheduled periods"
            action={<Link to="/faculty" className="text-sm font-medium text-brand-700 hover:text-brand-900">Open faculty <ArrowRight className="inline h-4 w-4" /></Link>}>
            <DataView state={facultyOverviewState} onRetry={retryFaculty}>
              {(data) => data.items.length === 0
                ? <EmptyState title="No faculty records" description="Faculty assigned to this department will appear here." />
                : <>
                  {!data.currentYearConfigured && <p className="mb-3 rounded-lg bg-amber-50 p-3 text-xs text-amber-900">Current-year subject assignments and availability are unavailable because no current academic year is configured.</p>}
                  <ul className="divide-y divide-slate-100">
                    {data.items.map((item) => (
                      <li key={item.faculty.id} className="py-3 first:pt-0">
                        <div className="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between">
                          <div className="min-w-0">
                            <Link to={`/faculty/${item.faculty.id}`} className="text-sm font-semibold text-slate-900 hover:text-brand-700">{item.faculty.fullName}</Link>
                            <p className="text-xs text-slate-500">{item.faculty.designation} · {item.faculty.employeeCode} · {item.faculty.employmentStatus}</p>
                            <p className="mt-1 text-xs leading-5 text-slate-600">
                              {item.assignments.length
                                ? item.assignments.map((assignment) => `${assignment.subjectCode} ${assignment.subjectName}`).join(', ')
                                : data.currentYearConfigured ? 'No current-year subject assignments recorded.' : 'Current-year assignments not available.'}
                            </p>
                          </div>
                          <div className="grid shrink-0 grid-cols-2 gap-x-4 gap-y-1 text-right sm:text-left">
                            <span className="text-xs text-slate-500">Available slots</span>
                            <span className="text-xs font-semibold text-slate-800">{item.availableSlots == null ? '—' : `${formatNumber(item.availableSlots)} / ${formatNumber(item.totalSlots ?? 0)}`}</span>
                            <span className="text-xs text-slate-500">Current-year periods</span>
                            <span className="text-xs font-semibold text-slate-800">{data.currentYearConfigured ? formatNumber(workloadByFaculty.get(item.faculty.id) ?? 0) : '—'}</span>
                          </div>
                        </div>
                      </li>
                    ))}
                  </ul>
                  {data.totalCount > data.items.length && <p className="mt-3 border-t border-slate-100 pt-3 text-xs text-slate-500">Showing {formatNumber(data.items.length)} of {formatNumber(data.totalCount)} department faculty. Use the faculty module to browse the full list.</p>}
                </>}
            </DataView>
          </Card>

          <Card title="Timetable overview" subtitle="Department schedules and workload from recorded timetable entries"
            action={<Link to="/timetables" className="text-sm font-medium text-brand-700 hover:text-brand-900">Open timetables <ArrowRight className="inline h-4 w-4" /></Link>}>
            <DataView state={timetables} onRetry={retry}>
              {(data) => data.length === 0
                ? <EmptyState title="No department timetables" description="Published and draft schedules will appear when timetable records exist." />
                : <>
                  <SummaryLine label="Timetables" value={formatNumber(data.length)} />
                  <SummaryLine label="Published" value={formatNumber(data.filter((item) => item.status === 'PUBLISHED').length)} />
                  <SummaryLine label="Draft" value={formatNumber(data.filter((item) => item.status === 'DRAFT').length)} />
                  <SummaryLine label="Periods in published timetables" value={formatNumber(data.filter((item) => item.status === 'PUBLISHED').reduce((total, item) => total + item.entries.length, 0))} />
                  <ul className="mt-3 divide-y divide-slate-100 border-t border-slate-100">
                    {data.slice(0, 5).map((timetable) => (
                      <li key={timetable.id} className="flex items-center justify-between gap-3 py-2.5">
                        <span className="truncate text-sm text-slate-700">{timetable.programName} · Semester {timetable.semesterNumber} · {timetable.academicYearCode}</span>
                        <span className="shrink-0 text-xs font-medium text-slate-500">{timetable.status}</span>
                      </li>
                    ))}
                  </ul>
                </>}
            </DataView>
          </Card>
        </section>

        <section className="grid gap-4 xl:grid-cols-2" aria-label="Academic performance and examinations">
          <Card title="Examination performance" subtitle="Recorded examination results and subject averages from this department"
            action={<Link to="/examinations" className="text-sm font-medium text-brand-700 hover:text-brand-900">Open examinations <ArrowRight className="inline h-4 w-4" /></Link>}>
            <DataView state={examinations} onRetry={retry}>
              {(data) => data.report.results === 0
                ? <EmptyState title="No examination results" description="Performance analytics will appear after results are recorded." />
                : <>
                  <div className="grid grid-cols-2 gap-3">
                    <SummaryLine label="Examinations" value={formatNumber(data.totalExaminations)} />
                    <SummaryLine label="Examinations with published results" value={formatNumber(data.examinations.filter((exam) => exam.status === 'PUBLISHED').length)} />
                    <SummaryLine label="Results recorded" value={formatNumber(data.report.results)} />
                    <SummaryLine label="Passed" value={formatNumber(data.report.passed)} />
                    <SummaryLine label="Department average" value={formatPercentage(data.report.averagePercentage)} />
                  </div>
                  {data.report.subjectPerformance.length > 0 && <div className="mt-4 h-64 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={data.report.subjectPerformance} layout="vertical" margin={{ top: 4, right: 12, bottom: 4, left: 8 }}>
                        <CartesianGrid strokeDasharray="3 3" horizontal={false} />
                        <XAxis type="number" domain={[0, 100]} unit="%" />
                        <YAxis type="category" dataKey="subjectCode" width={76} tick={{ fontSize: 10 }} />
                        <Tooltip formatter={(value) => [`${Number(value).toFixed(1)}%`, 'Average']} />
                        <Bar dataKey="averagePercentage" name="Average percentage" fill="#7c3aed" radius={[0, 5, 5, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>}
                </>}
            </DataView>
          </Card>

          <Card title="Upcoming examination schedules" subtitle="Schedules from the next examinations in this department">
            <DataView state={examinations} onRetry={retry}>
              {() => upcomingSchedules.length === 0
                ? <EmptyState title="No upcoming schedules" description="There are no upcoming scheduled subjects in the retrieved department examinations." />
                : <ul className="divide-y divide-slate-100">
                  {upcomingSchedules.map(({ examinationName, examCode, schedule }) => (
                    <li key={schedule.id} className="flex flex-col gap-1 py-3 first:pt-0 sm:flex-row sm:items-center sm:justify-between">
                      <div>
                        <p className="text-sm font-medium text-slate-800">{schedule.subjectCode} · {schedule.subjectName}</p>
                        <p className="text-xs text-slate-500">{examinationName} ({examCode})</p>
                      </div>
                      <span className="text-xs text-slate-600">{formatDate(schedule.examDate)} · {schedule.startTime}</span>
                    </li>
                  ))}
                </ul>}
            </DataView>
          </Card>
        </section>

        <section className="grid gap-4 xl:grid-cols-2" aria-label="Attendance and academic attention">
          <Card title="Attendance summary" subtitle="Closed attendance sessions visible to your department"
            action={<Link to="/attendance" className="text-sm font-medium text-brand-700 hover:text-brand-900">Open attendance <ArrowRight className="inline h-4 w-4" /></Link>}>
            <DataView state={attendance} onRetry={retry}>
              {(data) => data.totalClassesConducted === 0
                ? <EmptyState title="No closed attendance sessions" description="Attendance metrics will appear when department sessions are closed and recorded." />
                : <>
                  <div className="mb-3 rounded-lg bg-brand-50 px-3 py-3">
                    <p className="text-xs font-medium text-brand-800">Department attendance</p>
                    <p className="mt-1 text-2xl font-semibold text-brand-900">{formatPercentage(data.overallAttendancePercentage)}</p>
                  </div>
                  <SummaryLine label="Classes conducted" value={formatNumber(data.totalClassesConducted)} />
                  <SummaryLine label="Present records" value={formatNumber(data.presentCount)} />
                  <SummaryLine label="Absent records" value={formatNumber(data.absentCount)} />
                  {data.subjects.length > 0 && <div className="mt-4 h-56 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={data.subjects} margin={{ top: 8, right: 12, bottom: 42, left: 0 }}>
                        <CartesianGrid strokeDasharray="3 3" vertical={false} />
                        <XAxis dataKey="subjectName" angle={-20} textAnchor="end" interval={0} height={58} tick={{ fontSize: 10 }} />
                        <YAxis domain={[0, 100]} unit="%" />
                        <Tooltip formatter={(value) => [`${Number(value).toFixed(1)}%`, 'Attendance']} />
                        <Bar dataKey="attendancePercentage" name="Attendance" fill="#0f766e" radius={[5, 5, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>}
                </>}
            </DataView>
          </Card>

          <Card title="Students requiring academic attention" subtitle="Only existing risk assessments and attendance shortage records are shown"
            action={<Link to="/risk-intelligence" className="text-sm font-medium text-brand-700 hover:text-brand-900">Open risk intelligence <ArrowRight className="inline h-4 w-4" /></Link>}>
            <div className="space-y-5">
              <div>
                <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Recorded risk assessments</p>
                <DataView state={risks} onRetry={retry}>
                  {(data) => {
                    const attention = data.assessments.filter((item) => item.riskLevel === 'HIGH' || item.riskLevel === 'MEDIUM').slice(0, 5)
                    return attention.length === 0
                      ? <EmptyState title="No elevated risk assessments" description="No high- or medium-risk student assessment is currently recorded for this department." />
                      : <ul className="divide-y divide-slate-100">
                        {attention.map((item) => (
                          <li key={item.id} className="py-2.5 first:pt-0">
                            <Link to={`/students/${item.studentId}`} className="text-sm font-medium text-slate-800 hover:text-brand-700">{item.studentName}</Link>
                            <p className="text-xs text-slate-500">{item.enrollmentNumber} · {item.riskLevel} · {item.explanationSummary}</p>
                          </li>
                        ))}
                      </ul>
                  }}
                </DataView>
              </div>
              <div className="border-t border-slate-100 pt-4">
                <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">Recorded attendance shortage</p>
                <DataView state={attendance} onRetry={retry}>
                  {(data) => {
                    const atRisk = data.students.filter((student) => student.atRisk).slice(0, 5)
                    return atRisk.length === 0
                      ? <EmptyState title="No attendance shortage records" description="No student below the configured attendance threshold is present in the closed-session analytics." />
                      : <ul className="divide-y divide-slate-100">
                        {atRisk.map((student) => (
                          <li key={student.studentId} className="py-2.5 first:pt-0">
                            <Link to={`/students/${student.studentId}`} className="text-sm font-medium text-slate-800 hover:text-brand-700">{student.studentName}</Link>
                            <p className="text-xs text-slate-500">{student.enrollmentNumber} · {formatPercentage(student.attendancePercentage)} attendance</p>
                          </li>
                        ))}
                      </ul>
                  }}
                </DataView>
              </div>
            </div>
          </Card>
        </section>

        <section aria-label="Department quick navigation">
          <h2 className="mb-3 text-base font-semibold text-slate-900">Department quick navigation</h2>
          <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
            <QuickAction to="/students" label="Department students" icon={GraduationCap} />
            <QuickAction to="/faculty" label="Department faculty" icon={Users} />
            <QuickAction to="/academic-programs" label="Programs" icon={BookOpen} />
            <QuickAction to="/subjects" label="Subjects & assignments" icon={BookOpen} />
            <QuickAction to="/semesters" label="Semester management" icon={CalendarDays} />
            <QuickAction to="/timetables" label="Timetables & workload" icon={Clock3} />
            <QuickAction to="/examinations" label="Examinations & results" icon={Award} />
            <QuickAction to="/attendance" label="Attendance analytics" icon={Activity} />
            <QuickAction to="/risk-intelligence" label="Academic risk analytics" icon={Activity} />
          </div>
        </section>
      </div>
    </DashboardLayout>
  )
}
