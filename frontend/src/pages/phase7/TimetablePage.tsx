import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { CalendarClock, CheckCircle2, Plus, RefreshCw, Sparkles, Trash2 } from 'lucide-react'
import { normalizeApiError } from '@/api/axiosClient'
import { phase6Api } from '@/api/phase6Api'
import { phase7Api } from '@/api/phase7Api'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import { useAuth } from '@/auth/useAuth'
import type { AcademicProgramResponse, AcademicYearResponse, FacultyResponse, SemesterResponse, SubjectResponse } from '@/types/phase6'
import type {
  Classroom,
  DayOfWeek,
  Timetable,
  TimetableEntry,
  TimetableEntryInput,
  TimetablePeriodInput,
  TimetableSlotType,
} from '@/types/phase7'

const FIELD =
  'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 shadow-xs outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-100'
const DAYS: DayOfWeek[] = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY']

type Requirement = { subjectId: string; facultyId: string; lecturesPerWeek: string; preferredClassroomId: string }
type PeriodDraft = TimetablePeriodInput & { key: string }

export function TimetablePage() {
  const { user } = useAuth()
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [timetables, setTimetables] = useState<Timetable[]>([])
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [semesters, setSemesters] = useState<SemesterResponse[]>([])
  const [programs, setPrograms] = useState<AcademicProgramResponse[]>([])
  const [years, setYears] = useState<AcademicYearResponse[]>([])
  const [subjects, setSubjects] = useState<SubjectResponse[]>([])
  const [faculty, setFaculty] = useState<FacultyResponse[]>([])
  const [classrooms, setClassrooms] = useState<Classroom[]>([])
  const [creating, setCreating] = useState(false)
  const [generationMode, setGenerationMode] = useState(false)
  const [periods, setPeriods] = useState<PeriodDraft[]>([])
  const [requirements, setRequirements] = useState<Requirement[]>([])
  const [selectedSemesterId, setSelectedSemesterId] = useState('')
  const [title, setTitle] = useState('')
  const [effectiveFrom, setEffectiveFrom] = useState('')
  const [effectiveTo, setEffectiveTo] = useState('')
  const [maxLoad, setMaxLoad] = useState('20')
  const [editingEntry, setEditingEntry] = useState<number | null>(null)
  const [entryForm, setEntryForm] = useState<TimetableEntryInput>({
    subjectId: 0,
    facultyId: 0,
    classroomId: 0,
    periodId: 0,
    slotType: 'LECTURE',
  })
  const [filterMode, setFilterMode] = useState<'class' | 'faculty' | 'classroom'>('class')
  const [filterFacultyId, setFilterFacultyId] = useState('')
  const [filterClassroomId, setFilterClassroomId] = useState('')
  const isManager = user?.role === 'SUPER_ADMIN' || user?.role === 'COLLEGE_ADMIN' || user?.role === 'HOD'
  const selectedTimetable = timetables.find((timetable) => timetable.id === selectedId) ?? null
  const selectedSemester = semesters.find((semester) => String(semester.id) === selectedSemesterId)

  async function loadLookups() {
    const [semesterPage, programPage, yearPage, subjectPage, roomResult] = await Promise.all([
      phase6Api.semesters({ page: 0, size: 100 }),
      phase6Api.programs({ page: 0, size: 100 }),
      phase6Api.academicYears({ page: 0, size: 100 }),
      phase6Api.subjects({ page: 0, size: 100 }),
      phase7Api.classrooms(),
    ])
    setSemesters(semesterPage.data.content)
    setPrograms(programPage.data.content)
    setYears(yearPage.data.content)
    setSubjects(subjectPage.data.content)
    setClassrooms(roomResult.data)
    if (user?.role === 'FACULTY') {
      const profile = await phase6Api.facultyMe()
      setFaculty([profile.data])
      setFilterFacultyId(String(profile.data.id))
    } else {
      const facultyPage = await phase6Api.faculty({ page: 0, size: 100 })
      setFaculty(facultyPage.data.content)
    }
  }

  async function loadTimetables() {
    const result = user?.role === 'STUDENT' || user?.role === 'FACULTY'
      ? await phase7Api.myTimetable()
      : await phase7Api.timetables()
    setTimetables(result.data)
    setSelectedId((current) => current && result.data.some((item) => item.id === current)
      ? current
      : result.data[0]?.id ?? null)
  }

  useEffect(() => {
    void (async () => {
      setLoading(true)
      try {
        await Promise.all([loadTimetables(), isManager ? loadLookups() : Promise.resolve()])
      } catch (requestError) {
        setError(normalizeApiError(requestError).message)
      } finally {
        setLoading(false)
      }
    })()
    // Load data when the authenticated role changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user?.role])

  const days = useMemo(() => DAYS, [])

  function addPeriod() {
    const day = 'MONDAY' as DayOfWeek
    const number = periods.filter((period) => period.dayOfWeek === day).length + 1
    setPeriods((current) => [...current, {
      key: `${Date.now()}-${Math.random()}`,
      dayOfWeek: day,
      periodNumber: number,
      label: `Period ${number}`,
      startTime: '09:00',
      endTime: '10:00',
      slotType: 'LECTURE',
    }])
  }

  function updatePeriod(key: string, values: Partial<PeriodDraft>) {
    setPeriods((current) => current.map((period) => period.key === key ? { ...period, ...values } : period))
  }

  function addRequirement() {
    setRequirements((current) => [...current, {
      subjectId: '',
      facultyId: '',
      lecturesPerWeek: '1',
      preferredClassroomId: '',
    }])
  }

  function updateRequirement(index: number, values: Partial<Requirement>) {
    setRequirements((current) => current.map((item, i) => i === index ? { ...item, ...values } : item))
  }

  function applySemester(value: string) {
    setSelectedSemesterId(value)
    const semester = semesters.find((item) => String(item.id) === value)
    setEffectiveFrom(semester?.startDate ?? '')
    setEffectiveTo(semester?.endDate ?? '')
    setTitle(semester ? `${semester.programCode} ${semester.name} timetable` : '')
  }

  async function createSchedule(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!selectedSemester) return
    setBusy(true)
    setError('')
    setNotice('')
    const periodPayload = periods.map((period) => ({
      dayOfWeek: period.dayOfWeek,
      periodNumber: period.periodNumber,
      label: period.label,
      startTime: period.startTime,
      endTime: period.endTime,
      slotType: period.slotType,
    }))
    try {
      const body = {
        programId: selectedSemester.programId,
        semesterId: selectedSemester.id,
        academicYearId: selectedSemester.academicYearId,
        title,
        effectiveFrom,
        effectiveTo: effectiveTo || null,
        periods: periodPayload,
      }
      const result = generationMode
        ? await phase7Api.generateTimetable({
            ...body,
            subjects: requirements.map((item) => ({
              subjectId: Number(item.subjectId),
              facultyId: Number(item.facultyId),
              lecturesPerWeek: Number(item.lecturesPerWeek),
              preferredClassroomId: item.preferredClassroomId ? Number(item.preferredClassroomId) : null,
            })),
            maxLecturesPerFacultyPerWeek: maxLoad ? Number(maxLoad) : null,
          })
        : await phase7Api.createTimetable(body)
      setNotice(generationMode ? 'A draft timetable was generated from the supplied constraints.' : 'Draft timetable created with saved periods and breaks.')
      setCreating(false)
      setSelectedId(result.data.id)
      await loadTimetables()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function addOrUpdateEntry(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!selectedTimetable) return
    setBusy(true)
    setError('')
    try {
      if (!editingEntry) {
        const conflict = await phase7Api.checkConflict(selectedTimetable.id, entryForm)
        if (conflict.data.hasConflict) {
          setError(conflict.data.conflicts.join(' '))
          setBusy(false)
          return
        }
        await phase7Api.addTimetableEntry(selectedTimetable.id, entryForm)
        setNotice('Timetable entry added after backend conflict validation.')
      } else {
        await phase7Api.updateTimetableEntry(selectedTimetable.id, editingEntry, entryForm)
        setNotice('Timetable entry updated.')
      }
      setEditingEntry(null)
      await loadTimetables()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function deleteEntry(entry: TimetableEntry) {
    if (!selectedTimetable || !window.confirm(`Remove ${entry.subjectName} from this draft timetable?`)) return
    setBusy(true)
    try {
      await phase7Api.deleteTimetableEntry(selectedTimetable.id, entry.id)
      setNotice('Draft timetable entry removed.')
      await loadTimetables()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function approveTimetable() {
    if (!selectedTimetable || !window.confirm('Publish this timetable? The current published version for this program and semester will be archived.')) return
    setBusy(true)
    try {
      const result = await phase7Api.approveTimetable(selectedTimetable.id)
      setNotice(`Timetable version ${result.data.versionNumber} is published.`)
      await loadTimetables()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function applyFilter() {
    setBusy(true)
    setError('')
    try {
      const result = filterMode === 'faculty'
        ? await phase7Api.facultyTimetable(Number(filterFacultyId))
        : filterMode === 'classroom'
          ? await phase7Api.classroomTimetable(Number(filterClassroomId))
          : await phase7Api.timetables()
      setTimetables(result.data)
      setSelectedId(result.data[0]?.id ?? null)
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  function editEntry(entry: TimetableEntry) {
    if (!entry.periodId) return
    setEditingEntry(entry.id)
    setEntryForm({
      subjectId: entry.subjectId,
      facultyId: entry.facultyId,
      classroomId: entry.classroomId,
      periodId: entry.periodId,
      slotType: entry.slotType as Exclude<TimetableSlotType, 'BREAK'>,
    })
  }

  if (!user) return <LoadingSpinner label="Loading timetable workspace..." />

  return (
    <DashboardLayout role={user.role}>
      <div className="space-y-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p className="text-sm font-medium uppercase tracking-wide text-brand-700">Phase 7</p>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">Timetable Management</h1>
            <p className="mt-1 text-sm text-slate-600">Program + semester class schedules, persistent periods, conflict checks, and constrained generation.</p>
          </div>
          {isManager && <Button onClick={() => setCreating((current) => !current)} leftIcon={<Plus className="h-4 w-4" />}>{creating ? 'Close form' : 'Create timetable'}</Button>}
        </div>
        {error && <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</div>}
        {notice && <div role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</div>}

        {creating && isManager && (
          <Card title="Create timetable draft" subtitle="Working days are represented by their lecture and break periods. All choices are validated by the backend.">
            <form onSubmit={(event) => void createSchedule(event)} className="space-y-5">
              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <label className="space-y-1 text-sm font-medium text-slate-700">Program / semester
                  <select required className={FIELD} value={selectedSemesterId} onChange={(event) => applySemester(event.target.value)}>
                    <option value="">Select class scope</option>
                    {semesters.map((semester) => <option key={semester.id} value={semester.id}>{semester.programCode} · {semester.name} · {semester.academicYearCode}</option>)}
                  </select>
                  {selectedSemester && <span className="block text-xs font-normal text-slate-500">{programs.find((program) => program.id === selectedSemester.programId)?.name}</span>}
                </label>
                <label className="space-y-1 text-sm font-medium text-slate-700">Academic year
                  <select disabled className={FIELD} value={selectedSemester?.academicYearId ?? ''}>
                    <option value="">Derived from semester</option>
                    {years.map((year) => <option key={year.id} value={year.id}>{year.yearCode}</option>)}
                  </select>
                </label>
                <label className="space-y-1 text-sm font-medium text-slate-700">Title
                  <input required maxLength={120} className={FIELD} value={title} onChange={(event) => setTitle(event.target.value)} />
                </label>
                <div className="grid grid-cols-2 gap-2">
                  <label className="space-y-1 text-sm font-medium text-slate-700">Effective from
                    <input required type="date" className={FIELD} value={effectiveFrom} onChange={(event) => setEffectiveFrom(event.target.value)} />
                  </label>
                  <label className="space-y-1 text-sm font-medium text-slate-700">Effective to
                    <input type="date" className={FIELD} value={effectiveTo} onChange={(event) => setEffectiveTo(event.target.value)} />
                  </label>
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-3">
                <div><h3 className="font-semibold text-slate-900">Working-day periods and breaks</h3><p className="text-xs text-slate-500">Overlaps, repeated period numbers, and invalid ranges are rejected.</p></div>
                <Button type="button" size="sm" variant="outline" onClick={addPeriod} leftIcon={<Plus className="h-4 w-4" />}>Add period / break</Button>
              </div>
              {periods.length === 0 && <p className="rounded-lg border border-dashed border-slate-300 p-5 text-center text-sm text-slate-500">Add the actual working-day grid for this class. Break periods are saved and excluded from generation.</p>}
              <div className="space-y-3">
                {periods.map((period) => (
                  <div key={period.key} className="grid gap-2 rounded-lg bg-slate-50 p-3 sm:grid-cols-2 lg:grid-cols-7">
                    <select className={FIELD} value={period.dayOfWeek} onChange={(event) => updatePeriod(period.key, { dayOfWeek: event.target.value as DayOfWeek })}>
                      {days.map((day) => <option key={day}>{day}</option>)}
                    </select>
                    <input className={FIELD} type="number" min={1} value={period.periodNumber} aria-label="Period number" onChange={(event) => updatePeriod(period.key, { periodNumber: Number(event.target.value) })} />
                    <input required maxLength={60} className={FIELD} value={period.label} aria-label="Period label" onChange={(event) => updatePeriod(period.key, { label: event.target.value })} />
                    <input required type="time" className={FIELD} value={period.startTime} aria-label="Period start time" onChange={(event) => updatePeriod(period.key, { startTime: event.target.value })} />
                    <input required type="time" className={FIELD} value={period.endTime} aria-label="Period end time" onChange={(event) => updatePeriod(period.key, { endTime: event.target.value })} />
                    <select className={FIELD} value={period.slotType} aria-label="Period type" onChange={(event) => updatePeriod(period.key, { slotType: event.target.value as TimetableSlotType })}>
                      <option value="LECTURE">Lecture</option><option value="LAB">Lab</option><option value="TUTORIAL">Tutorial</option><option value="BREAK">Break</option>
                    </select>
                    <Button type="button" variant="ghost" size="sm" aria-label="Remove period" onClick={() => setPeriods((items) => items.filter((item) => item.key !== period.key))}><Trash2 className="h-4 w-4 text-red-600" /></Button>
                  </div>
                ))}
              </div>

              <label className="flex items-center gap-2 text-sm text-slate-700">
                <input type="checkbox" checked={generationMode} onChange={(event) => setGenerationMode(event.target.checked)} />
                Generate schedule automatically with backtracking and conflict checks
              </label>
              {generationMode && (
                <div className="space-y-3 rounded-xl border border-brand-100 bg-brand-50/40 p-4">
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <div><h3 className="font-semibold text-slate-900">Subject lecture requirements</h3><p className="text-xs text-slate-500">Enter actual weekly lectures and the faculty assignment for each subject.</p></div>
                    <Button type="button" size="sm" variant="outline" onClick={addRequirement}>Add subject requirement</Button>
                  </div>
                  {requirements.map((item, index) => (
                    <div key={`${index}-${item.subjectId}`} className="grid gap-2 sm:grid-cols-2 lg:grid-cols-5">
                      <select required className={FIELD} value={item.subjectId} onChange={(event) => updateRequirement(index, { subjectId: event.target.value })}>
                        <option value="">Subject</option>{subjects.filter((subject) => subject.active).map((subject) => <option key={subject.id} value={subject.id}>{subject.code} · {subject.name}</option>)}
                      </select>
                      <select required className={FIELD} value={item.facultyId} onChange={(event) => updateRequirement(index, { facultyId: event.target.value })}>
                        <option value="">Assigned faculty</option>{faculty.filter((teacher) => teacher.employmentStatus === 'ACTIVE').map((teacher) => <option key={teacher.id} value={teacher.id}>{teacher.fullName}</option>)}
                      </select>
                      <input required type="number" min={1} max={60} className={FIELD} aria-label="Lectures per week" value={item.lecturesPerWeek} onChange={(event) => updateRequirement(index, { lecturesPerWeek: event.target.value })} />
                      <select className={FIELD} value={item.preferredClassroomId} onChange={(event) => updateRequirement(index, { preferredClassroomId: event.target.value })}>
                        <option value="">Auto-choose room</option>{classrooms.filter((room) => room.available).map((room) => <option key={room.id} value={room.id}>{room.roomNumber} · {room.capacity}</option>)}
                      </select>
                      <Button type="button" variant="ghost" size="sm" onClick={() => setRequirements((current) => current.filter((_, i) => i !== index))}><Trash2 className="h-4 w-4 text-red-600" />Remove</Button>
                    </div>
                  ))}
                  <label className="block max-w-xs space-y-1 text-sm text-slate-700">Maximum lectures per faculty each week
                    <input type="number" min={1} max={60} className={FIELD} value={maxLoad} onChange={(event) => setMaxLoad(event.target.value)} />
                  </label>
                </div>
              )}
              <div className="flex flex-wrap gap-2">
                <Button type="submit" isLoading={busy} disabled={periods.length === 0} leftIcon={generationMode ? <Sparkles className="h-4 w-4" /> : <CalendarClock className="h-4 w-4" />}>
                  {generationMode ? 'Generate draft' : 'Create draft'}
                </Button>
                <Button type="button" variant="outline" onClick={() => setCreating(false)}>Cancel</Button>
              </div>
            </form>
          </Card>
        )}

        <div className="grid gap-5 xl:grid-cols-[minmax(280px,0.7fr)_minmax(0,1.3fr)]">
          <Card title="Schedules" subtitle="Select an existing class timetable or view by assigned faculty / classroom.">
            <div className="mb-4 grid gap-2 sm:grid-cols-2">
              <select className={FIELD} value={filterMode} onChange={(event) => setFilterMode(event.target.value as typeof filterMode)}>
                <option value="class">Class schedules</option><option value="faculty">Faculty timetable</option><option value="classroom">Classroom timetable</option>
              </select>
              {filterMode === 'faculty' ? <select className={FIELD} value={filterFacultyId} onChange={(event) => setFilterFacultyId(event.target.value)}>
                <option value="">Select faculty</option>{faculty.map((teacher) => <option key={teacher.id} value={teacher.id}>{teacher.fullName}</option>)}
              </select> : filterMode === 'classroom' ? <select className={FIELD} value={filterClassroomId} onChange={(event) => setFilterClassroomId(event.target.value)}>
                <option value="">Select classroom</option>{classrooms.map((room) => <option key={room.id} value={room.id}>{room.buildingName} · {room.roomNumber}</option>)}
              </select> : <span className="text-xs text-slate-500 sm:self-center">Class scope uses program + semester.</span>}
              <Button size="sm" variant="outline" onClick={() => void applyFilter()} disabled={busy || (filterMode === 'faculty' && !filterFacultyId) || (filterMode === 'classroom' && !filterClassroomId)} leftIcon={<RefreshCw className="h-4 w-4" />}>Apply view</Button>
            </div>
            {timetables.length === 0 ? <EmptyText text="No timetable records are available for this view." /> : (
              <div className="space-y-2">
                {timetables.map((item) => (
                  <button key={item.id} type="button" onClick={() => setSelectedId(item.id)} className={`w-full rounded-lg border p-3 text-left transition ${selectedId === item.id ? 'border-brand-300 bg-brand-50' : 'border-slate-200 hover:bg-slate-50'}`}>
                    <div className="flex items-center justify-between gap-2"><span className="font-semibold text-slate-900">{item.title}</span><Badge tone={item.status === 'PUBLISHED' ? 'success' : item.status === 'DRAFT' ? 'warning' : 'neutral'}>{item.status}</Badge></div>
                    <p className="mt-1 text-xs text-slate-600">{item.programName} · Semester {item.semesterNumber} · {item.academicYearCode} · v{item.versionNumber}</p>
                    <p className="mt-1 text-xs text-slate-500">{item.entries.length} entries · {item.periods.length} configured periods</p>
                  </button>
                ))}
              </div>
            )}
          </Card>

          <div className="space-y-5">
            {loading ? <LoadingSpinner label="Loading timetables..." /> : selectedTimetable ? (
              <>
                <Card title={selectedTimetable.title} subtitle={`${selectedTimetable.programName} · Semester ${selectedTimetable.semesterNumber} · ${selectedTimetable.academicYearCode}`}>
                  <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
                    <div className="flex items-center gap-2"><Badge tone={selectedTimetable.status === 'PUBLISHED' ? 'success' : 'warning'}>{selectedTimetable.status}</Badge><span className="text-sm text-slate-500">Effective {selectedTimetable.effectiveFrom}{selectedTimetable.effectiveTo ? ` to ${selectedTimetable.effectiveTo}` : ''}</span></div>
                    {isManager && selectedTimetable.status === 'DRAFT' && <Button size="sm" onClick={() => void approveTimetable()} disabled={busy} leftIcon={<CheckCircle2 className="h-4 w-4" />}>Review & publish</Button>}
                  </div>
                  <TimetableGrid timetable={selectedTimetable} canEdit={Boolean(isManager && selectedTimetable.status === 'DRAFT')} onEdit={editEntry} onDelete={(entry) => void deleteEntry(entry)} />
                </Card>

                {isManager && selectedTimetable.status === 'DRAFT' && (
                  <Card title={editingEntry ? 'Adjust timetable entry' : 'Add a manual lecture'} subtitle="The backend checks program mapping, faculty assignment/availability, room capacity, and time conflicts.">
                    <form onSubmit={(event) => void addOrUpdateEntry(event)} className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
                      <select required className={FIELD} value={entryForm.periodId || ''} onChange={(event) => {
                        const period = selectedTimetable.periods.find((item) => item.id === Number(event.target.value))
                        setEntryForm({ ...entryForm, periodId: Number(event.target.value), slotType: (period?.slotType === 'BREAK' ? 'LECTURE' : period?.slotType ?? 'LECTURE') as Exclude<TimetableSlotType, 'BREAK'> })
                      }}>
                        <option value="">Lecture period</option>{selectedTimetable.periods.filter((period) => period.slotType !== 'BREAK').map((period) => <option key={period.id} value={period.id}>{period.dayOfWeek} · {period.label} · {period.startTime}-{period.endTime}</option>)}
                      </select>
                      <select required className={FIELD} value={entryForm.subjectId || ''} onChange={(event) => setEntryForm({ ...entryForm, subjectId: Number(event.target.value) })}>
                        <option value="">Subject</option>{subjects.filter((subject) => subject.active).map((subject) => <option key={subject.id} value={subject.id}>{subject.code} · {subject.name}</option>)}
                      </select>
                      <select required className={FIELD} value={entryForm.facultyId || ''} onChange={(event) => setEntryForm({ ...entryForm, facultyId: Number(event.target.value) })}>
                        <option value="">Faculty</option>{faculty.filter((teacher) => teacher.employmentStatus === 'ACTIVE').map((teacher) => <option key={teacher.id} value={teacher.id}>{teacher.fullName}</option>)}
                      </select>
                      <select required className={FIELD} value={entryForm.classroomId || ''} onChange={(event) => setEntryForm({ ...entryForm, classroomId: Number(event.target.value) })}>
                        <option value="">Classroom</option>{classrooms.filter((room) => room.available).map((room) => <option key={room.id} value={room.id}>{room.roomNumber} · {room.capacity}</option>)}
                      </select>
                      <Button type="submit" isLoading={busy} disabled={!entryForm.periodId || !entryForm.subjectId || !entryForm.facultyId || !entryForm.classroomId}>{editingEntry ? 'Save adjustment' : 'Validate & add'}</Button>
                      {editingEntry && <Button type="button" variant="outline" onClick={() => setEditingEntry(null)}>Cancel edit</Button>}
                    </form>
                  </Card>
                )}
              </>
            ) : <Card><EmptyText text="Choose a timetable to view its grid, periods, and entries." /></Card>}
          </div>
        </div>
      </div>
    </DashboardLayout>
  )
}

function TimetableGrid({ timetable, canEdit, onEdit, onDelete }: {
  timetable: Timetable
  canEdit: boolean
  onEdit: (entry: TimetableEntry) => void
  onDelete: (entry: TimetableEntry) => void
}) {
  const periodNumbers = [...new Set(timetable.periods.map((period) => period.periodNumber))].sort((a, b) => a - b)
  const entryByPeriod = new Map(timetable.entries.map((entry) => [entry.periodId, entry]))
  if (timetable.periods.length === 0) return <EmptyText text="This timetable has no saved period configuration." />
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[900px] border-collapse text-left text-xs">
        <thead><tr><th className="border border-slate-200 bg-slate-50 p-2">Period</th>{DAYS.map((day) => <th key={day} className="border border-slate-200 bg-slate-50 p-2">{day.slice(0, 3)}</th>)}</tr></thead>
        <tbody>
          {periodNumbers.map((number) => (
            <tr key={number}>
              <th className="border border-slate-200 bg-slate-50 p-2">#{number}</th>
              {DAYS.map((day) => {
                const period = timetable.periods.find((item) => item.dayOfWeek === day && item.periodNumber === number)
                if (!period) return <td key={day} className="border border-slate-200 bg-slate-50/60 p-2" />
                const entry = entryByPeriod.get(period.id)
                return <td key={day} className={`min-w-28 border border-slate-200 p-2 align-top ${period.slotType === 'BREAK' ? 'bg-amber-50' : 'bg-white'}`}>
                  <p className="font-semibold text-slate-700">{period.label}</p>
                  <p className="text-[11px] text-slate-500">{period.startTime}–{period.endTime}</p>
                  {period.slotType === 'BREAK' ? <Badge tone="warning">Break</Badge> : entry ? (
                    <div className="mt-1">
                      <p className="font-medium text-slate-900">{entry.subjectName}</p>
                      <p className="text-slate-600">{entry.facultyName}</p>
                      <p className="text-slate-500">{entry.classroomName}</p>
                      {canEdit && <div className="mt-2 flex gap-2">
                        <button type="button" className="text-brand-700 hover:underline" onClick={() => onEdit(entry)}>Edit</button>
                        <button type="button" className="text-red-700 hover:underline" onClick={() => onDelete(entry)}>Remove</button>
                      </div>}
                    </div>
                  ) : <span className="mt-1 inline-block text-slate-400">Unassigned</span>}
                </td>
              })}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

function EmptyText({ text }: { text: string }) {
  return <div className="rounded-lg border border-dashed border-slate-300 px-4 py-8 text-center text-sm text-slate-500">{text}</div>
}
