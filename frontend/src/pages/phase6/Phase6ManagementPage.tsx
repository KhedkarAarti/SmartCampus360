import { useEffect, useState } from 'react'
import { phase6Api } from '@/api/phase6Api'
import { normalizeApiError } from '@/api/axiosClient'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import type { UserRole } from '@/types/auth'
import type { AcademicProgramResponse, DepartmentResponse, FacultyResponse, StudentResponse } from '@/types/phase6'

export type Phase6Mode = 'departments' | 'programs' | 'students' | 'faculty'

interface Props {
  role: UserRole
  mode: Phase6Mode
}

export function Phase6ManagementPage({ role, mode }: Props) {
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [departments, setDepartments] = useState<DepartmentResponse[]>([])
  const [programs, setPrograms] = useState<AcademicProgramResponse[]>([])
  const [students, setStudents] = useState<StudentResponse[]>([])
  const [faculty, setFaculty] = useState<FacultyResponse[]>([])

  useEffect(() => {
    let active = true
    const request =
      role === 'STUDENT' && mode === 'students'
        ? phase6Api.studentMe().then((response) => ({ data: { content: [response.data] } }))
        : role === 'FACULTY' && mode === 'faculty'
          ? phase6Api.facultyMe().then((response) => ({ data: { content: [response.data] } }))
          : mode === 'departments'
        ? phase6Api.departments({ search, page: 0, size: 100 })
        : mode === 'programs'
          ? phase6Api.programs({ search, page: 0, size: 100 })
          : mode === 'students'
            ? phase6Api.students({ search, page: 0, size: 100 })
            : phase6Api.faculty({ search, page: 0, size: 100 })
    request
      .then((response) => {
        if (!active) return
        if (mode === 'departments') setDepartments(response.data.content as DepartmentResponse[])
        if (mode === 'programs') setPrograms(response.data.content as AcademicProgramResponse[])
        if (mode === 'students') setStudents(response.data.content as StudentResponse[])
        if (mode === 'faculty') setFaculty(response.data.content as FacultyResponse[])
      })
      .catch((cause) => active && setError(normalizeApiError(cause).message))
      .finally(() => active && setLoading(false))
    return () => { active = false }
  }, [mode, role, search])

  const titles: Record<Phase6Mode, string> = {
    departments: 'Department Management',
    programs: 'Academic Program Management',
    students: 'Student Management',
    faculty: 'Faculty Management',
  }

  return (
    <DashboardLayout role={role}>
      <Card>
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h1 className="text-xl font-semibold text-slate-900">{titles[mode]}</h1>
            <p className="mt-1 text-sm text-slate-500">Live Phase 6 records from the campus API</p>
          </div>
          {mode !== 'faculty' && mode !== 'students' && (
            <input
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search records"
              className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          )}
        </div>
      </Card>
      {loading ? (
        <div className="mt-6"><LoadingSpinner label="Loading records..." /></div>
      ) : error ? (
        <div className="mt-6 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">{error}</div>
      ) : (
        <div className="mt-6">
          {mode === 'departments' && (departments.length === 0
            ? <EmptyState title="No departments" description="No department records were found." />
            : <RecordTable headers={['Code','Name','Status']} rows={departments.map(d => [d.code,d.name,d.active?'Active':'Inactive'])} />)}
          {mode === 'programs' && (programs.length === 0
            ? <EmptyState title="No programs" description="No academic programs were found." />
            : <RecordTable headers={['Code','Name','Department','Status']} rows={programs.map(p => [p.code,p.name,p.departmentName,p.active?'Active':'Inactive'])} />)}
          {mode === 'students' && (students.length === 0
            ? <EmptyState title="No students" description="No student records were found." />
            : <RecordTable headers={['Enrollment','Name','Program','Department','Status']} rows={students.map(s => [s.enrollmentNumber,s.fullName,s.programName,s.departmentName,s.academicStatus])} />)}
          {mode === 'faculty' && (faculty.length === 0
            ? <EmptyState title="No faculty" description="No faculty records were found." />
            : <RecordTable headers={['Employee Code','Name','Department','Designation','Status']} rows={faculty.map(f => [f.employeeCode,f.fullName,f.departmentName,f.designation,f.employmentStatus])} />)}
        </div>
      )}
    </DashboardLayout>
  )
}

function RecordTable({ headers, rows }: { headers: string[]; rows: string[][] }) {
  return (
    <Card className="overflow-x-auto">
      <table className="w-full text-left text-sm">
        <thead><tr>{headers.map(h => <th key={h} className="border-b px-3 py-3 text-slate-600">{h}</th>)}</tr></thead>
        <tbody>{rows.map((row, index) => (
          <tr key={index} className="border-b last:border-0">
            {row.map((value, cell) => <td key={cell} className="px-3 py-3 text-slate-700">{value}</td>)}
          </tr>
        ))}</tbody>
      </table>
    </Card>
  )
}
