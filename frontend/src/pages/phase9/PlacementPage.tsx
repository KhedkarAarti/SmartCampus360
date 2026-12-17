import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { BriefcaseBusiness, Building2, ChartNoAxesCombined, RefreshCw, Search, Users } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { normalizeApiError } from '@/api/axiosClient'
import { phase9Api } from '@/api/phase9Api'
import { useAuth } from '@/auth/useAuth'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Phase8Pagination } from '@/components/phase8/Phase8Pagination'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import type {
  ApplicationHistory,
  ApplicationStage,
  Company,
  CompanyProfile,
  DriveStatus,
  EligibleJob,
  JobPosting,
  JobStatus,
  PlacementAnalytics,
  PlacementApplication,
  PlacementDrive,
  PlacementLookups,
  PlacementResult,
  StudentEligibility,
} from '@/types/phase9'

export type PlacementView =
  | 'dashboard' | 'analytics' | 'companies' | 'company-profile' | 'jobs' | 'job-details'
  | 'drives' | 'drive-details' | 'opportunities' | 'my-applications' | 'applications'
  | 'eligibility' | 'results'

const FIELD =
  'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 shadow-xs outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-100'

interface PlacementPageProps {
  view: PlacementView
}

export function PlacementPage({ view }: PlacementPageProps) {
  const { user } = useAuth()
  const role = user?.role ?? 'STUDENT'
  const manager = role === 'SUPER_ADMIN' || role === 'COLLEGE_ADMIN' || role === 'PLACEMENT_OFFICER'
  const { id: routeId } = useParams()
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [search, setSearch] = useState('')
  const [appliedSearch, setAppliedSearch] = useState('')
  const [companies, setCompanies] = useState<Company[]>([])
  const [company, setCompany] = useState<CompanyProfile | null>(null)
  const [jobs, setJobs] = useState<JobPosting[]>([])
  const [eligibleJobs, setEligibleJobs] = useState<EligibleJob[]>([])
  const [drives, setDrives] = useState<PlacementDrive[]>([])
  const [drive, setDrive] = useState<PlacementDrive | null>(null)
  const [applications, setApplications] = useState<PlacementApplication[]>([])
  const [results, setResults] = useState<PlacementResult[]>([])
  const [eligibilityProfiles, setEligibilityProfiles] = useState<StudentEligibility[]>([])
  const [analytics, setAnalytics] = useState<PlacementAnalytics | null>(null)
  const [lookups, setLookups] = useState<PlacementLookups | null>(null)
  const [editingCompany, setEditingCompany] = useState<Company | null>(null)
  const [editingJob, setEditingJob] = useState<JobPosting | null>(null)
  const [editingProfile, setEditingProfile] = useState<StudentEligibility | null>(null)
  const [selectedJobId, setSelectedJobId] = useState<number | null>(null)
  const [jobDrives, setJobDrives] = useState<PlacementDrive[]>([])
  const [selectedDriveId, setSelectedDriveId] = useState('')
  const [history, setHistory] = useState<Record<number, ApplicationHistory[]>>({})
  const itemId = routeId ? Number(routeId) : undefined

  async function loadData(nextPage = page, searchTerm = appliedSearch) {
    setLoading(true)
    setError('')
    try {
      if (view === 'dashboard' || view === 'analytics') {
        const response = await phase9Api.analytics()
        setAnalytics(response.data)
      } else if (view === 'companies') {
        const response = await phase9Api.companies({ page: nextPage, size: 12, search: searchTerm || undefined })
        setCompanies(response.data.content)
        setTotalPages(response.data.totalPages)
      } else if (view === 'company-profile' && itemId) {
        const response = await phase9Api.companyHistory(itemId)
        setCompany(response.data)
      } else if (view === 'jobs') {
        const response = await phase9Api.jobs({ page: nextPage, size: 12, search: searchTerm || undefined })
        setJobs(response.data.content)
        setTotalPages(response.data.totalPages)
        if (manager) setLookups((await phase9Api.lookups()).data)
      } else if (view === 'job-details' && itemId) {
        if (role === 'STUDENT') {
          setEligibleJobs([(await phase9Api.checkJobEligibility(itemId)).data])
        } else {
          setJobs([(await phase9Api.job(itemId)).data])
        }
      } else if (view === 'drives') {
        const response = await phase9Api.drives({ page: nextPage, size: 12 })
        setDrives(response.data.content)
        setTotalPages(response.data.totalPages)
        if (manager) {
          const [jobResponse, lookupResponse] = await Promise.all([
            phase9Api.jobs({ page: 0, size: 100 }),
            phase9Api.lookups(),
          ])
          setJobs(jobResponse.data.content)
          setLookups(lookupResponse.data)
        }
      } else if (view === 'drive-details' && itemId) {
        const [driveResponse, applicationPage, eligiblePage] = await Promise.all([
          phase9Api.drive(itemId),
          phase9Api.driveApplications(itemId, { page: nextPage, size: 12 }),
          phase9Api.driveEligibleStudents(itemId, { page: 0, size: 50 }),
        ])
        setDrive(driveResponse.data)
        setApplications(applicationPage.data.content)
        setTotalPages(applicationPage.data.totalPages)
        setEligibilityProfiles(eligiblePage.data.content.map((student) => ({
          studentId: student.studentId,
          studentName: student.studentName,
          enrollmentNumber: student.enrollmentNumber,
          cumulativeGpa: student.cumulativeGpa,
          activeBacklogs: student.activeBacklogs,
        })))
      } else if (view === 'opportunities') {
        const response = await phase9Api.eligibleJobs({ page: nextPage, size: 12 })
        setEligibleJobs(response.data.content)
        setTotalPages(response.data.totalPages)
      } else if (view === 'my-applications') {
        const response = await phase9Api.myApplications({ page: nextPage, size: 12 })
        setApplications(response.data.content)
        setTotalPages(response.data.totalPages)
      } else if (view === 'applications') {
        const response = await phase9Api.applications({ page: nextPage, size: 12 })
        setApplications(response.data.content)
        setTotalPages(response.data.totalPages)
        if (manager) {
          const driveResponse = await phase9Api.drives({ page: 0, size: 100 })
          setDrives(driveResponse.data.content)
        }
      } else if (view === 'eligibility') {
        const response = await phase9Api.studentsEligibility({
          page: nextPage, size: 12, search: searchTerm || undefined,
        })
        setEligibilityProfiles(response.data.content)
        setTotalPages(response.data.totalPages)
      } else if (view === 'results') {
        const response = await phase9Api.results({ page: nextPage, size: 12 })
        setResults(response.data.content)
        setTotalPages(response.data.totalPages)
        if (manager) {
          const applicationResponse = await phase9Api.applications({ page: 0, size: 100 })
          setApplications(applicationResponse.data.content)
        }
      }
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void Promise.resolve().then(() => loadData())
    // Load the endpoint required for the selected placement workspace.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [view, role, page, appliedSearch, itemId])

  async function mutate(action: () => Promise<unknown>, success: string) {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await action()
      setNotice(success)
      await loadData()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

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
      await loadData()
      formElement.reset()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function saveCompany(form: FormData) {
    const payload = {
      name: form.get('name'),
      registrationNumber: form.get('registrationNumber') || null,
      industry: form.get('industry'),
      website: form.get('website') || null,
      location: form.get('location') || null,
      contactName: form.get('contactName') || null,
      contactEmail: form.get('contactEmail') || null,
      contactPhone: form.get('contactPhone') || null,
    }
    if (editingCompany) {
      await phase9Api.updateCompany(editingCompany.id, payload)
      setNotice('Company details updated.')
      setEditingCompany(null)
    } else {
      await phase9Api.createCompany(payload)
      setNotice('Company registered.')
    }
  }

  async function saveJob(form: FormData) {
    const payload = {
      companyId: Number(form.get('companyId')),
      academicYearId: Number(form.get('academicYearId')),
      jobTitle: form.get('jobTitle'),
      jobDescription: form.get('jobDescription'),
      jobType: form.get('jobType'),
      requiredSkills: form.get('requiredSkills') || null,
      eligibilityCriteria: form.get('eligibilityCriteria') || null,
      minCgpa: form.get('minCgpa') ? Number(form.get('minCgpa')) : null,
      maxActiveBacklogs: Number(form.get('maxActiveBacklogs')),
      salaryMinLpa: form.get('salaryMinLpa') ? Number(form.get('salaryMinLpa')) : null,
      salaryMaxLpa: form.get('salaryMaxLpa') ? Number(form.get('salaryMaxLpa')) : null,
      location: form.get('location') || null,
      applicationDeadline: new Date(String(form.get('applicationDeadline'))).toISOString(),
      status: form.get('status'),
      eligibleDepartmentIds: form.getAll('eligibleDepartmentIds').map(Number),
      eligibleProgramIds: form.getAll('eligibleProgramIds').map(Number),
    }
    if (editingJob) {
      await phase9Api.updateJob(editingJob.id, payload)
      setNotice('Job posting updated.')
      setEditingJob(null)
    } else {
      await phase9Api.createJob(payload)
      setNotice('Job posting created.')
    }
  }

  async function createDrive(form: FormData) {
    const opens = String(form.get('registrationOpensAt'))
    const closes = String(form.get('registrationClosesAt'))
    await phase9Api.createDrive({
      jobPostingId: Number(form.get('jobPostingId')),
      driveName: form.get('driveName'),
      driveDate: form.get('driveDate'),
      venue: form.get('venue') || null,
      mode: form.get('mode'),
      status: form.get('status'),
      registrationOpensAt: new Date(opens).toISOString(),
      registrationClosesAt: new Date(closes).toISOString(),
      selectionStages: String(form.get('selectionStages')).split(',').map((stage) => stage.trim()).filter(Boolean),
    })
    setNotice('Placement drive created.')
  }

  async function updateStatus(form: FormData, application: PlacementApplication) {
    const next = form.get('stage') as ApplicationStage
    await phase9Api.updateApplicationStatus(
      application.id,
      next,
      String(form.get('reason') || ''),
      String(form.get('selectionStage') || '') || undefined,
    )
    setNotice('Application status updated and recorded in its history.')
  }

  async function saveStudentProfile(form: FormData, profile: StudentEligibility) {
    await phase9Api.updateStudentEligibility(profile.studentId, {
      cumulativeGpa: form.get('cumulativeGpa') ? Number(form.get('cumulativeGpa')) : null,
      activeBacklogs: Number(form.get('activeBacklogs')),
    })
    setNotice(`Verified placement eligibility information for ${profile.studentName}.`)
    setEditingProfile(null)
  }

  async function saveResult(form: FormData) {
    const request = {
      applicationId: Number(form.get('applicationId')),
      placementDriveId: form.get('placementDriveId') ? Number(form.get('placementDriveId')) : null,
      offeredCtcLpa: Number(form.get('offeredCtcLpa')),
      offerStatus: form.get('offerStatus'),
      offerDate: form.get('offerDate'),
      joiningDate: form.get('joiningDate') || null,
    }
    const existing = results.find((result) => result.applicationId === request.applicationId)
    if (existing) await phase9Api.updateResult(request)
    else await phase9Api.saveResult(request)
    setNotice('Placement result saved.')
  }

  async function applyForJob(job: JobPosting) {
    setBusy(true)
    setError('')
    try {
      const response = await phase9Api.jobDrives(job.id)
      if (response.data.length > 1) {
        setSelectedJobId(job.id)
        setJobDrives(response.data)
        setSelectedDriveId('')
        return
      }
      await phase9Api.apply(job.id, response.data[0]?.id)
      setNotice('Your application has been submitted.')
      await loadData()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function confirmJobApplication() {
    if (selectedJobId === null || !selectedDriveId) return
    await mutate(
      () => phase9Api.apply(selectedJobId, Number(selectedDriveId)),
      'Your application has been submitted.',
    )
    setSelectedJobId(null)
    setJobDrives([])
  }

  async function showHistory(applicationId: number) {
    setError('')
    try {
      const response = await phase9Api.applicationHistory(applicationId)
      setHistory((previous) => ({ ...previous, [applicationId]: response.data }))
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    }
  }

  if (loading) {
    return <DashboardLayout role={role}><LoadingSpinner label="Loading placement workspace..." /></DashboardLayout>
  }

  const title: Record<PlacementView, string> = {
    dashboard: 'Placement Dashboard',
    analytics: 'Placement Analytics',
    companies: 'Company Management',
    'company-profile': 'Company Profile',
    jobs: 'Job Postings',
    'job-details': 'Job Details',
    drives: 'Placement Drives',
    'drive-details': 'Drive Details',
    opportunities: 'Student Job Opportunities',
    'my-applications': 'My Applications',
    applications: 'Application Management',
    eligibility: 'Student Eligibility',
    results: 'Placement Results',
  }

  return (
    <DashboardLayout role={role}>
      <div className="space-y-6">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <p className="text-sm font-medium text-brand-700">Phase 9 · Training & placement</p>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">{title[view]}</h1>
            <p className="mt-1 text-sm text-slate-500">
              {view === 'opportunities'
                ? 'Only verified, active opportunities matching your eligibility are listed.'
                : 'Placement records are loaded from the authenticated campus APIs.'}
            </p>
          </div>
          <Button variant="outline" leftIcon={<RefreshCw className="h-4 w-4" />} onClick={() => void loadData()}>
            Refresh
          </Button>
        </div>

        {error && <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        {notice && <div role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700">{notice}</div>}

        {(view === 'dashboard' || view === 'analytics') && analytics && <AnalyticsPanel data={analytics} />}

        {view === 'companies' && (
          <>
            <Card title={editingCompany ? 'Edit company' : 'Register a company'} subtitle="Company names and registration numbers are unique">
              {manager && <form key={editingCompany?.id ?? 'new-company'} className="grid gap-3 md:grid-cols-4" onSubmit={(event) => void submit(event, saveCompany)}>
                <input className={FIELD} name="name" placeholder="Company name" required maxLength={150} defaultValue={editingCompany?.name ?? ''} />
                <input className={FIELD} name="registrationNumber" placeholder="Registration number" maxLength={80} defaultValue={editingCompany?.registrationNumber ?? ''} />
                <input className={FIELD} name="industry" placeholder="Industry" required maxLength={100} defaultValue={editingCompany?.industry ?? ''} />
                <input className={FIELD} name="website" type="url" placeholder="https://company.example" maxLength={255} defaultValue={editingCompany?.website ?? ''} />
                <input className={FIELD} name="location" placeholder="Location" maxLength={150} defaultValue={editingCompany?.location ?? ''} />
                <input className={FIELD} name="contactName" placeholder="Contact name" maxLength={120} defaultValue={editingCompany?.contactName ?? ''} />
                <input className={FIELD} name="contactEmail" type="email" placeholder="Contact email" maxLength={150} defaultValue={editingCompany?.contactEmail ?? ''} />
                <input className={FIELD} name="contactPhone" placeholder="Contact phone" maxLength={30} defaultValue={editingCompany?.contactPhone ?? ''} />
                <div className="flex gap-2"><Button type="submit" isLoading={busy}>{editingCompany ? 'Save changes' : 'Register company'}</Button>
                  {editingCompany && <Button variant="outline" onClick={() => setEditingCompany(null)}>Cancel</Button>}</div>
              </form>}
            </Card>
            <Card title="Registered companies" subtitle="Search and manage company records">
              <SearchBar value={search} onChange={setSearch} onSearch={() => { setPage(0); setAppliedSearch(search) }} />
              {companies.length ? <div className="mt-4 overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Company</th><th>Industry / location</th><th>Website</th><th>Status</th><th>History</th><th>Actions</th></tr></thead>
                <tbody>{companies.map((item) => <tr key={item.id} className="border-t border-slate-100">
                  <td className="py-3 font-medium text-slate-900">{item.name}<p className="text-xs text-slate-500">{item.registrationNumber || 'Registration not provided'}</p></td>
                  <td>{item.industry}<p className="text-xs text-slate-500">{item.location}</p></td>
                  <td>{item.website ? <a className="text-brand-700 hover:underline" href={item.website} target="_blank" rel="noreferrer">Website</a> : '—'}</td>
                  <td><Badge tone={item.active ? 'success' : 'neutral'}>{item.active ? 'ACTIVE' : 'INACTIVE'}</Badge></td>
                  <td><Link className="text-xs text-brand-700 hover:underline" to={`/placement/companies/${item.id}`}>View profile</Link></td>
                  <td>{manager && <div className="flex gap-2">
                    <button className="text-xs text-brand-700 hover:underline" onClick={() => setEditingCompany(item)}>Edit</button>
                    <button className="text-xs text-brand-700 hover:underline" onClick={() => {
                      if (window.confirm(`${item.active ? 'Deactivate' : 'Activate'} ${item.name}?`)) {
                        void mutate(() => phase9Api.setCompanyActive(item.id, !item.active), 'Company status updated.')
                      }
                    }}>{item.active ? 'Deactivate' : 'Activate'}</button>
                  </div>}</td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No companies found" description="Register a company or change the search." />}
              <Phase8Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
            </Card>
          </>
        )}

        {view === 'company-profile' && company && (
          <>
            <Card title={company.company.name} subtitle={`${company.company.industry} · ${company.company.location || 'Location not set'}`}>
              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                <Metric label="Job postings" value={company.totalJobPostings} />
                <Metric label="Applications" value={company.totalApplications} />
                <Metric label="Students placed" value={company.totalStudentsPlaced} />
                <Metric label="Status" value={company.company.active ? 'Active' : 'Inactive'} />
              </div>
              <div className="mt-5 grid gap-2 text-sm sm:grid-cols-2">
                <p>Registration: {company.company.registrationNumber || 'Not provided'}</p>
                <p>Contact: {company.company.contactName || 'Not provided'}</p>
                <p>Email: {company.company.contactEmail || 'Not provided'}</p>
                <p>Phone: {company.company.contactPhone || 'Not provided'}</p>
                {company.company.website && <a className="text-brand-700 hover:underline" href={company.company.website} target="_blank" rel="noreferrer">{company.company.website}</a>}
              </div>
            </Card>
            <Card title="Placement history" subtitle="Most recent jobs and their application activity">
              {company.recentJobs.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Job</th><th>Type</th><th>Academic year</th><th>Applications</th><th>Status</th></tr></thead>
                <tbody>{company.recentJobs.map((job) => <tr key={job.id} className="border-t border-slate-100">
                  <td className="py-3">{job.jobTitle}</td><td>{job.jobType}</td><td>{job.academicYear}</td><td>{job.applicationCount}</td><td>{job.status}</td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No job history" description="Job postings for this company will appear here." />}
            </Card>
          </>
        )}

        {(view === 'jobs' || view === 'job-details') && (
          <>
            {manager && view === 'jobs' && lookups && <Card title={editingJob ? 'Edit job posting' : 'Create job posting'} subtitle="Job visibility and application eligibility are enforced by the backend">
              <form key={editingJob?.id ?? 'new-job'} className="grid gap-3 md:grid-cols-3" onSubmit={(event) => void submit(event, saveJob)}>
                <select className={FIELD} name="companyId" required defaultValue={editingJob?.companyId ?? ''}>
                  <option value="" disabled>Company</option>{lookups.companies.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
                </select>
                <select className={FIELD} name="academicYearId" required defaultValue={editingJob?.academicYearId ?? ''}>
                  <option value="" disabled>Academic year</option>{lookups.academicYears.map((year) => <option key={year.id} value={year.id}>{year.yearCode}</option>)}
                </select>
                <input className={FIELD} name="jobTitle" placeholder="Job title" required maxLength={150} defaultValue={editingJob?.jobTitle ?? ''} />
                <select className={FIELD} name="jobType" required defaultValue={editingJob?.jobType ?? 'FULL_TIME'}>
                  {['FULL_TIME', 'INTERNSHIP', 'APPRENTICESHIP', 'CONTRACT'].map((type) => <option key={type}>{type}</option>)}
                </select>
                <input className={FIELD} name="location" placeholder="Location" maxLength={150} defaultValue={editingJob?.location ?? ''} />
                <input className={FIELD} name="applicationDeadline" type="datetime-local" required defaultValue={editingJob?.applicationDeadline?.slice(0, 16) ?? ''} />
                <textarea className={`${FIELD} md:col-span-3`} name="jobDescription" placeholder="Job description" rows={3} required maxLength={12000} defaultValue={editingJob?.jobDescription ?? ''} />
                <input className={FIELD} name="requiredSkills" placeholder="Required skills (comma separated)" maxLength={4000} defaultValue={editingJob?.requiredSkills ?? ''} />
                <input className={FIELD} name="eligibilityCriteria" placeholder="Additional eligibility criteria" maxLength={4000} defaultValue={editingJob?.eligibilityCriteria ?? ''} />
                <select className={FIELD} name="status" defaultValue={editingJob?.status ?? 'DRAFT'}>
                  {['DRAFT', 'OPEN', 'CLOSED', 'CANCELLED'].map((status) => <option key={status}>{status}</option>)}
                </select>
                <label className="text-sm text-slate-600">Minimum CGPA
                  <input className={`${FIELD} mt-1`} name="minCgpa" type="number" min="0" max="10" step="0.01" defaultValue={editingJob?.minCgpa ?? ''} />
                </label>
                <label className="text-sm text-slate-600">Maximum active backlogs
                  <input className={`${FIELD} mt-1`} name="maxActiveBacklogs" type="number" min="0" required defaultValue={editingJob?.maxActiveBacklogs ?? 0} />
                </label>
                <label className="text-sm text-slate-600">Minimum package (LPA)
                  <input className={`${FIELD} mt-1`} name="salaryMinLpa" type="number" min="0" step="0.01" defaultValue={editingJob?.salaryMinLpa ?? ''} />
                </label>
                <label className="text-sm text-slate-600">Maximum package (LPA)
                  <input className={`${FIELD} mt-1`} name="salaryMaxLpa" type="number" min="0" step="0.01" defaultValue={editingJob?.salaryMaxLpa ?? ''} />
                </label>
                <label className="text-sm text-slate-600">Eligible departments (empty = all)
                  <select className={`${FIELD} mt-1 h-24`} name="eligibleDepartmentIds" multiple defaultValue={editingJob?.eligibleDepartmentIds.map(String) ?? []}>
                    {lookups.departments.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
                  </select>
                </label>
                <label className="text-sm text-slate-600">Eligible programs (empty = all)
                  <select className={`${FIELD} mt-1 h-24`} name="eligibleProgramIds" multiple defaultValue={editingJob?.eligibleProgramIds.map(String) ?? []}>
                    {lookups.programs.map((item) => <option key={item.id} value={item.id}>{item.name} · {item.departmentName}</option>)}
                  </select>
                </label>
                <div className="flex items-end gap-2"><Button type="submit" isLoading={busy}>{editingJob ? 'Save changes' : 'Create job'}</Button>
                  {editingJob && <Button variant="outline" onClick={() => setEditingJob(null)}>Cancel</Button>}</div>
              </form>
            </Card>}

            {view === 'jobs' && <Card title="Job postings" subtitle={`${jobs.length} records on this page`}>
              <SearchBar value={search} onChange={setSearch} onSearch={() => { setPage(0); setAppliedSearch(search) }} />
              {jobs.length ? <div className="mt-4 overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Role / company</th><th>Type</th><th>Eligibility</th><th>Package</th><th>Deadline</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>{jobs.map((job) => <tr key={job.id} className="border-t border-slate-100">
                  <td className="py-3 font-medium">{job.jobTitle}<p className="text-xs text-slate-500">{job.companyName} · {job.academicYear}</p></td>
                  <td>{job.jobType}</td><td>{job.eligibleDepartmentNames.length || job.eligibleProgramNames.length
                    ? [...job.eligibleDepartmentNames, ...job.eligibleProgramNames].join(', ') : 'All programs'}
                    <p className="text-xs text-slate-500">CGPA {job.minCgpa ?? '—'} · max backlogs {job.maxActiveBacklogs}</p></td>
                  <td>{job.salaryMinLpa ?? '—'} – {job.salaryMaxLpa ?? '—'} LPA</td><td>{new Date(job.applicationDeadline).toLocaleString()}</td>
                  <td><Badge tone={job.status === 'OPEN' ? 'success' : 'neutral'}>{job.status}</Badge></td>
                  <td>{manager && <div className="flex gap-2">
                    <button className="text-xs text-brand-700 hover:underline" onClick={() => setEditingJob(job)}>Edit</button>
                    <button className="text-xs text-brand-700 hover:underline" onClick={() => {
                      const status: JobStatus = job.status === 'OPEN' ? 'CLOSED' : 'OPEN'
                      if (window.confirm(`${status === 'CLOSED' ? 'Close' : 'Open'} ${job.jobTitle}?`)) {
                        void mutate(() => phase9Api.setJobStatus(job.id, status), `Job ${status.toLowerCase()}.`)
                      }
                    }}>{job.status === 'OPEN' ? 'Close' : 'Open'}</button>
                  </div>}</td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No job postings" description="Create a posting or adjust your search filters." />}
              <Phase8Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
            </Card>}

            {view === 'job-details' && (() => {
              const job = role === 'STUDENT' ? eligibleJobs[0]?.job : jobs[0]
              if (!job) return <EmptyState title="Job not found" description="This job is unavailable or outside your access scope." />
              return <Card title={job.jobTitle} subtitle={`${job.companyName} · ${job.companyIndustry} · ${job.jobType}`}>
                {role === 'STUDENT' && eligibleJobs[0] && (
                  <div className={`mb-4 rounded-lg border px-3 py-2 text-sm ${
                    eligibleJobs[0].eligible
                      ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                      : 'border-amber-200 bg-amber-50 text-amber-800'
                  }`}>
                    {eligibleJobs[0].eligible ? "Your verified profile meets this job's eligibility criteria."
                      : eligibleJobs[0].ineligibilityReasons.join(' ')}
                  </div>
                )}
                <p className="whitespace-pre-wrap text-sm text-slate-700">{job.jobDescription}</p>
                <div className="mt-4 grid gap-2 text-sm sm:grid-cols-2">
                  <p>Academic year: {job.academicYear}</p><p>Location: {job.location || 'Not specified'}</p>
                  <p>Minimum CGPA: {job.minCgpa ?? 'Not specified'}</p><p>Maximum active backlogs: {job.maxActiveBacklogs}</p>
                  <p>Required skills: {job.requiredSkills || 'Not specified'}</p><p>Package: {job.salaryMinLpa ?? '—'} – {job.salaryMaxLpa ?? '—'} LPA</p>
                  <p>Deadline: {new Date(job.applicationDeadline).toLocaleString()}</p>
                </div>
              </Card>
            })()}
          </>
        )}

        {view === 'drives' && (
          <>
            {manager && lookups && <Card title="Create placement drive" subtitle="Select an existing job, registration window, and ordered selection stages">
              <form className="grid gap-3 md:grid-cols-3" onSubmit={(event) => void submit(event, createDrive)}>
                <select className={FIELD} name="jobPostingId" required defaultValue=""><option value="" disabled>Open job posting</option>
                  {jobs.filter((job) => job.status === 'OPEN').map((job) => <option key={job.id} value={job.id}>{job.jobTitle} · {job.companyName}</option>)}
                </select>
                <input className={FIELD} name="driveName" placeholder="Drive name" required maxLength={150} />
                <input className={FIELD} name="driveDate" type="date" required />
                <input className={FIELD} name="registrationOpensAt" type="datetime-local" required />
                <input className={FIELD} name="registrationClosesAt" type="datetime-local" required />
                <input className={FIELD} name="venue" placeholder="Venue" maxLength={150} />
                <select className={FIELD} name="mode">{['ON_CAMPUS', 'VIRTUAL', 'POOL_CAMPUS'].map((mode) => <option key={mode}>{mode}</option>)}</select>
                <select className={FIELD} name="status">{['SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'].map((status) => <option key={status}>{status}</option>)}</select>
                <input className={FIELD} name="selectionStages" placeholder="Stages in order, comma separated" required maxLength={500} defaultValue="Assessment, Technical interview, HR interview" />
                <Button type="submit" isLoading={busy}>Create drive</Button>
              </form>
            </Card>}
            <Card title="Placement drives" subtitle="Registration dates, job association and participation totals">
              {drives.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Drive / company</th><th>Registration period</th><th>Date / mode</th><th>Applications</th><th>Status</th><th>Details</th></tr></thead>
                <tbody>{drives.map((item) => <tr key={item.id} className="border-t border-slate-100">
                  <td className="py-3">{item.driveName}<p className="text-xs text-slate-500">{item.jobTitle} · {item.companyName}</p></td>
                  <td>{item.registrationOpensAt ? new Date(item.registrationOpensAt).toLocaleString() : 'Not set'}<p className="text-xs text-slate-500">to {item.registrationClosesAt ? new Date(item.registrationClosesAt).toLocaleString() : 'Not set'}</p></td>
                  <td>{item.driveDate}<p className="text-xs text-slate-500">{item.mode} · {item.venue || 'No venue'}</p></td>
                  <td>{item.applicationCount}</td><td>
                    <Badge tone={item.status === 'SCHEDULED' ? 'success' : 'neutral'}>{item.status}</Badge>
                    {manager && item.status !== 'COMPLETED' && item.status !== 'CANCELLED' && (
                      <select className="ml-2 rounded border border-slate-300 px-2 py-1 text-xs" value=""
                        aria-label={`Update status for ${item.driveName}`}
                        onChange={(event) => {
                          const status = event.target.value as DriveStatus
                          if (status && window.confirm(`Set ${item.driveName} to ${status}?`)) {
                            void mutate(() => phase9Api.setDriveStatus(item.id, status), 'Drive status updated.')
                          }
                        }}>
                        <option value="">Update</option>
                        {(item.status === 'SCHEDULED' ? ['IN_PROGRESS', 'CANCELLED'] : ['COMPLETED', 'CANCELLED'])
                          .map((status) => <option key={status} value={status}>{status}</option>)}
                      </select>
                    )}
                  </td>
                  <td><Link className="text-xs text-brand-700 hover:underline" to={`/placement/drives/${item.id}`}>Open details</Link></td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No placement drives" description="Create a drive linked to an open job posting." />}
              <Phase8Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
            </Card>
          </>
        )}

        {view === 'drive-details' && drive && (
          <>
            <Card title={drive.driveName} subtitle={`${drive.jobTitle} · ${drive.companyName} · ${drive.driveDate}`}>
              <div className="grid gap-3 md:grid-cols-3">
                <Metric label="Applications" value={drive.applicationCount} />
                <Metric label="Registration closes" value={drive.registrationClosesAt ? new Date(drive.registrationClosesAt).toLocaleString() : 'Not set'} />
                <Metric label="Status" value={drive.status} />
              </div>
              <div className="mt-4 flex flex-wrap gap-2">{drive.selectionStages.map((stage, index) => <Badge key={stage} tone="brand">{index + 1}. {stage}</Badge>)}</div>
            </Card>
            <Card title="Eligible students" subtitle="Only students meeting verified academic criteria are listed">
              {eligibilityProfiles.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Student</th><th>Verified GPA</th><th>Backlogs</th></tr></thead>
                <tbody>{eligibilityProfiles.map((student) => <tr key={student.studentId} className="border-t border-slate-100">
                  <td className="py-3">{student.studentName}<p className="text-xs text-slate-500">{student.enrollmentNumber}</p></td>
                  <td>{student.cumulativeGpa ?? 'Not required'}</td><td>{student.activeBacklogs ?? '—'}</td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No eligible students" description="No active student currently meets the verified job criteria." />}
            </Card>
          </>
        )}

        {view === 'opportunities' && (
          <Card title="Eligible job opportunities" subtitle="Only active jobs for which your verified profile meets current criteria">
            {eligibleJobs.length ? <div className="grid gap-4 lg:grid-cols-2">{eligibleJobs.map(({ job }) => (
              <article key={job.id} className="rounded-xl border border-slate-200 p-4">
                <div className="flex items-start justify-between gap-3">
                  <div><h2 className="font-semibold text-slate-900">{job.jobTitle}</h2><p className="text-sm text-slate-500">{job.companyName} · {job.companyIndustry}</p></div>
                  <Badge tone="success">{job.jobType}</Badge>
                </div>
                <p className="mt-3 line-clamp-3 text-sm text-slate-600">{job.jobDescription}</p>
                <div className="mt-3 grid grid-cols-2 gap-2 text-xs text-slate-500">
                  <span>{job.location || 'Location not specified'}</span><span>{job.salaryMinLpa ?? '—'}–{job.salaryMaxLpa ?? '—'} LPA</span>
                  <span>Minimum CGPA: {job.minCgpa ?? 'Not specified'}</span><span>Deadline: {new Date(job.applicationDeadline).toLocaleDateString()}</span>
                </div>
                <Link className="mt-3 inline-block text-xs font-medium text-brand-700 hover:underline"
                  to={`/placement/jobs/${job.id}`}>Details & eligibility</Link>
                {selectedJobId === job.id && jobDrives.length > 1 && <div className="mt-3 flex gap-2">
                  <select className={FIELD} value={selectedDriveId} onChange={(event) => setSelectedDriveId(event.target.value)}>
                    <option value="">Select a drive</option>{jobDrives.map((item) => <option key={item.id} value={item.id}>{item.driveName} · {item.driveDate}</option>)}
                  </select>
                  <Button disabled={!selectedDriveId} isLoading={busy} onClick={() => void confirmJobApplication()}>Confirm</Button>
                </div>}
                <Button className="mt-4" isLoading={busy} onClick={() => void applyForJob(job)}>Apply</Button>
              </article>
            ))}</div> : <EmptyState title="No eligible opportunities" description="There are no active openings matching your verified academic profile right now." />}
            <Phase8Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
          </Card>
        )}

        {(view === 'my-applications' || view === 'applications') && (
          <Card title={view === 'my-applications' ? 'My applications' : 'Applications'} subtitle={view === 'my-applications' ? 'Your own placement application history' : 'Department-scoped read access; status decisions are restricted to placement managers'}>
            {applications.length ? <div className="space-y-3">{applications.map((application) => (
              <div key={application.id} className="rounded-lg border border-slate-200 p-4">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div><h2 className="font-semibold text-slate-900">{application.jobTitle}</h2>
                    <p className="text-sm text-slate-500">{application.companyName} · {application.studentName} · {application.enrollmentNumber}</p>
                    <p className="text-xs text-slate-500">{application.departmentName} · Applied {new Date(application.appliedAt).toLocaleString()}</p>
                  </div>
                  <Badge tone={application.stage === 'SELECTED' ? 'success' : application.stage === 'REJECTED' ? 'warning' : 'neutral'}>{application.stage}</Badge>
                </div>
                {application.currentSelectionStage && <p className="mt-2 text-xs text-slate-500">Current interview: {application.currentSelectionStage}</p>}
                <div className="mt-3 flex flex-wrap gap-3">
                  <button className="text-xs text-brand-700 hover:underline" onClick={() => void showHistory(application.id)}>View change history</button>
                  {view === 'my-applications' && application.stage === 'APPLIED' && <button className="text-xs text-red-700 hover:underline" onClick={() => {
                    if (window.confirm('Withdraw this application?')) void mutate(
                      () => phase9Api.updateApplicationStatus(application.id, 'WITHDRAWN', 'Withdrawn by applicant.'),
                      'Application withdrawn.',
                    )
                  }}>Withdraw</button>}
                </div>
                {history[application.id] && <ol className="mt-3 space-y-1 border-l border-slate-200 pl-3 text-xs text-slate-600">
                  {history[application.id].map((entry) => <li key={entry.id}>
                    {entry.previousStage || 'New'} → {entry.newStage}{entry.selectionStage ? ` · ${entry.selectionStage}` : ''}
                    {' · '}{entry.modifiedByName} · {new Date(entry.modifiedAt).toLocaleString()}
                    {entry.reason && <span> · {entry.reason}</span>}
                  </li>)}
                </ol>}
                {manager && view === 'applications' && application.stage !== 'SELECTED' && application.stage !== 'REJECTED' && (
                  <form className="mt-3 grid gap-2 md:grid-cols-[0.8fr_1fr_1fr_auto]" onSubmit={(event) => {
                    event.preventDefault()
                    void submit(event, (form) => updateStatus(form, application))
                  }}>
                    <select className={FIELD} name="stage" defaultValue={application.stage}>
                      {(application.stage === 'APPLIED' ? ['SHORTLISTED', 'REJECTED']
                        : application.stage === 'SHORTLISTED' ? ['INTERVIEW', 'REJECTED']
                          : ['INTERVIEW', 'SELECTED', 'REJECTED']).map((stage) => <option key={stage}>{stage}</option>)}
                    </select>
                    <select className={FIELD} name="selectionStage" defaultValue={application.currentSelectionStage ?? ''}>
                      <option value="">Interview stage (when interviewing)</option>
                      {(drives.find((item) => item.id === application.placementDriveId)?.selectionStages ?? [])
                        .map((stage) => <option key={stage}>{stage}</option>)}
                    </select>
                    <input className={FIELD} name="reason" placeholder="Decision note (optional)" maxLength={255} />
                    <Button type="submit" size="sm" isLoading={busy}>Update status</Button>
                  </form>
                )}
              </div>
            ))}</div> : <EmptyState title="No applications" description="Applications will appear here when students apply to eligible jobs." />}
            <Phase8Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
          </Card>
        )}

        {view === 'eligibility' && manager && (
          <Card title="Verified student eligibility" subtitle="Only placement managers can update the official GPA and backlog values used for job screening">
            <SearchBar value={search} onChange={setSearch} onSearch={() => { setPage(0); setAppliedSearch(search) }} />
            {eligibilityProfiles.length ? <div className="mt-4 overflow-x-auto"><table className="w-full text-left text-sm">
              <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Student</th><th>Verified CGPA</th><th>Active backlogs</th><th>Verification</th><th>Action</th></tr></thead>
              <tbody>{eligibilityProfiles.map((profile) => <tr key={profile.studentId} className="border-t border-slate-100">
                <td className="py-3">{profile.studentName}<p className="text-xs text-slate-500">{profile.enrollmentNumber}</p></td>
                <td>{profile.cumulativeGpa ?? 'Not recorded'}</td><td>{profile.activeBacklogs ?? 'Not recorded'}</td>
                <td>{profile.verifiedAt ? new Date(profile.verifiedAt).toLocaleDateString() : 'Not verified'}</td>
                <td><Button size="sm" variant="outline" onClick={() => setEditingProfile(profile)}>Verify/update</Button></td>
              </tr>)}</tbody>
            </table></div> : <EmptyState title="No students found" description="Adjust the search to find a student." />}
            <Phase8Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
            {editingProfile && <div className="mt-5 rounded-lg border border-brand-200 bg-brand-50/40 p-4">
              <h3 className="font-semibold text-slate-900">Eligibility metrics · {editingProfile.studentName}</h3>
              <p className="mb-3 text-xs text-slate-600">Enter institution-verified values. This change is attributed to your authenticated account.</p>
              <form className="grid gap-3 sm:grid-cols-3" onSubmit={(event) => {
                event.preventDefault()
                void submit(event, (form) => saveStudentProfile(form, editingProfile))
              }}>
                <label className="text-sm">Cumulative GPA (0–10)
                  <input className={`${FIELD} mt-1`} name="cumulativeGpa" type="number" min="0" max="10" step="0.01" defaultValue={editingProfile.cumulativeGpa ?? ''} />
                </label>
                <label className="text-sm">Active backlogs
                  <input className={`${FIELD} mt-1`} name="activeBacklogs" type="number" min="0" required defaultValue={editingProfile.activeBacklogs ?? 0} />
                </label>
                <div className="flex items-end gap-2"><Button type="submit" isLoading={busy}>Save verified values</Button>
                  <Button variant="outline" onClick={() => setEditingProfile(null)}>Cancel</Button></div>
              </form>
            </div>}
          </Card>
        )}

        {view === 'results' && (
          <>
            {manager && <Card title="Record placement result" subtitle="Only selected applications can receive an offer result">
              <form className="grid gap-3 md:grid-cols-3" onSubmit={(event) => void submit(event, saveResult)}>
                <select className={FIELD} name="applicationId" required defaultValue="">
                  <option value="" disabled>Selected application</option>{applications.filter((application) => application.stage === 'SELECTED').map((application) => (
                    <option key={application.id} value={application.id}>{application.studentName} · {application.jobTitle} · {application.companyName}</option>
                  ))}
                </select>
                <input className={FIELD} name="offeredCtcLpa" type="number" min="0" step="0.01" placeholder="Offer package (LPA)" required />
                <select className={FIELD} name="offerStatus">{['OFFERED', 'ACCEPTED', 'DECLINED', 'REVOKED'].map((status) => <option key={status}>{status}</option>)}</select>
                <input className={FIELD} name="offerDate" type="date" required />
                <input className={FIELD} name="joiningDate" type="date" />
                <Button type="submit" isLoading={busy}>Save result</Button>
              </form>
            </Card>}
            <Card title="Placement results" subtitle="Offer and package records visible only within your authorized scope">
              {results.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Student</th><th>Employer / role</th><th>Department</th><th>Package (LPA)</th><th>Offer status</th><th>Dates</th></tr></thead>
                <tbody>{results.map((result) => <tr key={result.id} className="border-t border-slate-100">
                  <td className="py-3">{result.studentName}<p className="text-xs text-slate-500">{result.enrollmentNumber}</p></td>
                  <td>{result.companyName}<p className="text-xs text-slate-500">{result.jobTitle}</p></td>
                  <td>{result.departmentName}</td><td>{result.offeredCtcLpa.toFixed(2)}</td>
                  <td><Badge tone={result.offerStatus === 'ACCEPTED' ? 'success' : 'neutral'}>{result.offerStatus}</Badge></td>
                  <td>{result.offerDate}<p className="text-xs text-slate-500">{result.joiningDate || 'Joining date pending'}</p></td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No placement results" description="Recorded offers and outcomes will appear here." />}
              <Phase8Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
            </Card>
          </>
        )}
      </div>
    </DashboardLayout>
  )
}

function AnalyticsPanel({ data }: { data: PlacementAnalytics }) {
  return (
    <div className="space-y-5">
      <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        <MetricCard icon={<Building2 className="h-4 w-4" />} label="Registered companies" value={data.registeredCompanies} />
        <MetricCard icon={<BriefcaseBusiness className="h-4 w-4" />} label="Active job postings" value={data.activeJobPostings} />
        <MetricCard icon={<Users className="h-4 w-4" />} label="Applications" value={data.totalApplications} />
        <MetricCard icon={<ChartNoAxesCombined className="h-4 w-4" />} label="Students placed" value={data.studentsPlaced} />
      </div>
      <div className="grid gap-5 lg:grid-cols-2">
        <Card title="Placement rate" subtitle={data.placementPercentageDefinition}>
          <div className="flex items-end gap-3"><strong className="text-4xl text-slate-900">{data.placementPercentage.toFixed(2)}%</strong>
            <span className="pb-1 text-sm text-slate-500">{data.studentsPlaced} / {data.activeStudentDenominator} active students</span></div>
          <div className="mt-4 h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.departmentPlacements}>
                <CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="departmentName" tick={{ fontSize: 10 }} />
                <YAxis /><Tooltip /><Bar dataKey="placedStudents" fill="#2563eb" name="Placed" />
                <Bar dataKey="activeStudents" fill="#94a3b8" name="Active students" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>
        <Card title="Package statistics" subtitle="Only offers recorded as offered or accepted are included">
          <div className="grid grid-cols-2 gap-3">
            <Metric label="Average package" value={`${data.averagePackageLpa.toFixed(2)} LPA`} />
            <Metric label="Maximum package" value={`${data.maximumPackageLpa.toFixed(2)} LPA`} />
          </div>
          <div className="mt-4 h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.companySelections}>
                <CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="companyName" tick={{ fontSize: 10 }} />
                <YAxis /><Tooltip /><Bar dataKey="selected" fill="#0f766e" name="Selections" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>
      </div>
      <Card title="Drive performance" subtitle="Applications compared with selected candidates">
        {data.drivePerformance.length ? <div className="h-64">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data.drivePerformance}>
              <CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="driveName" tick={{ fontSize: 10 }} />
              <YAxis /><Tooltip /><Bar dataKey="applications" fill="#94a3b8" name="Applications" />
              <Bar dataKey="selected" fill="#2563eb" name="Selected" />
            </BarChart>
          </ResponsiveContainer>
        </div> : <EmptyState title="No drive data" description="Drive performance appears after real applications are recorded." />}
      </Card>
    </div>
  )
}

function MetricCard({ icon, label, value }: { icon: ReactNode; label: string; value: ReactNode }) {
  return <Card><div className="flex items-center justify-between text-brand-700"><span className="text-xs text-slate-500">{label}</span>{icon}</div>
    <p className="mt-2 text-2xl font-bold text-slate-900">{value}</p></Card>
}

function Metric({ label, value }: { label: string; value: ReactNode }) {
  return <div className="rounded-lg border border-slate-100 bg-slate-50 p-3">
    <p className="text-xs text-slate-500">{label}</p><p className="mt-1 font-semibold text-slate-900">{value}</p>
  </div>
}

function SearchBar({
  value, onChange, onSearch,
}: { value: string; onChange: (value: string) => void; onSearch: () => void }) {
  return <form className="flex gap-2" onSubmit={(event) => { event.preventDefault(); onSearch() }}>
    <input className={FIELD} value={value} onChange={(event) => onChange(event.target.value)} placeholder="Search..." />
    <Button type="submit" leftIcon={<Search className="h-4 w-4" />}>Search</Button>
  </form>
}
