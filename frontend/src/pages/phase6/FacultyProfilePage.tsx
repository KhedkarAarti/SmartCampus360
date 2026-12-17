import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Pencil, Plus, Trash2 } from 'lucide-react'
import { phase6Api } from '@/api/phase6Api'
import { normalizeApiError } from '@/api/axiosClient'
import { useAuth } from '@/auth/useAuth'
import { RecordFormDialog, type FormField } from '@/components/phase6/RecordFormDialog'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import type { UserRole } from '@/types/auth'
import type { AcademicYearResponse, FacultyAvailabilityResponse, FacultyResponse, FacultySubjectResponse, SemesterResponse, SubjectResponse } from '@/types/phase6'

type Editor =
  | { kind: 'subject'; record?: FacultySubjectResponse }
  | { kind: 'availability'; record?: FacultyAvailabilityResponse }
  | null

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY']

export function FacultyProfilePage() {
  const { id: routeId } = useParams()
  const { user } = useAuth()
  const role = user?.role ?? 'FACULTY'
  const facultyId = Number(routeId)
  const canManage = role === 'SUPER_ADMIN' || role === 'COLLEGE_ADMIN' || role === 'HOD'
  const [faculty, setFaculty] = useState<FacultyResponse | null>(null)
  const [subjects, setSubjects] = useState<FacultySubjectResponse[]>([])
  const [availability, setAvailability] = useState<FacultyAvailabilityResponse[]>([])
  const [subjectOptions, setSubjectOptions] = useState<SubjectResponse[]>([])
  const [yearOptions, setYearOptions] = useState<AcademicYearResponse[]>([])
  const [semesterOptions, setSemesterOptions] = useState<SemesterResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [editor, setEditor] = useState<Editor>(null)
  const [refresh, setRefresh] = useState(0)

  useEffect(() => {
    let active = true
    const load = async () => {
      try {
        if (!Number.isSafeInteger(facultyId) || facultyId < 1) throw new Error('Invalid faculty ID.')
        const [facultyResult, assignmentResult, availabilityResult, subjectResult, yearResult, semesterResult] = await Promise.all([
          phase6Api.facultyProfile(facultyId),
          phase6Api.facultySubjects(facultyId),
          phase6Api.facultyAvailability(facultyId),
          phase6Api.subjects({ page: 0, size: 100 }),
          phase6Api.academicYears({ page: 0, size: 100 }),
          phase6Api.semesters({ page: 0, size: 100 }),
        ])
        if (!active) return
        setFaculty(facultyResult.data)
        setSubjects(assignmentResult.data)
        setAvailability(availabilityResult.data)
        setSubjectOptions(subjectResult.data.content)
        setYearOptions(yearResult.data.content)
        setSemesterOptions(semesterResult.data.content)
        setError('')
      } catch (cause) {
        if (active) setError(normalizeApiError(cause).message)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [facultyId, refresh])

  const subjectFields = useMemo<FormField[]>(() => [
    { key: 'subjectId', label: 'Subject', type: 'select', required: true, options: subjectOptions.map((item) => ({ value: String(item.id), label: `${item.code} — ${item.name}` })) },
    { key: 'academicYearId', label: 'Academic year', type: 'select', required: true, options: yearOptions.map((item) => ({ value: String(item.id), label: item.yearCode })) },
    { key: 'semesterId', label: 'Semester', type: 'select', options: semesterOptions.map((item) => ({ value: String(item.id), label: `${item.name} · ${item.academicYearCode}` })) },
    { key: 'primary', label: 'Primary assignment', type: 'checkbox' },
  ], [semesterOptions, subjectOptions, yearOptions])

  const availabilityFields = useMemo<FormField[]>(() => [
    { key: 'academicYearId', label: 'Academic year', type: 'select', required: true, options: yearOptions.map((item) => ({ value: String(item.id), label: item.yearCode })) },
    { key: 'dayOfWeek', label: 'Day', type: 'select', required: true, options: DAYS.map((value) => ({ value, label: value })) },
    { key: 'startTime', label: 'Start time', type: 'time', required: true },
    { key: 'endTime', label: 'End time', type: 'time', required: true },
    { key: 'available', label: 'Available', type: 'checkbox' },
    { key: 'remarks', label: 'Remarks' },
  ], [yearOptions])

  async function save(values: Record<string, string>) {
    if (!editor) return
    if (editor.kind === 'subject') {
      const payload = {
        subjectId: Number(values.subjectId),
        academicYearId: Number(values.academicYearId),
        semesterId: values.semesterId ? Number(values.semesterId) : null,
        primary: values.primary === 'true',
      }
      if (editor.record) await phase6Api.updateFacultySubject(facultyId, editor.record.id, payload)
      else await phase6Api.assignFacultySubject(facultyId, payload)
    } else {
      const payload = {
        academicYearId: Number(values.academicYearId),
        dayOfWeek: values.dayOfWeek,
        startTime: values.startTime,
        endTime: values.endTime,
        available: values.available === 'true',
        remarks: values.remarks || null,
      }
      if (editor.record) await phase6Api.updateFacultyAvailability(facultyId, editor.record.id, payload)
      else await phase6Api.addFacultyAvailability(facultyId, payload)
    }
    setEditor(null)
    setNotice(`${editor.kind === 'subject' ? 'Subject assignment' : 'Availability'} saved.`)
    setRefresh((value) => value + 1)
  }

  async function removeAssignment(assignment: FacultySubjectResponse) {
    if (!window.confirm(`Remove ${assignment.subjectCode} from this faculty member?`)) return
    try {
      await phase6Api.removeFacultySubject(facultyId, assignment.id)
      setNotice('Subject assignment removed.')
      setRefresh((value) => value + 1)
    } catch (cause) { setError(normalizeApiError(cause).message) }
  }

  async function removeSlot(slot: FacultyAvailabilityResponse) {
    if (!window.confirm(`Remove the ${slot.dayOfWeek} availability slot?`)) return
    try {
      await phase6Api.removeFacultyAvailability(facultyId, slot.id)
      setNotice('Availability removed.')
      setRefresh((value) => value + 1)
    } catch (cause) { setError(normalizeApiError(cause).message) }
  }

  const subjectInitial = editor?.kind === 'subject' && editor.record
    ? {
        subjectId: editor.record.subjectId,
        academicYearId: editor.record.academicYearId,
        semesterId: editor.record.semesterId,
        primary: editor.record.primary,
      } : undefined
  const availabilityInitial = editor?.kind === 'availability' && editor.record
    ? {
        academicYearId: editor.record.academicYearId,
        dayOfWeek: editor.record.dayOfWeek,
        startTime: editor.record.startTime,
        endTime: editor.record.endTime,
        available: editor.record.available,
        remarks: editor.record.remarks,
      } : undefined

  return (
    <DashboardLayout role={role as UserRole}>
      <div className="space-y-5">
        <Link to="/faculty" className="inline-flex items-center gap-2 text-sm font-medium text-brand-700 hover:text-brand-900">
          <ArrowLeft className="h-4 w-4" /> Back to faculty
        </Link>
        {notice && <p role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}
        {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</p>}
        {loading ? <div className="py-12"><LoadingSpinner label="Loading faculty profile..." /></div> : faculty ? (
          <>
            <Card title={faculty.fullName} subtitle={`${faculty.employeeCode} · ${faculty.email}`}
              action={<span className={`rounded-full px-3 py-1 text-xs font-semibold ${faculty.employmentStatus === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'}`}>{faculty.employmentStatus}</span>}>
              <dl className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                <Detail label="Department" value={faculty.departmentName} />
                <Detail label="Designation" value={faculty.designation} />
                <Detail label="Qualification" value={faculty.qualification} />
                <Detail label="Joining date" value={faculty.joiningDate} />
                <Detail label="Phone" value={faculty.phone} />
                <Detail label="Account access" value={faculty.accountEnabled ? 'Enabled' : 'Disabled'} />
              </dl>
            </Card>

            <Card title="Subject assignments" subtitle="Subjects assigned by academic year"
              action={canManage ? <Button size="sm" leftIcon={<Plus className="h-4 w-4" />} onClick={() => setEditor({ kind: 'subject' })}>Assign subject</Button> : undefined}>
              {subjects.length === 0 ? <EmptyState title="No subject assignments" description="No subjects are assigned to this faculty member." /> : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[560px] text-left text-sm">
                    <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500"><tr>{['Subject', 'Academic year', 'Semester', 'Primary', ...(canManage ? [''] : [])].map((label, index) => <th key={`${label}-${index}`} className="px-3 py-3">{label}</th>)}</tr></thead>
                    <tbody className="divide-y divide-slate-100">{subjects.map((item) => <tr key={item.id}>
                      <td className="px-3 py-3">{item.subjectCode} — {item.subjectName}</td><td className="px-3 py-3">{item.academicYearCode}</td>
                      <td className="px-3 py-3">{item.semesterNumber ? `Semester ${item.semesterNumber}` : '—'}</td><td className="px-3 py-3">{item.primary ? 'Yes' : 'No'}</td>
                      {canManage && <td className="px-3 py-3 text-right"><Button variant="ghost" size="sm" onClick={() => setEditor({ kind: 'subject', record: item })} aria-label="Edit assignment"><Pencil className="h-4 w-4" /></Button><Button variant="ghost" size="sm" onClick={() => void removeAssignment(item)} aria-label="Remove assignment"><Trash2 className="h-4 w-4" /></Button></td>}
                    </tr>)}</tbody>
                  </table>
                </div>
              )}
            </Card>

            <Card title="Availability" subtitle="Weekly availability by academic year"
              action={canManage ? <Button size="sm" leftIcon={<Plus className="h-4 w-4" />} onClick={() => setEditor({ kind: 'availability' })}>Add slot</Button> : undefined}>
              {availability.length === 0 ? <EmptyState title="No availability" description="No availability slots have been configured." /> : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[560px] text-left text-sm">
                    <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500"><tr>{['Day', 'Time', 'Academic year', 'Available', 'Remarks', ...(canManage ? [''] : [])].map((label, index) => <th key={`${label}-${index}`} className="px-3 py-3">{label}</th>)}</tr></thead>
                    <tbody className="divide-y divide-slate-100">{availability.map((slot) => <tr key={slot.id}>
                      <td className="px-3 py-3">{slot.dayOfWeek}</td><td className="px-3 py-3">{slot.startTime} – {slot.endTime}</td>
                      <td className="px-3 py-3">{slot.academicYearCode}</td><td className="px-3 py-3">{slot.available ? 'Yes' : 'No'}</td><td className="px-3 py-3">{slot.remarks || '—'}</td>
                      {canManage && <td className="px-3 py-3 text-right"><Button variant="ghost" size="sm" onClick={() => setEditor({ kind: 'availability', record: slot })} aria-label="Edit availability"><Pencil className="h-4 w-4" /></Button><Button variant="ghost" size="sm" onClick={() => void removeSlot(slot)} aria-label="Remove availability"><Trash2 className="h-4 w-4" /></Button></td>}
                    </tr>)}</tbody>
                  </table>
                </div>
              )}
            </Card>
          </>
        ) : !error ? <EmptyState title="Faculty profile not found" description="The faculty record could not be loaded." /> : null}
      </div>
      {editor?.kind === 'subject' && canManage && <RecordFormDialog
        key={editor.record ? `assignment-${editor.record.id}` : 'assignment-new'}
        title={`${editor.record ? 'Edit' : 'Assign'} subject`}
        fields={subjectFields}
        initial={subjectInitial as Record<string, unknown> | undefined}
        onClose={() => setEditor(null)}
        onSubmit={save}
      />}
      {editor?.kind === 'availability' && canManage && <RecordFormDialog
        key={editor.record ? `availability-${editor.record.id}` : 'availability-new'}
        title={`${editor.record ? 'Edit' : 'Add'} availability`}
        fields={availabilityFields}
        initial={availabilityInitial}
        onClose={() => setEditor(null)}
        onSubmit={save}
      />}
    </DashboardLayout>
  )
}

function Detail({ label, value }: { label: string; value?: string }) {
  return <div><dt className="text-xs font-medium text-slate-500">{label}</dt><dd className="mt-1 text-sm text-slate-900">{value || '—'}</dd></div>
}
