import { useEffect, useState, type FormEvent } from 'react'
import { BarChart3, CalendarDays, CheckCircle2, Plus, RefreshCw } from 'lucide-react'
import { normalizeApiError } from '@/api/axiosClient'
import { phase6Api } from '@/api/phase6Api'
import { phase7Api } from '@/api/phase7Api'
import { phase8Api } from '@/api/phase8Api'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { useAuth } from '@/auth/useAuth'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import { Phase8Pagination } from '@/components/phase8/Phase8Pagination'
import type { AcademicYearResponse, SemesterResponse, StudentResponse, SubjectResponse } from '@/types/phase6'
import type { Examination, ExaminationReport, ExamRegistration, ExamResult, ExamSchedule } from '@/types/phase8'

const FIELD =
  'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 shadow-xs outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-100'

export function ExaminationsPage() {
  const { user } = useAuth()
  const role = user?.role ?? 'STUDENT'
  const manager = role === 'SUPER_ADMIN' || role === 'COLLEGE_ADMIN' || role === 'HOD'
  const canEnterResults = manager || role === 'FACULTY'
  const student = role === 'STUDENT'
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [exams, setExams] = useState<Examination[]>([])
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [schedules, setSchedules] = useState<ExamSchedule[]>([])
  const [registrations, setRegistrations] = useState<ExamRegistration[]>([])
  const [results, setResults] = useState<ExamResult[]>([])
  const [listPage, setListPage] = useState(0)
  const [listTotalPages, setListTotalPages] = useState(0)
  const [registrationPage, setRegistrationPage] = useState(0)
  const [registrationTotalPages, setRegistrationTotalPages] = useState(0)
  const [resultPage, setResultPage] = useState(0)
  const [resultTotalPages, setResultTotalPages] = useState(0)
  const [report, setReport] = useState<ExaminationReport | null>(null)
  const [editingExamId, setEditingExamId] = useState<number | null>(null)
  const [years, setYears] = useState<AcademicYearResponse[]>([])
  const [semesters, setSemesters] = useState<SemesterResponse[]>([])
  const [subjects, setSubjects] = useState<SubjectResponse[]>([])
  const [students, setStudents] = useState<StudentResponse[]>([])
  const [rooms, setRooms] = useState<{ id: number; roomNumber: string; capacity: number }[]>([])
  const selected = exams.find((exam) => exam.id === selectedId) ?? null
  const editingExam = exams.find((exam) => exam.id === editingExamId) ?? null

  async function load() {
    setError('')
    setLoading(true)
    try {
      if (student) {
        const [registrationResponse, resultResponse] = await Promise.all([
          phase8Api.myRegistrations({ page: registrationPage, size: 20 }),
          phase8Api.myResults({ page: resultPage, size: 20 }),
        ])
        setRegistrations(registrationResponse.data.content)
        setResults(resultResponse.data.content)
        setRegistrationTotalPages(registrationResponse.data.totalPages)
        setResultTotalPages(resultResponse.data.totalPages)
      } else {
        const response = await phase8Api.examinations({ page: listPage, size: 20 })
        setExams(response.data.content)
        setListTotalPages(response.data.totalPages)
        setSelectedId((current) => current && response.data.content.some((exam) => exam.id === current)
          ? current
          : response.data.content[0]?.id ?? null)
        if (manager) {
          const [yearsResponse, semestersResponse, subjectsResponse, studentResponse, classroomsResponse, reportResponse] =
            await Promise.all([
              phase6Api.academicYears({ page: 0, size: 100 }),
              phase6Api.semesters({ page: 0, size: 100 }),
              phase6Api.subjects({ page: 0, size: 100 }),
              phase6Api.students({ page: 0, size: 100 }),
              phase7Api.classrooms(),
              phase8Api.examReport(),
            ])
          setYears(yearsResponse.data.content)
          setSemesters(semestersResponse.data.content)
          setSubjects(subjectsResponse.data.content)
          setStudents(studentResponse.data.content)
          setRooms(classroomsResponse.data)
          setReport(reportResponse.data)
        }
      }
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setLoading(false)
    }
  }

  async function loadExamDetails(id: number) {
    try {
      const scheduleResponse = await phase8Api.schedules(id)
      setSchedules(scheduleResponse.data)
      const resultResponse = await phase8Api.results(id, { page: 0, size: 100 })
      setResults(resultResponse.data.content)
      if (!student) {
        const registrationResponse = await phase8Api.registrations(id, { page: 0, size: 100 })
        setRegistrations(registrationResponse.data.content)
      }
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    }
  }

  useEffect(() => {
    void Promise.resolve().then(() => load())
    // Load Phase 8 records when the authenticated role changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [role, listPage, registrationPage, resultPage])

  useEffect(() => {
    if (selectedId !== null) void Promise.resolve().then(() => loadExamDetails(selectedId))
    // Refresh details whenever the selected exam changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedId])

  async function submit(
    event: FormEvent<HTMLFormElement>,
    action: (form: FormData) => Promise<void>,
  ) {
    event.preventDefault()
    const formElement = event.currentTarget
    const formData = new FormData(formElement)
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await action(formData)
      await load()
      if (selectedId !== null && !student) await loadExamDetails(selectedId)
      formElement.reset()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function createExam(form: FormData) {
    const request = {
      name: form.get('name'),
      examCode: form.get('examCode'),
      examType: form.get('examType'),
      academicYearId: Number(form.get('academicYearId')),
      semesterId: Number(form.get('semesterId')),
      startDate: form.get('startDate'),
      endDate: form.get('endDate'),
    }
    if (editingExamId !== null) {
      await phase8Api.updateExamination(editingExamId, request)
      setNotice('Examination updated.')
      setEditingExamId(null)
    } else {
      await phase8Api.createExamination(request)
      setNotice('Examination created.')
    }
  }

  async function createSchedule(form: FormData) {
    if (selectedId === null) return
    await phase8Api.createSchedule(selectedId, {
      subjectId: Number(form.get('subjectId')),
      classroomId: Number(form.get('classroomId')),
      examDate: form.get('examDate'),
      startTime: form.get('startTime'),
      endTime: form.get('endTime'),
      maxMarks: Number(form.get('maxMarks')),
      passingMarks: Number(form.get('passingMarks')),
    })
    setNotice('Exam schedule added.')
  }

  async function registerStudent(form: FormData) {
    if (selectedId === null) return
    await phase8Api.registerStudent(selectedId, Number(form.get('studentId')))
    setNotice('Student registered.')
  }

  async function recordResult(form: FormData) {
    if (selectedId === null) return
    await phase8Api.recordResult(selectedId, {
      scheduleId: Number(form.get('scheduleId')),
      studentId: Number(form.get('studentId')),
      marksObtained: Number(form.get('marksObtained')),
      remarks: form.get('remarks') || null,
    })
    setNotice('Result saved.')
  }

  async function publishResults() {
    if (selectedId === null || !window.confirm('Publish all results for this examination? Published results become read-only.')) return
    setBusy(true)
    setError('')
    try {
      await phase8Api.publishExamination(selectedId)
      setNotice('Results published.')
      await load()
      await loadExamDetails(selectedId)
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function cancelSchedule(schedule: ExamSchedule) {
    if (selectedId === null || !window.confirm(`Cancel ${schedule.subjectName} on ${schedule.examDate}?`)) return
    setBusy(true)
    try {
      await phase8Api.cancelSchedule(selectedId, schedule.id)
      setNotice('Schedule cancelled.')
      await loadExamDetails(selectedId)
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function toggleActive(exam: Examination) {
    if (!window.confirm(`${exam.active ? 'Deactivate' : 'Activate'} ${exam.name}?`)) return
    setBusy(true)
    try {
      await phase8Api.setExaminationActive(exam.id, !exam.active)
      setNotice('Examination status updated.')
      await load()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <DashboardLayout role={role}><LoadingSpinner label="Loading examinations..." /></DashboardLayout>

  return (
    <DashboardLayout role={role}>
      <div className="space-y-6">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <p className="text-sm font-medium text-brand-700">Phase 8 · Academic operations</p>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">Examinations</h1>
            <p className="mt-1 text-sm text-slate-500">Schedules, registrations, marks and published results.</p>
          </div>
          <Button variant="outline" leftIcon={<RefreshCw className="h-4 w-4" />} onClick={() => void load()}>Refresh</Button>
        </div>
        {error && <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        {notice && <div role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700">{notice}</div>}

        {student ? (
          <div className="grid gap-5 xl:grid-cols-2">
            <Card title="My registrations" subtitle="Your examination registrations">
              {registrations.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Exam</th><th>Enrollment</th><th>Status</th></tr></thead>
                <tbody>{registrations.map((item) => <tr key={item.id} className="border-t border-slate-100">
                  <td className="py-3">{item.examinationName} · {item.examCode}</td><td>{item.enrollmentNumber}</td><td>{item.status}</td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No registrations yet" description="Your exam registrations will appear here." />}
              <Phase8Pagination page={registrationPage} totalPages={registrationTotalPages} onPageChange={setRegistrationPage} />
            </Card>
            <Card title="Published results" subtitle="Only results officially released by your institution are shown">
              {results.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Subject</th><th>Marks</th><th>Percent</th><th>Result</th></tr></thead>
                <tbody>{results.map((item) => <tr key={item.id} className="border-t border-slate-100">
                  <td className="py-3">{item.examinationName} · {item.subjectName}</td><td>{item.marksObtained} / {item.maxMarks}</td>
                  <td>{item.percentage}%</td><td><Badge tone={item.resultStatus === 'PASS' ? 'success' : 'warning'}>{item.resultStatus}</Badge></td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No published results" description="Published marks will be available here." />}
              <Phase8Pagination page={resultPage} totalPages={resultTotalPages} onPageChange={setResultPage} />
            </Card>
          </div>
        ) : (
          <>
            {manager && (
              <Card title={editingExam ? 'Edit examination' : 'Create examination'} subtitle="Scope is inherited from the selected program-semester relationship">
                <form key={editingExam?.id ?? 'new-exam'} className="grid gap-3 md:grid-cols-4" onSubmit={(event) => void submit(event, createExam)}>
                  <input className={FIELD} name="name" placeholder="Examination name" required maxLength={150} defaultValue={editingExam?.name ?? ''} />
                  <input className={FIELD} name="examCode" placeholder="Exam code" required maxLength={40} defaultValue={editingExam?.examCode ?? ''} />
                  <select className={FIELD} name="examType" required defaultValue={editingExam?.examType ?? ''}><option value="" disabled>Exam type</option>
                    {['INTERNAL', 'PRACTICAL', 'SEMESTER', 'SUPPLEMENTARY'].map((type) => <option key={type}>{type}</option>)}
                  </select>
                  <select className={FIELD} name="academicYearId" required defaultValue={editingExam?.academicYearId ?? ''}><option value="" disabled>Academic year</option>
                    {years.map((year) => <option key={year.id} value={year.id}>{year.yearCode}</option>)}
                  </select>
                  <select className={FIELD} name="semesterId" required defaultValue={editingExam?.semesterId ?? ''}><option value="" disabled>Program · semester</option>
                    {semesters.map((semester) => <option key={semester.id} value={semester.id}>
                      {semester.programName} · Sem {semester.semesterNumber} · {semester.academicYearCode}
                    </option>)}
                  </select>
                  <input className={FIELD} name="startDate" type="date" required aria-label="Start date" defaultValue={editingExam?.startDate ?? ''} />
                  <input className={FIELD} name="endDate" type="date" required aria-label="End date" defaultValue={editingExam?.endDate ?? ''} />
                  <div className="flex gap-2"><Button type="submit" isLoading={busy} leftIcon={<Plus className="h-4 w-4" />}>{editingExam ? 'Save changes' : 'Create'}</Button>
                    {editingExam && <Button variant="outline" onClick={() => setEditingExamId(null)}>Cancel</Button>}</div>
                </form>
              </Card>
            )}

            <div className="grid gap-5 xl:grid-cols-[minmax(0,0.8fr)_minmax(0,1.5fr)]">
              <Card title="Examination records" subtitle={`${exams.length} records loaded`}>
                {exams.length ? <div className="space-y-2">{exams.map((exam) => (
                  <div key={exam.id} className={`rounded-lg border p-3 ${selectedId === exam.id ? 'border-brand-300 bg-brand-50' : 'border-slate-200'}`}>
                    <div className="flex items-start justify-between gap-3">
                      <button className="min-w-0 flex-1 text-left" onClick={() => setSelectedId(exam.id)}>
                        <span className="block truncate font-semibold text-slate-900">{exam.name}</span>
                        <span className="mt-1 block text-xs text-slate-500">{exam.programName} · Sem {exam.semesterNumber} · {exam.academicYear}</span>
                      </button>
                      <div className="flex items-center gap-2"><Badge tone={exam.active ? 'success' : 'neutral'}>{exam.active ? exam.status : 'INACTIVE'}</Badge>
                        {manager && <button className="text-xs text-brand-700 hover:underline" onClick={() => void toggleActive(exam)}>{exam.active ? 'Deactivate' : 'Activate'}</button>}
                      </div>
                    </div>
                  </div>
                ))}</div> : <EmptyState title="No examinations" description="Create an examination to begin scheduling." />}
                <Phase8Pagination page={listPage} totalPages={listTotalPages} onPageChange={setListPage} />
              </Card>

              <div className="space-y-5">
                {selected ? (
                  <>
                    <Card title={selected.name} subtitle={`${selected.examCode} · ${selected.departmentName} · ${selected.startDate} – ${selected.endDate}`}
                      action={manager && <div className="flex gap-2">
                        <Button size="sm" variant="outline" onClick={() => setEditingExamId(selected.id)}>Edit exam</Button>
                        <Button size="sm" isLoading={busy} leftIcon={<CheckCircle2 className="h-4 w-4" />} onClick={() => void publishResults()}>Publish results</Button>
                      </div>}>
                      {schedules.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                        <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Subject</th><th>Date/time</th><th>Hall/capacity</th><th>Marks</th></tr></thead>
                        <tbody>{schedules.map((schedule) => <tr key={schedule.id} className="border-t border-slate-100">
                          <td className="py-3">{schedule.subjectCode} · {schedule.subjectName}</td>
                          <td>{schedule.examDate} {schedule.startTime}–{schedule.endTime}</td>
                          <td>{schedule.classroomName} · {schedule.seatingCapacity}</td>
                          <td>{schedule.passingMarks}/{schedule.maxMarks}<p className="text-xs text-slate-500">{schedule.status}</p>
                            {manager && schedule.status === 'SCHEDULED' && <button className="mt-1 text-xs text-red-600 hover:underline" onClick={() => void cancelSchedule(schedule)}>Cancel schedule</button>}</td>
                        </tr>)}</tbody>
                      </table></div> : <EmptyState title="No schedules" description="Add subject-wise schedules to this examination." />}
                    </Card>
                    {(manager || role === 'FACULTY') && (
                      <Card title="Registered students" subtitle={`${registrations.length} registrations`}>
                        {registrations.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                          <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Student</th><th>Enrollment</th><th>Status</th></tr></thead>
                          <tbody>{registrations.map((item) => <tr key={item.id} className="border-t border-slate-100">
                            <td className="py-3">{item.studentName}</td><td>{item.enrollmentNumber}</td><td>{item.status}</td>
                          </tr>)}</tbody>
                        </table></div> : <EmptyState title="No registrations" description="Eligible student registrations will appear here." />}
                      </Card>
                    )}
                    {(manager || canEnterResults) && (
                      <div className={`grid gap-5 ${manager ? 'lg:grid-cols-2' : ''}`}>
                        {manager && (
                        <Card title="Add schedule" subtitle="Room conflicts and class overlaps are checked by the backend">
                          <form className="grid gap-3 sm:grid-cols-2" onSubmit={(event) => void submit(event, createSchedule)}>
                            <select className={FIELD} name="subjectId" required defaultValue=""><option value="" disabled>Subject</option>
                              {subjects.map((subject) => <option key={subject.id} value={subject.id}>{subject.code} · {subject.name}</option>)}
                            </select>
                            <select className={FIELD} name="classroomId" required defaultValue=""><option value="" disabled>Hall</option>
                              {rooms.map((room) => <option key={room.id} value={room.id}>{room.roomNumber} · {room.capacity} seats</option>)}
                            </select>
                            <input className={FIELD} name="examDate" type="date" required aria-label="Exam date" />
                            <input className={FIELD} name="startTime" type="time" required aria-label="Start time" />
                            <input className={FIELD} name="endTime" type="time" required aria-label="End time" />
                            <input className={FIELD} name="maxMarks" type="number" min="0.01" step="0.01" placeholder="Maximum marks" required />
                            <input className={FIELD} name="passingMarks" type="number" min="0" step="0.01" placeholder="Passing marks" required />
                            <Button type="submit" isLoading={busy} leftIcon={<CalendarDays className="h-4 w-4" />}>Save schedule</Button>
                          </form>
                        </Card>
                        )}
                        {canEnterResults && (
                        <Card title="Registration and marks" subtitle="Use existing student records and assigned exam schedules">
                          {manager && <form className="mb-4 flex flex-wrap gap-2" onSubmit={(event) => void submit(event, registerStudent)}>
                            <select className={`${FIELD} min-w-48 flex-1`} name="studentId" required defaultValue=""><option value="" disabled>Eligible student</option>
                              {students.map((item) => <option key={item.id} value={item.id}>{item.enrollmentNumber} · {item.fullName}</option>)}
                            </select>
                            <Button type="submit" isLoading={busy}>Register</Button>
                          </form>}
                          <form className="grid gap-2 sm:grid-cols-2" onSubmit={(event) => void submit(event, recordResult)}>
                            <select className={FIELD} name="scheduleId" required defaultValue=""><option value="" disabled>Subject schedule</option>
                              {schedules.map((schedule) => <option key={schedule.id} value={schedule.id}>{schedule.subjectCode} · {schedule.examDate}</option>)}
                            </select>
                            <select className={FIELD} name="studentId" required defaultValue=""><option value="" disabled>Registered student</option>
                              {registrations.map((item) => <option key={item.studentId} value={item.studentId}>{item.enrollmentNumber} · {item.studentName}</option>)}
                            </select>
                            <input className={FIELD} name="marksObtained" type="number" min="0" step="0.01" placeholder="Marks obtained" required />
                            <input className={FIELD} name="remarks" placeholder="Remarks (optional)" maxLength={255} />
                            <Button type="submit" isLoading={busy}>Save marks</Button>
                          </form>
                        </Card>
                        )}
                      </div>
                    )}
                    <Card title="Results" subtitle="Marks are total marks; component marks are not represented in the existing model"
                      action={<BarChart3 className="h-5 w-5 text-brand-600" />}>
                      {results.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                        <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Student</th><th>Subject</th><th>Marks</th><th>Percent</th><th>Status</th></tr></thead>
                        <tbody>{results.map((item) => {
                          return <tr key={item.id} className="border-t border-slate-100">
                            <td className="py-3">{item.studentName} <span className="text-slate-500">({item.enrollmentNumber})</span></td>
                            <td>{item.subjectName}</td><td>{item.marksObtained}/{item.maxMarks}</td><td>{item.percentage}%</td>
                            <td><Badge tone={item.resultStatus === 'PASS' ? 'success' : 'warning'}>{item.published ? 'PUBLISHED · ' : ''}{item.resultStatus}</Badge></td>
                          </tr>
                        })}</tbody>
                      </table></div> : <EmptyState title="No result entries" description="Results will appear after marks are recorded." />}
                    </Card>
                  </>
                ) : <EmptyState title="Select an examination" description="Choose an examination from the list to view its schedules and records." />}
              </div>
            </div>
            {manager && report && (
              <Card title="Examination performance" subtitle="Statistics are derived from stored registration and result records">
                <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
                  {[['Examinations', report.examinations], ['Registrations', report.registeredStudents], ['Results', report.results], ['Pass', report.passed], ['Average', `${report.averagePercentage}%`]].map(([label, value]) => (
                    <div key={label} className="rounded-lg bg-slate-50 p-4"><p className="text-xs text-slate-500">{label}</p><p className="mt-1 text-xl font-bold text-slate-900">{value}</p></div>
                  ))}
                </div>
                <div className="mt-4 grid gap-4 lg:grid-cols-2">
                  <div><h3 className="mb-2 text-sm font-semibold">Subject performance</h3>{report.subjectPerformance.map((item) => <p key={item.subjectId} className="border-t py-2 text-sm">{item.subjectCode} · {item.subjectName}: {item.passed}/{item.resultCount} passed, {item.averagePercentage}% avg.</p>)}</div>
                  <div><h3 className="mb-2 text-sm font-semibold">Student performance</h3>{report.studentPerformance.slice(0, 10).map((item) => <p key={item.studentId} className="border-t py-2 text-sm">{item.enrollmentNumber} · {item.studentName}: {item.averagePercentage}%</p>)}</div>
                </div>
                {!!report.subjectPerformance.length && <div className="mt-5 h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={report.subjectPerformance} margin={{ top: 8, right: 12, left: 0, bottom: 8 }}>
                      <CartesianGrid strokeDasharray="3 3" />
                      <XAxis dataKey="subjectCode" tick={{ fontSize: 11 }} />
                      <YAxis />
                      <Tooltip />
                      <Bar dataKey="averagePercentage" fill="#2563eb" name="Average percentage" />
                    </BarChart>
                  </ResponsiveContainer>
                </div>}
              </Card>
            )}
          </>
        )}
      </div>
    </DashboardLayout>
  )
}
