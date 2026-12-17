import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Pencil, Plus, ShieldCheck, Trash2 } from 'lucide-react'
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
import type { AcademicProgramResponse, AcademicYearResponse, EnrollmentResponse, GuardianResponse, SemesterResponse, StudentResponse } from '@/types/phase6'

type Editor =
  | { kind: 'guardian'; record?: GuardianResponse }
  | { kind: 'enrollment'; record?: EnrollmentResponse }
  | null

const guardianFields: FormField[] = [
  { key: 'fullName', label: 'Guardian name', required: true },
  { key: 'relationship', label: 'Relationship', required: true },
  { key: 'phone', label: 'Phone', required: true },
  { key: 'email', label: 'Email', type: 'email' },
  { key: 'occupation', label: 'Occupation' },
  { key: 'primary', label: 'Primary guardian', type: 'checkbox' },
]

export function StudentProfilePage() {
  const { id: routeId } = useParams()
  const { user } = useAuth()
  const role = user?.role ?? 'STUDENT'
  const studentId = Number(routeId)
  const isManager = role === 'SUPER_ADMIN' || role === 'COLLEGE_ADMIN' || role === 'HOD'
  const [student, setStudent] = useState<StudentResponse | null>(null)
  const [guardians, setGuardians] = useState<GuardianResponse[]>([])
  const [enrollments, setEnrollments] = useState<EnrollmentResponse[]>([])
  const [programs, setPrograms] = useState<AcademicProgramResponse[]>([])
  const [years, setYears] = useState<AcademicYearResponse[]>([])
  const [semesters, setSemesters] = useState<SemesterResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [syncingAccess, setSyncingAccess] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [editor, setEditor] = useState<Editor>(null)
  const [refresh, setRefresh] = useState(0)

  useEffect(() => {
    let active = true
    const load = async () => {
      try {
        if (!Number.isSafeInteger(studentId) || studentId < 1) throw new Error('Invalid student ID.')
        const [studentResult, enrollmentResult, programResult, yearResult, semesterResult] = await Promise.all([
          phase6Api.student(studentId),
          phase6Api.enrollments(studentId),
          phase6Api.programs({ page: 0, size: 100 }),
          phase6Api.academicYears({ page: 0, size: 100 }),
          phase6Api.semesters({ page: 0, size: 100 }),
        ])
        const guardianResult = isManager ? await phase6Api.guardians(studentId) : undefined
        if (!active) return
        setStudent(studentResult.data)
        setEnrollments(enrollmentResult.data)
        setPrograms(programResult.data.content)
        setYears(yearResult.data.content)
        setSemesters(semesterResult.data.content)
        setGuardians(guardianResult?.data ?? [])
        setError('')
      } catch (cause) {
        if (active) setError(cause instanceof Error && !(cause as { response?: unknown }).response
          ? cause.message : normalizeApiError(cause).message)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [isManager, refresh, studentId])

  const enrollmentFields = useMemo<FormField[]>(() => [
    { key: 'programId', label: 'Program', type: 'select', required: true, options: programs.map((item): FormOption => ({ value: String(item.id), label: `${item.code} — ${item.name}` })) },
    { key: 'academicYearId', label: 'Academic year', type: 'select', required: true, options: years.map((item): FormOption => ({ value: String(item.id), label: item.yearCode })) },
    { key: 'semesterId', label: 'Semester', type: 'select', required: true, options: semesters.map((item): FormOption => ({ value: String(item.id), label: `${item.programCode} · ${item.name} · ${item.academicYearCode}` })) },
    { key: 'enrollmentDate', label: 'Enrollment date', type: 'date', required: true },
    { key: 'status', label: 'Status', type: 'select', required: true, options: ['ENROLLED', 'PROMOTED', 'COMPLETED', 'DETAINED', 'WITHDRAWN'].map((value) => ({ value, label: value })) },
    { key: 'remarks', label: 'Remarks' },
  ], [programs, semesters, years])

  async function saveRecord(values: Record<string, string>) {
    if (!editor) return
    if (editor.kind === 'guardian') {
      const payload = {
        ...values,
        primary: values.primary === 'true',
        email: values.email || null,
        occupation: values.occupation || null,
      }
      if (editor.record) await phase6Api.updateGuardian(studentId, editor.record.id, payload)
      else await phase6Api.addGuardian(studentId, payload)
    } else {
      const payload = {
        programId: Number(values.programId),
        academicYearId: Number(values.academicYearId),
        semesterId: Number(values.semesterId),
        enrollmentDate: values.enrollmentDate,
        status: values.status,
        remarks: values.remarks || null,
      }
      if (editor.record) await phase6Api.updateEnrollment(studentId, editor.record.id, payload)
      else await phase6Api.addEnrollment(studentId, payload)
    }
    setEditor(null)
    setNotice(`${editor.kind === 'guardian' ? 'Guardian' : 'Enrollment'} saved successfully.`)
    setRefresh((value) => value + 1)
  }

  async function removeGuardian(guardian: GuardianResponse) {
    if (!window.confirm(`Remove guardian ${guardian.fullName}?`)) return
    try {
      await phase6Api.removeGuardian(studentId, guardian.id)
      setNotice('Guardian removed.')
      setRefresh((value) => value + 1)
    } catch (cause) {
      setError(normalizeApiError(cause).message)
    }
  }

  async function reconcileAccountAccess() {
    if (!isManager || !student || student.userId == null || student.academicStatus !== 'ACTIVE' || student.accountEnabled || syncingAccess) return
    if (!window.confirm(`Enable sign-in access for ${student.fullName}? Their academic status will remain ACTIVE.`)) return

    setSyncingAccess(true)
    setError('')
    setNotice('')
    try {
      const { data: updatedStudent } = await phase6Api.setStudentStatus(studentId, 'ACTIVE')
      if (updatedStudent.userId !== student.userId || updatedStudent.academicStatus !== 'ACTIVE' || !updatedStudent.accountEnabled) {
        setStudent(updatedStudent)
        setError('The server did not confirm that sign-in access was enabled. The student profile has been updated with the returned status.')
        return
      }
      setStudent(updatedStudent)
      setNotice('Sign-in access enabled. Academic status remains ACTIVE.')
      setRefresh((value) => value + 1)
    } catch (cause) {
      setError(normalizeApiError(cause).message)
    } finally {
      setSyncingAccess(false)
    }
  }

  const guardianInitial = editor?.kind === 'guardian' && editor.record
    ? editor.record as unknown as Record<string, unknown> : undefined
  const enrollmentInitial = editor?.kind === 'enrollment' && editor.record
    ? {
        programId: editor.record.programId,
        academicYearId: editor.record.academicYearId,
        semesterId: editor.record.semesterId,
        enrollmentDate: editor.record.enrollmentDate,
        status: editor.record.status,
        remarks: editor.record.remarks,
      } : undefined

  return (
    <DashboardLayout role={role as UserRole}>
      <div className="space-y-5">
        <Link to="/students" className="inline-flex items-center gap-2 text-sm font-medium text-brand-700 hover:text-brand-900">
          <ArrowLeft className="h-4 w-4" /> Back to students
        </Link>
        {notice && <p role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}
        {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</p>}
        {loading ? <div className="py-12"><LoadingSpinner label="Loading student profile..." /></div> : student ? (
          <>
            <Card title={student.fullName} subtitle={`${student.enrollmentNumber} · ${student.email}`}
              action={<span className={`rounded-full px-3 py-1 text-xs font-semibold ${student.academicStatus === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'}`}>{student.academicStatus}</span>}>
              <dl className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                <Detail label="Department" value={student.departmentName} />
                <Detail label="Program" value={student.programName} />
                <Detail label="Current semester" value={student.semesterName} />
                <Detail label="Admission date" value={student.admissionDate} />
                <Detail label="Admission year" value={String(student.admissionYear)} />
                <Detail label="Account access" value={student.userId == null ? 'No linked account' : student.accountEnabled ? 'Enabled' : 'Disabled'} />
                <Detail label="Date of birth" value={student.dateOfBirth} />
                <Detail label="Gender" value={student.gender} />
                <Detail label="Phone" value={student.phone} />
                <Detail label="Address" value={[student.addressLine1, student.addressLine2, student.city, student.state, student.postalCode].filter(Boolean).join(', ')} />
              </dl>
              {isManager && student.userId != null && student.academicStatus === 'ACTIVE' && !student.accountEnabled && (
                <div className="mt-5">
                  <Button disabled={syncingAccess} onClick={() => void reconcileAccountAccess()} leftIcon={<ShieldCheck className="h-4 w-4" />}>
                    {syncingAccess ? 'Enabling access...' : 'Enable sign-in access'}
                  </Button>
                </div>
              )}
            </Card>

            {isManager && <Card title="Guardians" subtitle="Manage the student’s guardian contacts"
              action={<Button size="sm" leftIcon={<Plus className="h-4 w-4" />} onClick={() => setEditor({ kind: 'guardian' })}>Add guardian</Button>}>
              {guardians.length === 0 ? <EmptyState title="No guardians" description="No guardian records have been added." /> : (
                <div className="grid gap-3 md:grid-cols-2">
                  {guardians.map((guardian) => <article key={guardian.id} className="rounded-lg border border-slate-200 p-4">
                    <div className="flex items-start justify-between gap-3">
                      <div><h3 className="font-semibold text-slate-900">{guardian.fullName}</h3>
                        <p className="text-sm text-slate-500">{guardian.relationship}{guardian.primary ? ' · Primary' : ''}</p>
                        <p className="mt-2 text-sm text-slate-700">{guardian.phone}</p>
                        {guardian.email && <p className="text-sm text-slate-500">{guardian.email}</p>}
                      </div>
                      <div className="flex">
                        <Button variant="ghost" size="sm" onClick={() => setEditor({ kind: 'guardian', record: guardian })} aria-label="Edit guardian"><Pencil className="h-4 w-4" /></Button>
                        <Button variant="ghost" size="sm" onClick={() => void removeGuardian(guardian)} aria-label="Remove guardian"><Trash2 className="h-4 w-4" /></Button>
                      </div>
                    </div>
                  </article>)}
                </div>
              )}
            </Card>}

            <Card title="Enrollments" subtitle="Semester enrollment history"
              action={isManager ? <Button size="sm" leftIcon={<Plus className="h-4 w-4" />} onClick={() => setEditor({ kind: 'enrollment' })}>Add enrollment</Button> : undefined}>
              {enrollments.length === 0 ? <EmptyState title="No enrollments" description="No academic enrollments are recorded for this student." /> : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[640px] text-left text-sm">
                    <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500">
                      <tr>{['Academic year', 'Program', 'Semester', 'Enrollment date', 'Status', ...(isManager ? [''] : [])].map((label, index) => <th key={`${label}-${index}`} className="px-3 py-3">{label}</th>)}</tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {enrollments.map((enrollment) => <tr key={enrollment.id}>
                        <td className="px-3 py-3">{enrollment.academicYearCode}</td><td className="px-3 py-3">{enrollment.programName}</td>
                        <td className="px-3 py-3">Semester {enrollment.semesterNumber}</td><td className="px-3 py-3">{enrollment.enrollmentDate}</td>
                        <td className="px-3 py-3">{enrollment.status}</td>
                        {isManager && <td className="px-3 py-3 text-right"><Button variant="ghost" size="sm" onClick={() => setEditor({ kind: 'enrollment', record: enrollment })} aria-label="Edit enrollment"><Pencil className="h-4 w-4" /></Button></td>}
                      </tr>)}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>
          </>
        ) : !error ? <EmptyState title="Student not found" description="The student record could not be loaded." /> : null}
      </div>
      {editor?.kind === 'guardian' && isManager && <RecordFormDialog
        key={editor.record ? `guardian-${editor.record.id}` : 'guardian-new'}
        title={`${editor.record ? 'Edit' : 'Add'} guardian`}
        fields={guardianFields}
        initial={guardianInitial}
        onClose={() => setEditor(null)}
        onSubmit={saveRecord}
      />}
      {editor?.kind === 'enrollment' && isManager && <RecordFormDialog
        key={editor.record ? `enrollment-${editor.record.id}` : 'enrollment-new'}
        title={`${editor.record ? 'Edit' : 'Add'} enrollment`}
        fields={enrollmentFields}
        initial={enrollmentInitial}
        onClose={() => setEditor(null)}
        onSubmit={saveRecord}
      />}
    </DashboardLayout>
  )
}

function Detail({ label, value }: { label: string; value?: string }) {
  return <div><dt className="text-xs font-medium text-slate-500">{label}</dt><dd className="mt-1 text-sm text-slate-900">{value || '—'}</dd></div>
}
