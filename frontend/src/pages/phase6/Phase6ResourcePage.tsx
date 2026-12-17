import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { ChevronLeft, ChevronRight, Eye, Pencil, Plus, Power, Search, Trash2 } from 'lucide-react'
import { phase6Api } from '@/api/phase6Api'
import { normalizeApiError } from '@/api/axiosClient'
import { useAuth } from '@/auth/useAuth'
import { RecordFormDialog, type FormField, type FormOption } from '@/components/phase6/RecordFormDialog'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import type { UserRole } from '@/types/auth'
import type {
  AcademicProgramResponse,
  AcademicYearResponse,
  DepartmentResponse,
  PagedResponse,
  SemesterResponse,
  SubjectResponse,
} from '@/types/phase6'

export type Phase6Resource =
  | 'departments' | 'programs' | 'years' | 'semesters' | 'subjects'
  | 'program-subjects' | 'students' | 'faculty'

type DataRecord = Record<string, unknown>
type LookupData = {
  departments: DepartmentResponse[]
  programs: AcademicProgramResponse[]
  years: AcademicYearResponse[]
  subjects: SubjectResponse[]
  semesters: SemesterResponse[]
}

const EMPTY_LOOKUPS: LookupData = { departments: [], programs: [], years: [], subjects: [], semesters: [] }

const PAGE_TITLES: Record<Phase6Resource, string> = {
  departments: 'Department Management',
  programs: 'Academic Programs',
  years: 'Academic Years',
  semesters: 'Semesters',
  subjects: 'Subjects',
  'program-subjects': 'Program-Subject Mapping',
  students: 'Student Management',
  faculty: 'Faculty Management',
}

const STATUS_OPTIONS: Partial<Record<Phase6Resource, string[]>> = {
  students: ['ACTIVE', 'GRADUATED', 'SUSPENDED', 'DISCONTINUED'],
  faculty: ['ACTIVE', 'ON_LEAVE', 'RESIGNED', 'RETIRED'],
  years: ['PLANNED', 'ACTIVE', 'COMPLETED', 'ARCHIVED'],
  semesters: ['UPCOMING', 'ACTIVE', 'COMPLETED'],
}

function options(items: { id: number; name?: string; code?: string; yearCode?: string }[]): FormOption[] {
  return items.map((item) => ({
    value: String(item.id),
    label: `${item.code ?? item.yearCode ?? ''}${item.code || item.yearCode ? ' — ' : ''}${item.name ?? ''}`.trim(),
  }))
}

function fieldsFor(resource: Phase6Resource, refs: LookupData, editing: boolean): FormField[] {
  const departmentOptions = options(refs.departments)
  const programOptions = options(refs.programs)
  const yearOptions = refs.years.map((year) => ({ value: String(year.id), label: year.yearCode }))
  const semesterOptions = refs.semesters.map((semester) => ({
    value: String(semester.id),
    label: `${semester.programCode} · ${semester.name} · ${semester.academicYearCode}`,
  }))
  const subjectOptions = refs.subjects.map((subject) => ({
    value: String(subject.id), label: `${subject.code} — ${subject.name}`,
  }))
  const commonActive = { key: 'active', label: 'Active', type: 'checkbox' as const }

  switch (resource) {
    case 'departments':
      return [
        { key: 'code', label: 'Department code', required: true },
        { key: 'name', label: 'Department name', required: true },
        { key: 'description', label: 'Description' },
        { key: 'headUserId', label: 'Head user ID', type: 'number', help: 'Optional; must identify an existing HOD account.' },
        commonActive,
      ]
    case 'programs':
      return [
        { key: 'departmentId', label: 'Department', type: 'select', required: true, options: departmentOptions },
        { key: 'code', label: 'Program code', required: true },
        { key: 'name', label: 'Program name', required: true },
        { key: 'degreeLevel', label: 'Degree level', type: 'select', required: true, options: ['UNDERGRADUATE', 'POSTGRADUATE', 'DOCTORAL', 'DIPLOMA'].map((value) => ({ value, label: value })) },
        { key: 'durationYears', label: 'Duration (years)', type: 'number', required: true },
        { key: 'totalSemesters', label: 'Total semesters', type: 'number', required: true },
        commonActive,
      ]
    case 'years':
      return [
        { key: 'yearCode', label: 'Academic year code', required: true },
        { key: 'startDate', label: 'Start date', type: 'date', required: true },
        { key: 'endDate', label: 'End date', type: 'date', required: true },
        { key: 'status', label: 'Status', type: 'select', required: true, options: (STATUS_OPTIONS.years ?? []).map((value) => ({ value, label: value })) },
        { key: 'current', label: 'Current academic year', type: 'checkbox' },
      ]
    case 'semesters':
      return [
        { key: 'programId', label: 'Program', type: 'select', required: true, options: programOptions },
        { key: 'academicYearId', label: 'Academic year', type: 'select', required: true, options: yearOptions },
        { key: 'semesterNumber', label: 'Semester number', type: 'number', required: true },
        { key: 'name', label: 'Semester name', required: true },
        { key: 'startDate', label: 'Start date', type: 'date', required: true },
        { key: 'endDate', label: 'End date', type: 'date', required: true },
        { key: 'status', label: 'Status', type: 'select', required: true, options: (STATUS_OPTIONS.semesters ?? []).map((value) => ({ value, label: value })) },
      ]
    case 'subjects':
      return [
        { key: 'departmentId', label: 'Department', type: 'select', required: true, options: departmentOptions },
        { key: 'code', label: 'Subject code', required: true },
        { key: 'name', label: 'Subject name', required: true },
        { key: 'credits', label: 'Credits', type: 'number', required: true },
        { key: 'subjectType', label: 'Subject type', type: 'select', required: true, options: ['THEORY', 'PRACTICAL', 'PROJECT', 'ELECTIVE'].map((value) => ({ value, label: value })) },
        commonActive,
      ]
    case 'program-subjects':
      return [
        { key: 'programId', label: 'Program', type: 'select', required: true, options: programOptions },
        { key: 'subjectId', label: 'Subject', type: 'select', required: true, options: subjectOptions },
        { key: 'semesterNumber', label: 'Semester number', type: 'number', required: true },
        { key: 'mandatory', label: 'Mandatory subject', type: 'checkbox' },
      ]
    case 'students':
      return [
        { key: 'fullName', label: 'Full name', required: true },
        { key: 'email', label: 'Email', type: 'email', required: true },
        ...(editing
          ? [{ key: 'password', label: 'Set login password', type: 'password' as const, required: false, help: 'Optional. Leave blank to keep the current password; enter 8–128 characters to set or reset it.' }]
          : [
              { key: 'password', label: 'Initial password', type: 'password' as const, required: false, help: 'Required only when creating a new account.' },
              { key: 'userId', label: 'Existing STUDENT user ID', type: 'number' as const, help: 'Optional. If set, name/email must match that account.' },
            ]),
        { key: 'enrollmentNumber', label: 'Enrollment number', required: true },
        { key: 'admissionDate', label: 'Admission date', type: 'date', required: true },
        { key: 'admissionYear', label: 'Admission year', type: 'number', required: true },
        { key: 'currentProgramId', label: 'Program', type: 'select', required: true, options: programOptions },
        { key: 'currentSemesterId', label: 'Current semester', type: 'select', options: semesterOptions, help: 'Optional; must belong to the selected program.' },
        { key: 'academicStatus', label: 'Academic status', type: 'select', required: true, options: (STATUS_OPTIONS.students ?? []).map((value) => ({ value, label: value })) },
        { key: 'dateOfBirth', label: 'Date of birth', type: 'date' },
        { key: 'gender', label: 'Gender' },
        { key: 'phone', label: 'Phone' },
        { key: 'addressLine1', label: 'Address line 1' },
        { key: 'addressLine2', label: 'Address line 2' },
        { key: 'city', label: 'City' },
        { key: 'state', label: 'State' },
        { key: 'postalCode', label: 'Postal code' },
      ]
    case 'faculty':
      return [
        { key: 'fullName', label: 'Full name', required: true },
        { key: 'email', label: 'Email', type: 'email', required: true },
        ...(!editing ? [
          { key: 'password', label: 'Initial password', type: 'password' as const, required: false, help: 'Required only when creating a new account.' },
          { key: 'userId', label: 'Existing FACULTY user ID', type: 'number' as const, help: 'Optional. If set, name/email must match that account.' },
        ] : []),
        { key: 'employeeCode', label: 'Employee code', required: true },
        { key: 'departmentId', label: 'Department', type: 'select', required: true, options: departmentOptions },
        { key: 'designation', label: 'Designation', required: true },
        { key: 'qualification', label: 'Qualification' },
        { key: 'joiningDate', label: 'Joining date', type: 'date', required: true },
        { key: 'employmentStatus', label: 'Employment status', type: 'select', required: true, options: (STATUS_OPTIONS.faculty ?? []).map((value) => ({ value, label: value })) },
        { key: 'phone', label: 'Phone' },
      ]
  }
}

function initialValues(record: DataRecord, resource: Phase6Resource): DataRecord {
  const aliases: Partial<Record<Phase6Resource, Record<string, string>>> = {
    programs: { departmentId: 'departmentId' },
    semesters: { programId: 'programId', academicYearId: 'academicYearId' },
    subjects: { departmentId: 'departmentId' },
    'program-subjects': { programId: 'programId', subjectId: 'subjectId' },
    students: { currentProgramId: 'programId', currentSemesterId: 'semesterId' },
    faculty: { departmentId: 'departmentId' },
  }
  const values = { ...record }
  for (const [field, source] of Object.entries(aliases[resource] ?? {})) {
    if (values[field] == null) values[field] = record[source]
  }
  return values
}

function display(value: unknown): string {
  if (value == null || value === '') return '—'
  if (typeof value === 'boolean') return value ? 'Yes' : 'No'
  return String(value)
}

export function Phase6ResourcePage({ resource }: { resource: Phase6Resource }) {
  const { user } = useAuth()
  const role = user?.role ?? 'STUDENT'
  const [rows, setRows] = useState<DataRecord[]>([])
  const [pageData, setPageData] = useState<PagedResponse<unknown> | null>(null)
  const [refs, setRefs] = useState<LookupData>(EMPTY_LOOKUPS)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [departmentFilter, setDepartmentFilter] = useState('')
  const [programFilter, setProgramFilter] = useState('')
  const [yearFilter, setYearFilter] = useState('')
  const [semesterFilter, setSemesterFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [editor, setEditor] = useState<DataRecord | null | undefined>(undefined)
  const [refresh, setRefresh] = useState(0)

  const isAdmin = role === 'SUPER_ADMIN' || role === 'COLLEGE_ADMIN'
  const isHod = role === 'HOD'
  const isSelfStudent = role === 'STUDENT' && resource === 'students'
  const isSelfFaculty = role === 'FACULTY' && resource === 'faculty'
  const canWrite = useMemo(() => {
    if (resource === 'years') return isAdmin
    if (resource === 'departments') return isAdmin
    if (resource === 'students' || resource === 'faculty') return isAdmin || isHod
    return isAdmin || isHod
  }, [isAdmin, isHod, resource])

  const fetchLookups = useCallback(async () => {
    const [departmentResult, programResult, yearResult, subjectResult, semesterResult] = await Promise.all([
      phase6Api.departments({ page: 0, size: 100 }),
      phase6Api.programs({ page: 0, size: 100 }),
      phase6Api.academicYears({ page: 0, size: 100 }),
      phase6Api.subjects({ page: 0, size: 100 }),
      phase6Api.semesters({ page: 0, size: 100 }),
    ])
    return {
      departments: departmentResult.data.content,
      programs: programResult.data.content,
      years: yearResult.data.content,
      subjects: subjectResult.data.content,
      semesters: semesterResult.data.content,
    }
  }, [])

  useEffect(() => {
    let active = true
    void fetchLookups()
      .then((result) => { if (active) setRefs(result) })
      .catch((cause) => { if (active) setError(normalizeApiError(cause).message) })
    return () => { active = false }
  }, [fetchLookups])

  useEffect(() => {
    let active = true
    const load = async () => {
      try {
        const params = {
          page,
          size: 10,
          search: search || undefined,
          departmentId: departmentFilter ? Number(departmentFilter) : undefined,
          programId: programFilter ? Number(programFilter) : undefined,
          academicYearId: yearFilter ? Number(yearFilter) : undefined,
          semesterId: semesterFilter ? Number(semesterFilter) : undefined,
          status: statusFilter || undefined,
          active: statusFilter === 'ACTIVE' ? true : statusFilter === 'INACTIVE' ? false : undefined,
        }
        let content: DataRecord[] = []
        let meta: PagedResponse<unknown> | null = null
        if (resource === 'departments') {
          const result = await phase6Api.departments(params)
          content = result.data.content.map((item) => ({ ...item }))
          meta = result.data
        } else if (resource === 'programs') {
          const result = await phase6Api.programs(params)
          content = result.data.content.map((item) => ({ ...item }))
          meta = result.data
        } else if (resource === 'years') {
          const result = await phase6Api.academicYears(params)
          content = result.data.content.map((item) => ({ ...item }))
          meta = result.data
        } else if (resource === 'semesters') {
          const result = await phase6Api.semesters(params)
          content = result.data.content.map((item) => ({ ...item }))
          meta = result.data
        } else if (resource === 'subjects') {
          const result = await phase6Api.subjects(params)
          content = result.data.content.map((item) => ({ ...item }))
          meta = result.data
        } else if (resource === 'program-subjects') {
          if (programFilter) {
            const result = await phase6Api.programSubjects(Number(programFilter), semesterFilter ? Number(semesterFilter) : undefined)
            content = result.data.map((item) => ({ ...item }))
          }
        } else if (resource === 'students') {
          if (isSelfStudent) {
            const result = await phase6Api.studentMe()
            content = [{ ...result.data }]
          } else {
            const result = await phase6Api.students(params)
            content = result.data.content.map((item) => ({ ...item }))
            meta = result.data
          }
        } else if (resource === 'faculty') {
          if (isSelfFaculty) {
            const result = await phase6Api.facultyMe()
            content = [{ ...result.data }]
          } else {
            const result = await phase6Api.faculty(params)
            content = result.data.content.map((item) => ({ ...item }))
            meta = result.data
          }
        }
        if (!active) return
        setRows(content)
        setPageData(meta)
        setError('')
      } catch (cause) {
        if (active) setError(normalizeApiError(cause).message)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [departmentFilter, isSelfFaculty, isSelfStudent, page, programFilter, refresh, resource, search, semesterFilter, statusFilter, yearFilter])

  function applyFilters(update: () => void) {
    update()
    setPage(0)
    setError('')
    setNotice('')
  }

  function buildPayload(values: Record<string, string>, fields: FormField[]): DataRecord {
    const payload: DataRecord = {}
    for (const field of fields) {
      const value = values[field.key] ?? ''
      if (field.type === 'checkbox') {
        payload[field.key] = value === 'true'
      } else if (field.type === 'number') {
        payload[field.key] = value === '' ? null : Number(value)
      } else {
        payload[field.key] = value === '' ? null : value
      }
    }
    if (resource === 'students' && !payload.password) delete payload.password
    if (resource === 'faculty' && !payload.password) delete payload.password
    return payload
  }

  async function saveRecord(values: Record<string, string>) {
    if (editor === undefined) return
    const editing = editor !== null
    const formFields = fieldsFor(resource, refs, editing)
    const payload = buildPayload(values, formFields)
    if (resource === 'students' && typeof payload.password === 'string'
        && (payload.password.length < 8 || payload.password.length > 128)) {
      throw new Error('Student login password must be between 8 and 128 characters.')
    }
    if (!editing && (resource === 'students' || resource === 'faculty')
        && !payload.userId && !payload.password) {
      throw new Error('Provide either an existing role-specific user ID or an initial password.')
    }
    const id = editing ? Number(editor.id) : undefined
    if (resource === 'departments') {
      if (id) await phase6Api.updateDepartment(id, payload)
      else await phase6Api.createDepartment(payload)
    } else if (resource === 'programs') {
      if (id) await phase6Api.updateProgram(id, payload)
      else await phase6Api.createProgram(payload)
    } else if (resource === 'years') {
      if (id) await phase6Api.updateAcademicYear(id, payload)
      else await phase6Api.createAcademicYear(payload)
    } else if (resource === 'semesters') {
      if (id) await phase6Api.updateSemester(id, payload)
      else await phase6Api.createSemester(payload)
    } else if (resource === 'subjects') {
      if (id) await phase6Api.updateSubject(id, payload)
      else await phase6Api.createSubject(payload)
    } else if (resource === 'program-subjects') {
      if (id) await phase6Api.updateProgramSubject(id, payload)
      else await phase6Api.assignProgramSubject(payload)
    } else if (resource === 'students') {
      if (id) await phase6Api.updateStudent(id, payload)
      else await phase6Api.createStudent(payload)
    } else if (resource === 'faculty') {
      if (id) await phase6Api.updateFaculty(id, payload)
      else await phase6Api.createFaculty(payload)
    }
    setEditor(undefined)
    setNotice(editing ? 'Record updated successfully.' : 'Record created successfully.')
    setRefresh((value) => value + 1)
  }

  async function deactivate(record: DataRecord) {
    const id = Number(record.id)
    let label = ''
    let action: Promise<unknown> | undefined
    if (resource === 'departments' && record.active === true) {
      label = 'deactivate this department'
      action = phase6Api.setDepartmentActive(id, false)
    } else if (resource === 'programs' && record.active === true) {
      label = 'deactivate this program'
      action = phase6Api.setProgramActive(id, false)
    } else if (resource === 'subjects' && record.active === true) {
      label = 'deactivate this subject'
      action = phase6Api.setSubjectActive(id, false)
    } else if (resource === 'students' && ['ACTIVE', 'SUSPENDED'].includes(String(record.academicStatus))) {
      const next = record.academicStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE'
      label = `${next === 'ACTIVE' ? 'reactivate' : 'suspend'} this student`
      action = phase6Api.setStudentStatus(id, next)
    } else if (resource === 'faculty' && ['ACTIVE', 'ON_LEAVE'].includes(String(record.employmentStatus))) {
      const next = record.employmentStatus === 'ACTIVE' ? 'ON_LEAVE' : 'ACTIVE'
      label = `${next === 'ACTIVE' ? 'reactivate' : 'deactivate'} this faculty account`
      action = phase6Api.setFacultyStatus(id, next)
    }
    if (!action || !window.confirm(`Are you sure you want to ${label}?`)) return
    try {
      await action
      setNotice('Status updated successfully.')
      setRefresh((value) => value + 1)
    } catch (cause) {
      setError(normalizeApiError(cause).message)
    }
  }

  async function deleteMapping(record: DataRecord) {
    if (!window.confirm('Remove this program-subject mapping?')) return
    try {
      await phase6Api.removeProgramSubject(Number(record.id))
      setNotice('Mapping removed.')
      setRefresh((value) => value + 1)
    } catch (cause) {
      setError(normalizeApiError(cause).message)
    }
  }

  const columns: Record<Phase6Resource, { key: string; label: string }[]> = {
    departments: [{ key: 'code', label: 'Code' }, { key: 'name', label: 'Department' }, { key: 'headUserName', label: 'Department head' }, { key: 'active', label: 'Status' }],
    programs: [{ key: 'code', label: 'Code' }, { key: 'name', label: 'Program' }, { key: 'departmentName', label: 'Department' }, { key: 'degreeLevel', label: 'Level' }, { key: 'active', label: 'Status' }],
    years: [{ key: 'yearCode', label: 'Academic year' }, { key: 'startDate', label: 'Start' }, { key: 'endDate', label: 'End' }, { key: 'status', label: 'Status' }, { key: 'current', label: 'Current' }],
    semesters: [{ key: 'name', label: 'Semester' }, { key: 'programName', label: 'Program' }, { key: 'academicYearCode', label: 'Academic year' }, { key: 'semesterNumber', label: 'Number' }, { key: 'status', label: 'Status' }],
    subjects: [{ key: 'code', label: 'Code' }, { key: 'name', label: 'Subject' }, { key: 'departmentName', label: 'Department' }, { key: 'credits', label: 'Credits' }, { key: 'subjectType', label: 'Type' }, { key: 'active', label: 'Status' }],
    'program-subjects': [{ key: 'subjectCode', label: 'Subject code' }, { key: 'subjectName', label: 'Subject' }, { key: 'semesterNumber', label: 'Semester' }, { key: 'mandatory', label: 'Mandatory' }],
    students: [{ key: 'enrollmentNumber', label: 'Enrollment no.' }, { key: 'fullName', label: 'Student' }, { key: 'email', label: 'Email' }, { key: 'programName', label: 'Program' }, { key: 'departmentName', label: 'Department' }, { key: 'academicStatus', label: 'Status' }],
    faculty: [{ key: 'employeeCode', label: 'Employee no.' }, { key: 'fullName', label: 'Faculty' }, { key: 'email', label: 'Email' }, { key: 'departmentName', label: 'Department' }, { key: 'designation', label: 'Designation' }, { key: 'employmentStatus', label: 'Status' }],
  }

  const canEdit = canWrite && !isSelfStudent && !isSelfFaculty
  const filterDepartments = ['programs', 'subjects', 'students', 'faculty'].includes(resource)
  const filterPrograms = ['semesters', 'students', 'program-subjects'].includes(resource)
  const filterYears = ['semesters', 'students'].includes(resource)
  const filterSemesters = ['students', 'program-subjects'].includes(resource)

  return (
    <DashboardLayout role={role as UserRole}>
      <div className="space-y-5">
        <Card>
          <div className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
            <div>
              <p className="text-xs font-semibold tracking-wider text-brand-700 uppercase">Academic Operations</p>
              <h1 className="mt-1 text-2xl font-semibold text-slate-900">{PAGE_TITLES[resource]}</h1>
              <p className="mt-1 text-sm text-slate-500">Manage records using the live Smart Campus API.</p>
            </div>
            {canEdit && resource !== 'program-subjects' && (
              <Button leftIcon={<Plus className="h-4 w-4" />} onClick={() => setEditor(null)}>Add {resource === 'years' ? 'academic year' : resource === 'programs' ? 'program' : resource.slice(0, -1)}</Button>
            )}
            {canEdit && resource === 'program-subjects' && (
              <Button leftIcon={<Plus className="h-4 w-4" />} onClick={() => setEditor(null)}>Assign subject</Button>
            )}
          </div>
          <div className="mt-5 flex flex-wrap gap-3">
            {!isSelfStudent && !isSelfFaculty && (
              <label className="relative min-w-56 flex-1">
                <Search className="absolute top-2.5 left-3 h-4 w-4 text-slate-400" aria-hidden="true" />
                <input value={search} onChange={(event) => applyFilters(() => setSearch(event.target.value))}
                  placeholder="Search by name, code, or enrollment…" className="h-10 w-full rounded-lg border border-slate-300 pl-9 pr-3 text-sm" />
              </label>
            )}
            {filterDepartments && <select aria-label="Filter by department" value={departmentFilter} onChange={(event) => applyFilters(() => setDepartmentFilter(event.target.value))} className="h-10 rounded-lg border border-slate-300 px-3 text-sm">
              <option value="">All departments</option>{refs.departments.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
            </select>}
            {filterPrograms && <select aria-label="Filter by program" value={programFilter} onChange={(event) => applyFilters(() => setProgramFilter(event.target.value))} className="h-10 rounded-lg border border-slate-300 px-3 text-sm">
              <option value="">All programs</option>{refs.programs.map((item) => <option key={item.id} value={item.id}>{item.code} — {item.name}</option>)}
            </select>}
            {filterYears && <select aria-label="Filter by academic year" value={yearFilter} onChange={(event) => applyFilters(() => setYearFilter(event.target.value))} className="h-10 rounded-lg border border-slate-300 px-3 text-sm">
              <option value="">All academic years</option>{refs.years.map((item) => <option key={item.id} value={item.id}>{item.yearCode}</option>)}
            </select>}
            {filterSemesters && resource !== 'program-subjects' && <input aria-label="Filter by semester ID" type="number" value={semesterFilter} onChange={(event) => applyFilters(() => setSemesterFilter(event.target.value))} placeholder="Semester ID" className="h-10 w-32 rounded-lg border border-slate-300 px-3 text-sm" />}
            {STATUS_OPTIONS[resource] && !isSelfStudent && !isSelfFaculty && <select aria-label="Filter by status" value={statusFilter} onChange={(event) => applyFilters(() => setStatusFilter(event.target.value))} className="h-10 rounded-lg border border-slate-300 px-3 text-sm">
              <option value="">All statuses</option>{STATUS_OPTIONS[resource]?.map((value) => <option key={value} value={value}>{value.replaceAll('_', ' ')}</option>)}
            </select>}
            {resource === 'departments' || resource === 'programs' || resource === 'subjects' ? <select aria-label="Filter active state" value={statusFilter} onChange={(event) => applyFilters(() => setStatusFilter(event.target.value))} className="h-10 rounded-lg border border-slate-300 px-3 text-sm">
              <option value="">All states</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option>
            </select> : null}
          </div>
        </Card>

        {notice && <p role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}
        {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</p>}
        {loading ? <div className="py-12"><LoadingSpinner label="Loading records..." /></div> : rows.length === 0 ? (
          <EmptyState title="No records found" description={resource === 'program-subjects' && !programFilter ? 'Choose a program to view its subject mapping.' : 'There are no matching records. Adjust the filters or add a record.'} />
        ) : (
          <Card className="overflow-hidden p-0">
            <div className="overflow-x-auto">
              <table className="w-full min-w-[720px] text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold tracking-wide text-slate-500 uppercase">
                  <tr>{columns[resource].map((column) => <th key={column.key} className="px-4 py-3">{column.label}</th>)}<th className="px-4 py-3 text-right">Actions</th></tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {rows.map((record) => {
                    const id = Number(record.id)
                    const detailPath = resource === 'students' ? `/students/${id}` : resource === 'faculty' ? `/faculty/${id}` : undefined
                    return <tr key={id} className="hover:bg-slate-50/70">
                      {columns[resource].map((column) => <td key={column.key} className="px-4 py-3 text-slate-700">{display(record[column.key])}</td>)}
                      <td className="px-4 py-3">
                        <div className="flex justify-end gap-1">
                          {detailPath && <Link to={detailPath} aria-label={`View ${String(record.fullName ?? record.name ?? id)}`} className="rounded-md p-2 text-slate-500 hover:bg-slate-100 hover:text-brand-700"><Eye className="h-4 w-4" /></Link>}
                          {canEdit && resource === 'program-subjects' && <Button variant="ghost" size="sm" onClick={() => setEditor(record)} aria-label="Edit mapping"><Pencil className="h-4 w-4" /></Button>}
                          {canEdit && resource !== 'program-subjects' && <Button variant="ghost" size="sm" onClick={() => setEditor(record)} aria-label={`Edit ${String(record.name ?? record.fullName ?? id)}`}><Pencil className="h-4 w-4" /></Button>}
                          {canEdit && resource === 'years' && !record.current && <Button variant="ghost" size="sm" onClick={() => void phase6Api.setCurrentYear(id).then(() => setRefresh((value) => value + 1)).catch((cause) => setError(normalizeApiError(cause).message))}>Set current</Button>}
                          {canEdit && resource === 'program-subjects' && <Button variant="ghost" size="sm" onClick={() => void deleteMapping(record)} aria-label="Remove mapping"><Trash2 className="h-4 w-4" /></Button>}
                          {canEdit && ['departments', 'programs', 'subjects', 'students', 'faculty'].includes(resource) &&
                            <Button variant="ghost" size="sm" onClick={() => void deactivate(record)} aria-label="Change status"><Power className="h-4 w-4" /></Button>}
                        </div>
                      </td>
                    </tr>
                  })}
                </tbody>
              </table>
            </div>
            {pageData && <div className="flex items-center justify-between border-t border-slate-100 px-4 py-3 text-sm text-slate-600">
              <span>{pageData.totalElements} records · page {pageData.number + 1} of {Math.max(pageData.totalPages, 1)}</span>
              <div className="flex gap-2">
                <Button variant="outline" size="sm" disabled={pageData.first} onClick={() => setPage((value) => Math.max(value - 1, 0))}><ChevronLeft className="h-4 w-4" /> Previous</Button>
                <Button variant="outline" size="sm" disabled={pageData.last} onClick={() => setPage((value) => value + 1)}>Next <ChevronRight className="h-4 w-4" /></Button>
              </div>
            </div>}
          </Card>
        )}
      </div>
      {editor !== undefined && canEdit && <RecordFormDialog
        key={editor ? `edit-${String(editor.id)}` : 'create'}
        title={`${editor ? 'Edit' : 'Add'} ${PAGE_TITLES[resource].replace(' Management', '').replace('Academic ', '')}`}
        fields={fieldsFor(resource, refs, editor !== null)}
        initial={editor ? initialValues(editor, resource) : undefined}
        onClose={() => setEditor(undefined)}
        onSubmit={saveRecord}
      />}
    </DashboardLayout>
  )
}
