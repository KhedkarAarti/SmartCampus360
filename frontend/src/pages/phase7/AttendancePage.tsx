import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Activity, Camera, Check, QrCode, RefreshCw, UserCheck } from 'lucide-react'
import { normalizeApiError } from '@/api/axiosClient'
import { phase6Api } from '@/api/phase6Api'
import { phase7Api } from '@/api/phase7Api'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import { useAuth } from '@/auth/useAuth'
import type {
  AttendanceAnalytics,
  AttendanceRecord,
  AttendanceSession,
  QrAttendance,
  StudentAttendanceSummary,
} from '@/types/phase7'
import type { FacultyResponse, SemesterResponse, SubjectResponse } from '@/types/phase6'
import type { Classroom } from '@/types/phase7'

type View = 'sessions' | 'records' | 'scanner' | 'reports'
type BarcodeResult = { rawValue: string }
type NativeBarcodeDetector = { detect(source: HTMLVideoElement): Promise<BarcodeResult[]> }
type BarcodeDetectorWindow = Window & {
  BarcodeDetector?: new (options: { formats: string[] }) => NativeBarcodeDetector
}

const FIELD =
  'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 shadow-xs outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-100'

export function AttendancePage() {
  const { user } = useAuth()
  const role = user?.role
  const studentMode = role === 'STUDENT'
  const [view, setView] = useState<View>(studentMode ? 'scanner' : 'sessions')
  const activeView = studentMode && view !== 'records' ? 'scanner' : view
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [sessions, setSessions] = useState<AttendanceSession[]>([])
  const [records, setRecords] = useState<AttendanceRecord[]>([])
  const [analytics, setAnalytics] = useState<AttendanceAnalytics | null>(null)
  const [studentSummary, setStudentSummary] = useState<StudentAttendanceSummary | null>(null)
  const [studentId, setStudentId] = useState<number | null>(null)
  const [semesters, setSemesters] = useState<SemesterResponse[]>([])
  const [subjects, setSubjects] = useState<SubjectResponse[]>([])
  const [faculty, setFaculty] = useState<FacultyResponse[]>([])
  const [classrooms, setClassrooms] = useState<Classroom[]>([])
  const [ownFacultyId, setOwnFacultyId] = useState<number | null>(null)
  const [showCreate, setShowCreate] = useState(false)
  const [selectedQr, setSelectedQr] = useState<QrAttendance | null>(null)
  const [selectedSession, setSelectedSession] = useState<number | null>(null)
  const [roster, setRoster] = useState<{ id: number; fullName: string; enrollmentNumber: string }[]>([])
  const [cameraError, setCameraError] = useState('')
  const [scanning, setScanning] = useState(false)
  const [dateFilter, setDateFilter] = useState('')
  const videoRef = useRef<HTMLVideoElement>(null)
  const streamRef = useRef<MediaStream | null>(null)
  const frameRef = useRef<number | null>(null)
  const scanBusyRef = useRef(false)
  const [form, setForm] = useState({
    semesterId: '',
    subjectId: '',
    facultyId: '',
    classroomId: '',
    sessionDate: new Date().toISOString().slice(0, 10),
    startTime: '09:00',
  })

  async function reload() {
    setLoading(true)
    setError('')
    try {
      if (studentMode) {
        const profile = await phase6Api.studentMe()
        setStudentId(profile.data.id)
        const [summary, recordPage] = await Promise.all([
          phase7Api.studentSummary(profile.data.id),
          phase7Api.records({ page: 0, size: 100 }),
        ])
        setStudentSummary(summary.data)
        setRecords(recordPage.data.content)
        return
      }

      const [sessionPage, recordPage, report] = await Promise.all([
        phase7Api.sessions({ page: 0, size: 100 }),
        phase7Api.records({ page: 0, size: 100 }),
        phase7Api.analytics(),
      ])
      setSessions(sessionPage.data.content)
      setRecords(recordPage.data.content)
      setAnalytics(report.data)
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void Promise.resolve().then(reload)
    if (!studentMode) {
      void (async () => {
        try {
          const [semesterPage, subjectPage, roomResult] = await Promise.all([
            phase6Api.semesters({ page: 0, size: 100 }),
            phase6Api.subjects({ page: 0, size: 100 }),
            phase7Api.classrooms(),
          ])
          setSemesters(semesterPage.data.content)
          setSubjects(subjectPage.data.content)
          setClassrooms(roomResult.data)
          if (role === 'FACULTY') {
            const profile = await phase6Api.facultyMe()
            setOwnFacultyId(profile.data.id)
            setFaculty([profile.data])
            setForm((current) => ({ ...current, facultyId: String(profile.data.id) }))
          } else {
            const facultyPage = await phase6Api.faculty({ page: 0, size: 100 })
            setFaculty(facultyPage.data.content)
          }
        } catch (requestError) {
          setError(normalizeApiError(requestError).message)
        }
      })()
    }
    // Load on authenticated role changes; state setters are stable.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [role])

  function reportError(requestError: unknown) {
    setError(normalizeApiError(requestError).message)
    setNotice('')
  }

  async function performSessionAction(
    action: (id: number) => Promise<unknown>,
    session: AttendanceSession,
    successText: string,
  ) {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await action(session.id)
      setNotice(successText)
      await reload()
    } catch (requestError) {
      reportError(requestError)
    } finally {
      setBusy(false)
    }
  }

  async function createSession(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await phase7Api.createSession({
        semesterId: Number(form.semesterId),
        subjectId: Number(form.subjectId),
        facultyId: role === 'FACULTY' ? ownFacultyId : Number(form.facultyId),
        classroomId: form.classroomId ? Number(form.classroomId) : null,
        sessionDate: form.sessionDate,
        startTime: form.startTime,
      })
      setShowCreate(false)
      setNotice('Attendance session created.')
      await reload()
    } catch (requestError) {
      reportError(requestError)
    } finally {
      setBusy(false)
    }
  }

  async function showQr(session: AttendanceSession) {
    setBusy(true)
    setError('')
    try {
      const result = await phase7Api.qr(session.id)
      setSelectedQr(result.data)
    } catch (requestError) {
      reportError(requestError)
    } finally {
      setBusy(false)
    }
  }

  async function showRoster(sessionId: number) {
    setSelectedSession(sessionId)
    setError('')
    try {
      const result = await phase7Api.sessionStudents(sessionId)
      setRoster(result.data)
    } catch (requestError) {
      reportError(requestError)
    }
  }

  async function markManually(sessionId: number, studentIdValue: number, status: string) {
    setBusy(true)
    setError('')
    try {
      await phase7Api.manualAttendance(sessionId, { studentId: studentIdValue, status })
      setNotice('Attendance record saved.')
      await Promise.all([showRoster(sessionId), reload()])
    } catch (requestError) {
      reportError(requestError)
    } finally {
      setBusy(false)
    }
  }

  async function updateRecord(record: AttendanceRecord, status: string, reason: string) {
    setBusy(true)
    setError('')
    try {
      await phase7Api.updateRecord(record.id, { status, reason })
      setNotice('Attendance updated and audit history recorded.')
      await reload()
    } catch (requestError) {
      reportError(requestError)
    } finally {
      setBusy(false)
    }
  }

  function stopCamera() {
    if (frameRef.current !== null) cancelAnimationFrame(frameRef.current)
    frameRef.current = null
    streamRef.current?.getTracks().forEach((track) => track.stop())
    streamRef.current = null
    if (videoRef.current) videoRef.current.srcObject = null
    setScanning(false)
  }

  async function startCamera() {
    setCameraError('')
    const Detector = (window as BarcodeDetectorWindow).BarcodeDetector
    if (!Detector) {
      setCameraError('QR scanning is not supported by this browser. Use a current Chrome or Edge browser.')
      return
    }
    if (!navigator.mediaDevices?.getUserMedia) {
      setCameraError('Camera access is unavailable in this browser or page context.')
      return
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: { ideal: 'environment' } },
        audio: false,
      })
      streamRef.current = stream
      if (!videoRef.current) throw new Error('Camera preview is not ready.')
      videoRef.current.srcObject = stream
      await videoRef.current.play()
      setScanning(true)
      scanBusyRef.current = false
      const detector = new Detector({ formats: ['qr_code'] })
      const scan = async () => {
        const video = videoRef.current
        if (!video || !streamRef.current) return
        try {
          if (!scanBusyRef.current && video.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA) {
            const values = await detector.detect(video)
            const payload = values[0]?.rawValue
            if (payload) {
              scanBusyRef.current = true
              await phase7Api.markAttendance(payload)
              setNotice('Attendance was recorded by the authenticated account.')
              stopCamera()
              await reload()
              return
            }
          }
          frameRef.current = requestAnimationFrame(() => void scan())
        } catch (requestError) {
          setCameraError(normalizeApiError(requestError).message)
          stopCamera()
        }
      }
      frameRef.current = requestAnimationFrame(() => void scan())
    } catch (cameraFailure) {
      const name = cameraFailure instanceof DOMException ? cameraFailure.name : ''
      setCameraError(
        name === 'NotAllowedError'
          ? 'Camera permission was denied. Allow camera access and try again.'
          : name === 'NotFoundError'
            ? 'No camera was found on this device.'
            : cameraFailure instanceof Error
              ? cameraFailure.message
              : 'Unable to start the camera.',
      )
      stopCamera()
    }
  }

  useEffect(() => () => {
    streamRef.current?.getTracks().forEach((track) => track.stop())
    if (frameRef.current !== null) cancelAnimationFrame(frameRef.current)
  }, [])

  if (!user) return <LoadingSpinner label="Loading attendance workspace..." />

  const visibleSessions = dateFilter
    ? sessions.filter((session) => session.sessionDate === dateFilter)
    : sessions

  return (
    <DashboardLayout role={user.role}>
      <div className="space-y-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p className="text-sm font-medium uppercase tracking-wide text-brand-700">Phase 7</p>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">Smart Attendance</h1>
            <p className="mt-1 text-sm text-slate-600">
              QR check-ins, managed sessions, attendance records, and shortage insights.
            </p>
          </div>
          {!studentMode && (
            <Button onClick={() => setShowCreate((current) => !current)} leftIcon={<UserCheck className="h-4 w-4" />}>
              {showCreate ? 'Close form' : 'Create session'}
            </Button>
          )}
        </div>

        {error && <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</div>}
        {notice && <div role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</div>}

        <div className="flex flex-wrap gap-2" role="tablist" aria-label="Attendance sections">
          {(studentMode
            ? [['scanner', 'Scan QR'], ['records', 'My attendance']]
            : [['sessions', 'Sessions'], ['records', 'Records'], ['reports', 'Reports & shortages']]).map(([key, label]) => (
            <button
              key={key}
              type="button"
              role="tab"
              aria-selected={activeView === key}
              onClick={() => setView(key as View)}
              className={`rounded-lg px-4 py-2 text-sm font-medium ${activeView === key ? 'bg-brand-700 text-white' : 'bg-white text-slate-700 ring-1 ring-slate-200 hover:bg-slate-50'}`}
            >
              {label}
            </button>
          ))}
        </div>

        {loading ? <LoadingSpinner label="Loading live attendance data..." /> : (
          <>
            {studentMode && studentSummary && (
              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <MetricCard label="Attendance" value={`${studentSummary.attendancePercentage}%`} />
                <MetricCard label="Classes attended" value={`${studentSummary.classesAttended}`} />
                <MetricCard label="Classes counted" value={`${studentSummary.classesConducted}`} />
                <MetricCard label="Required threshold" value={`${studentSummary.requiredThresholdPercentage}%`} />
              </div>
            )}

            {activeView === 'scanner' && studentMode && (
              <Card title="Scan a live attendance QR" subtitle="Attendance is submitted for your authenticated student account only.">
                <div className="grid gap-5 lg:grid-cols-[minmax(0,1.3fr)_minmax(260px,0.7fr)]">
                  <div className="overflow-hidden rounded-xl bg-slate-950">
                    <video ref={videoRef} className="aspect-video w-full object-cover" playsInline muted aria-label="QR scanner camera preview" />
                  </div>
                  <div className="space-y-4">
                    <p className="text-sm leading-6 text-slate-600">Point your rear camera at an active session QR. The server validates expiry, session status, enrollment, and duplicate submissions.</p>
                    <p className="text-sm leading-6 text-slate-600">Open this scanner in the authenticated Student Portal. The QR contains a short-lived attendance code, not a web link, so your phone’s regular camera will display text instead of opening the app.</p>
                    {cameraError && <p role="alert" className="rounded-lg bg-red-50 p-3 text-sm text-red-800">{cameraError}</p>}
                    <div className="flex gap-2">
                      {!scanning ? (
                        <Button onClick={() => void startCamera()} leftIcon={<Camera className="h-4 w-4" />}>Enable camera</Button>
                      ) : (
                        <Button variant="danger" onClick={stopCamera}>Stop scanning</Button>
                      )}
                      <Button variant="outline" onClick={() => void reload()} leftIcon={<RefreshCw className="h-4 w-4" />}>Refresh</Button>
                    </div>
                    {studentId && <p className="text-xs text-slate-500">Student profile linked to your account is active for this attendance view.</p>}
                  </div>
                </div>
              </Card>
            )}

            {activeView === 'sessions' && !studentMode && (
              <div className="space-y-5">
                {showCreate && (
                  <Card title="New attendance session" subtitle="Class identity is the selected program and semester.">
                    <form onSubmit={(event) => void createSession(event)} className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                      <label className="space-y-1 text-sm font-medium text-slate-700">Semester
                        <select required className={FIELD} value={form.semesterId} onChange={(event) => setForm({ ...form, semesterId: event.target.value })}>
                          <option value="">Choose semester</option>
                          {semesters.map((semester) => <option key={semester.id} value={semester.id}>{semester.programCode} · {semester.name} · {semester.academicYearCode}</option>)}
                        </select>
                      </label>
                      <label className="space-y-1 text-sm font-medium text-slate-700">Subject
                        <select required className={FIELD} value={form.subjectId} onChange={(event) => setForm({ ...form, subjectId: event.target.value })}>
                          <option value="">Choose subject</option>
                          {subjects.filter((subject) => subject.active).map((subject) => <option key={subject.id} value={subject.id}>{subject.code} · {subject.name}</option>)}
                        </select>
                      </label>
                      {role !== 'FACULTY' && <label className="space-y-1 text-sm font-medium text-slate-700">Faculty
                        <select required className={FIELD} value={form.facultyId} onChange={(event) => setForm({ ...form, facultyId: event.target.value })}>
                          <option value="">Choose faculty</option>
                          {faculty.filter((item) => item.employmentStatus === 'ACTIVE').map((item) => <option key={item.id} value={item.id}>{item.fullName}</option>)}
                        </select>
                      </label>}
                      <label className="space-y-1 text-sm font-medium text-slate-700">Classroom (optional)
                        <select className={FIELD} value={form.classroomId} onChange={(event) => setForm({ ...form, classroomId: event.target.value })}>
                          <option value="">No classroom</option>
                          {classrooms.filter((room) => room.available).map((room) => <option key={room.id} value={room.id}>{room.buildingName} · {room.roomNumber} ({room.capacity})</option>)}
                        </select>
                      </label>
                      <label className="space-y-1 text-sm font-medium text-slate-700">Session date
                        <input required type="date" className={FIELD} value={form.sessionDate} onChange={(event) => setForm({ ...form, sessionDate: event.target.value })} />
                      </label>
                      <label className="space-y-1 text-sm font-medium text-slate-700">Lecture start time
                        <input required type="time" className={FIELD} value={form.startTime} onChange={(event) => setForm({ ...form, startTime: event.target.value })} />
                      </label>
                      <div className="sm:col-span-2 lg:col-span-3"><Button type="submit" isLoading={busy}>Create session</Button></div>
                    </form>
                  </Card>
                )}
                <Card title="Attendance sessions" subtitle="Start a session before generating a short-lived QR token.">
                  <div className="mb-4 flex flex-wrap items-center gap-3">
                    <label className="text-sm text-slate-600">Filter by date
                      <input type="date" className={`${FIELD} mt-1 min-w-48`} value={dateFilter} onChange={(event) => setDateFilter(event.target.value)} />
                    </label>
                    <Button variant="outline" size="sm" onClick={() => void reload()} leftIcon={<RefreshCw className="h-4 w-4" />}>Refresh</Button>
                  </div>
                  {visibleSessions.length === 0 ? <EmptyMessage text="No attendance sessions match this view." /> : (
                    <div className="grid gap-4 xl:grid-cols-2">
                      {visibleSessions.map((session) => (
                        <section key={session.id} className="rounded-xl border border-slate-200 p-4">
                          <div className="flex flex-wrap items-start justify-between gap-2">
                            <div>
                              <h3 className="font-semibold text-slate-900">{session.subjectCode} · {session.subjectName}</h3>
                              <p className="mt-1 text-sm text-slate-600">{session.programName} · Semester {session.semesterNumber}</p>
                            </div>
                            <Badge tone={session.status === 'ACTIVE' ? 'success' : session.status === 'CLOSED' ? 'neutral' : session.status === 'CANCELLED' ? 'danger' : 'warning'}>{session.status}</Badge>
                          </div>
                          <div className="mt-3 grid grid-cols-2 gap-2 text-sm text-slate-600">
                            <p>{session.sessionDate} · {session.startTime}</p><p>{session.facultyName}</p>
                            <p>{session.classroomName ?? 'Classroom not assigned'}</p><p>{session.presentCount} present · {session.absentCount} absent</p>
                          </div>
                          <div className="mt-4 flex flex-wrap gap-2">
                            {session.status === 'SCHEDULED' && <Button size="sm" onClick={() => void performSessionAction(phase7Api.startSession, session, 'Attendance session started.')}>Start</Button>}
                            {session.status === 'ACTIVE' && <>
                              <Button size="sm" onClick={() => void showQr(session)} leftIcon={<QrCode className="h-4 w-4" />}>Generate QR</Button>
                              <Button size="sm" variant="secondary" onClick={() => void performSessionAction(phase7Api.closeSession, session, 'Session closed; missing enrolled students recorded absent.')}>Close session</Button>
                            </>}
                            {session.status !== 'CLOSED' && session.status !== 'CANCELLED' && <Button size="sm" variant="outline" onClick={() => void performSessionAction(phase7Api.cancelSession, session, 'Session cancelled and QR token invalidated.')}>Cancel</Button>}
                            <Button size="sm" variant="outline" onClick={() => void showRoster(session.id)}>Roster / mark</Button>
                          </div>
                          {selectedSession === session.id && (
                            <div className="mt-4 border-t border-slate-100 pt-4">
                              <p className="mb-2 text-sm font-semibold text-slate-800">Enrolled student roster</p>
                              {roster.length === 0 ? <EmptyMessage text="No enrolled students were returned for this semester." /> : (
                                <div className="max-h-60 space-y-2 overflow-auto">
                                  {roster.map((student) => (
                                    <div key={student.id} className="flex flex-wrap items-center justify-between gap-2 rounded-lg bg-slate-50 px-3 py-2">
                                      <span className="text-sm">{student.fullName} <span className="text-slate-500">· {student.enrollmentNumber}</span></span>
                                      <div className="flex gap-1">
                                        <Button size="sm" variant="outline" disabled={busy || records.some((record) => record.sessionId === session.id && record.studentId === student.id)} onClick={() => void markManually(session.id, student.id, 'PRESENT')}>Present</Button>
                                        <Button size="sm" variant="outline" disabled={busy || records.some((record) => record.sessionId === session.id && record.studentId === student.id)} onClick={() => void markManually(session.id, student.id, 'ABSENT')}>Absent</Button>
                                      </div>
                                    </div>
                                  ))}
                                </div>
                              )}
                            </div>
                          )}
                        </section>
                      ))}
                    </div>
                  )}
                </Card>
              </div>
            )}

            {activeView === 'records' && (
              <div className="space-y-4">
                {studentMode && studentSummary && (
                  <Card title="My attendance summary" subtitle="Attendance values are calculated from closed-session records.">
                    <div className="flex flex-wrap items-center gap-3">
                      <span className="text-3xl font-bold text-slate-900">{studentSummary.attendancePercentage}%</span>
                      {studentSummary.atRisk
                        ? <Badge tone="danger">Below {studentSummary.requiredThresholdPercentage}% threshold</Badge>
                        : <Badge tone="success">On track</Badge>}
                      <span className="text-sm text-slate-600">
                        {studentSummary.additionalConsecutiveClassesToReachThreshold < 0
                          ? 'The configured threshold cannot be reached without a perfect record.'
                          : `${studentSummary.additionalConsecutiveClassesToReachThreshold} consecutive attended classes needed to reach the threshold.`}
                      </span>
                    </div>
                  </Card>
                )}
                <Card title={studentMode ? 'My attendance history' : 'Attendance records'} subtitle="Use the edit action to record authorized changes with an audit reason.">
                  {records.length === 0 ? <EmptyMessage text="No attendance records are available." /> : (
                    <div className="overflow-x-auto">
                      <table className="w-full min-w-[780px] text-left text-sm">
                        <thead className="text-xs uppercase tracking-wide text-slate-500"><tr>
                          <th className="px-3 py-2">Student</th><th className="px-3 py-2">Subject / date</th><th className="px-3 py-2">Status</th><th className="px-3 py-2">Marked at</th><th className="px-3 py-2">Source / change</th>
                        </tr></thead>
                        <tbody className="divide-y divide-slate-100">
                          {records.map((record) => <AttendanceRecordRow key={record.id} record={record} busy={busy} studentMode={studentMode} onUpdate={updateRecord} />)}
                        </tbody>
                      </table>
                    </div>
                  )}
                </Card>
              </div>
            )}

            {activeView === 'reports' && !studentMode && (
              <div className="space-y-5">
                {analytics && <>
                  <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                    <MetricCard label="Classes conducted" value={`${analytics.totalClassesConducted}`} />
                    <MetricCard label="Present records" value={`${analytics.presentCount}`} />
                    <MetricCard label="Absent records" value={`${analytics.absentCount}`} />
                    <MetricCard label="Overall attendance" value={`${analytics.overallAttendancePercentage}%`} />
                  </div>
                  <Card title="Attendance shortage report" subtitle={`At-risk students are below the configured ${analytics.requiredThresholdPercentage}% threshold.`}>
                    {analytics.students.filter((item) => item.atRisk).length === 0
                      ? <EmptyMessage text="No shortage warnings are indicated by current records." />
                      : <div className="overflow-x-auto"><table className="w-full min-w-[620px] text-left text-sm">
                        <thead className="text-xs uppercase text-slate-500"><tr><th className="px-3 py-2">Student</th><th className="px-3 py-2">Enrollment</th><th className="px-3 py-2">Attendance</th><th className="px-3 py-2">Attended / counted</th><th className="px-3 py-2">Actionable estimate</th></tr></thead>
                        <tbody className="divide-y divide-slate-100">{analytics.students.filter((item) => item.atRisk).map((item) => <tr key={item.studentId}>
                          <td className="px-3 py-3 font-medium">{item.studentName}</td><td className="px-3 py-3">{item.enrollmentNumber}</td>
                          <td className="px-3 py-3"><Badge tone="danger">{item.attendancePercentage}%</Badge></td>
                          <td className="px-3 py-3">{item.classesAttended} / {item.classesConducted}</td>
                          <td className="px-3 py-3">{item.additionalConsecutiveClassesToReachThreshold < 0 ? 'Unreachable at 100%' : `${item.additionalConsecutiveClassesToReachThreshold} more attended classes`}</td>
                        </tr>)}</tbody>
                      </table></div>}
                  </Card>
                  <div className="grid gap-5 lg:grid-cols-2">
                    <Card title="Subject attendance"><SummaryTable rows={analytics.subjects.map((item) => ({ id: item.subjectId, label: item.subjectName, percentage: item.attendancePercentage, count: `${item.presentRecords} present / ${item.absentRecords} absent` }))} /></Card>
                    <Card title="Department attendance"><SummaryTable rows={analytics.departments.map((item) => ({ id: item.departmentId, label: item.departmentName, percentage: item.attendancePercentage, count: `${item.presentRecords} present / ${item.absentRecords} absent` }))} /></Card>
                  </div>
                </>}
                {!analytics && <EmptyMessage text="Attendance analytics are unavailable." />}
              </div>
            )}
          </>
        )}

        {selectedQr && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4" role="dialog" aria-modal="true" aria-label="Attendance QR code">
            <div className="w-full max-w-sm rounded-2xl bg-white p-6 text-center shadow-xl">
              <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-brand-50 text-brand-700"><QrCode className="h-6 w-6" /></div>
              <h2 className="text-lg font-semibold">Live attendance QR</h2>
              <img src={selectedQr.imageDataUrl} alt="Short-lived QR code for attendance check-in" className="mx-auto my-4 h-64 w-64" />
              <p className="text-sm text-slate-600">Expires {new Date(selectedQr.expiresAt).toLocaleTimeString()} · generate a new QR after expiry.</p>
              <Button className="mt-4 w-full" variant="outline" onClick={() => setSelectedQr(null)}>Close</Button>
            </div>
          </div>
        )}
      </div>
    </DashboardLayout>
  )
}

function AttendanceRecordRow({ record, busy, studentMode, onUpdate }: {
  record: AttendanceRecord
  busy: boolean
  studentMode: boolean
  onUpdate: (record: AttendanceRecord, status: string, reason: string) => Promise<void>
}) {
  const [status, setStatus] = useState(record.status)
  const [reason, setReason] = useState('')
  const [editing, setEditing] = useState(false)
  return (
    <tr>
      <td className="px-3 py-3"><span className="font-medium">{record.studentName}</span><span className="block text-xs text-slate-500">{record.enrollmentNumber}</span></td>
      <td className="px-3 py-3">{record.subjectName}<span className="block text-xs text-slate-500">{record.sessionDate} · {record.startTime}</span></td>
      <td className="px-3 py-3"><Badge tone={record.status === 'PRESENT' || record.status === 'LATE' ? 'success' : record.status === 'ABSENT' ? 'danger' : 'neutral'}>{record.status}</Badge></td>
      <td className="px-3 py-3">{new Date(record.markedAt).toLocaleString()}</td>
      <td className="px-3 py-3">
        <span className="text-xs text-slate-500">{record.source}</span>
        {!studentMode && <div className="mt-1">
          {!editing ? <button type="button" className="text-xs font-medium text-brand-700 hover:underline" onClick={() => setEditing(true)}>Edit with reason</button> : (
            <div className="flex min-w-52 flex-col gap-2">
              <select className={FIELD} value={status} onChange={(event) => setStatus(event.target.value as AttendanceRecord['status'])}>
                {(['PRESENT', 'ABSENT', 'LATE', 'EXCUSED'] as const).map((value) => <option key={value}>{value}</option>)}
              </select>
              <input className={FIELD} value={reason} onChange={(event) => setReason(event.target.value)} placeholder="Reason for change" maxLength={255} />
              <div className="flex gap-2">
                <Button size="sm" disabled={busy || !reason.trim()} onClick={() => void onUpdate(record, status, reason).then(() => setEditing(false))}><Check className="h-3.5 w-3.5" />Save</Button>
                <Button size="sm" variant="ghost" onClick={() => setEditing(false)}>Cancel</Button>
              </div>
            </div>
          )}
        </div>}
      </td>
    </tr>
  )
}

function MetricCard({ label, value }: { label: string; value: string }) {
  return <Card><p className="text-sm text-slate-500">{label}</p><p className="mt-1 text-2xl font-bold text-slate-900">{value}</p></Card>
}

function SummaryTable({ rows }: { rows: { id: number; label: string; percentage: number; count: string }[] }) {
  if (rows.length === 0) return <EmptyMessage text="No closed-session records yet." />
  return <div className="space-y-3">{rows.map((row) => <div key={row.id} className="flex items-center justify-between gap-3 border-b border-slate-100 pb-3 last:border-0">
    <div><p className="font-medium text-slate-800">{row.label}</p><p className="text-xs text-slate-500">{row.count}</p></div>
    <div className="flex items-center gap-2"><div className="h-2 w-24 overflow-hidden rounded-full bg-slate-100"><div className="h-full rounded-full bg-brand-600" style={{ width: `${Math.min(100, row.percentage)}%` }} /></div><span className="w-12 text-right text-sm font-semibold">{row.percentage}%</span></div>
  </div>)}</div>
}

function EmptyMessage({ text }: { text: string }) {
  return <div className="rounded-lg border border-dashed border-slate-300 px-4 py-8 text-center text-sm text-slate-500"><Activity className="mx-auto mb-2 h-5 w-5" />{text}</div>
}
