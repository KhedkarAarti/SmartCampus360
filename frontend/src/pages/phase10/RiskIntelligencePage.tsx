import { useEffect, useState } from 'react'
import { RefreshCw, Sparkles } from 'lucide-react'
import { normalizeApiError } from '@/api/axiosClient'
import { phase10Api } from '@/api/phase10Api'
import { useAuth } from '@/auth/useAuth'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import type { RiskDashboard } from '@/types/phase10'

export function RiskIntelligencePage() {
  const { user } = useAuth()
  const [dashboard, setDashboard] = useState<RiskDashboard | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    let active = true
    phase10Api.dashboard()
      .then((response) => {
        if (active) {
          setDashboard(response.data)
          setError('')
        }
      })
      .catch((requestError: unknown) => {
        if (active) setError(normalizeApiError(requestError).message)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [refreshKey])

  function refresh() {
    setLoading(true)
    setError('')
    setRefreshKey((key) => key + 1)
  }

  if (loading) {
    return (
      <DashboardLayout role={user!.role}>
        <LoadingSpinner label="Loading AI/ML risk intelligence..." />
      </DashboardLayout>
    )
  }

  return (
    <DashboardLayout role={user!.role}>
      <div className="space-y-6">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <p className="text-sm font-medium text-brand-700">Phase 10 · Risk intelligence</p>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">Student risk insights</h1>
            <p className="mt-1 text-sm text-slate-500">
              Explainable rule-based screening using attendance and published examination results.
            </p>
          </div>
          <Button variant="outline" leftIcon={<RefreshCw className="h-4 w-4" />} onClick={refresh}>
            Refresh
          </Button>
        </div>

        {error && (
          <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
            {error}
          </div>
        )}

        {dashboard && (
          <>
            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
              {[
                ['Assessments', dashboard.totalAssessments, 'neutral'],
                ['High risk', dashboard.highRiskCount, 'danger'],
                ['Medium risk', dashboard.mediumRiskCount, 'warning'],
                ['Low risk', dashboard.lowRiskCount, 'success'],
              ].map(([label, value, tone]) => (
                <Card key={String(label)} className="p-5">
                  <p className="text-sm text-slate-500">{label}</p>
                  <p className="mt-2 text-2xl font-bold text-slate-900">{value}</p>
                  <Badge tone={tone as 'neutral' | 'danger' | 'warning' | 'success'} className="mt-3">
                    {String(label).toUpperCase()}
                  </Badge>
                </Card>
              ))}
            </div>

            <Card title="Risk assessments" subtitle="Latest explainable student risk records">
              {dashboard.assessments.length === 0 ? (
                <div className="rounded-lg border border-dashed border-slate-300 py-10 text-center">
                  <Sparkles className="mx-auto h-7 w-7 text-slate-400" />
                  <p className="mt-2 text-sm text-slate-500">No risk assessments have been generated yet.</p>
                </div>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-sm">
                    <thead className="text-xs uppercase text-slate-500">
                      <tr>
                        <th className="py-2">Student</th>
                        <th>Risk</th>
                        <th>Attendance</th>
                        <th>Academic</th>
                        <th>Cluster</th>
                        <th>Explanation</th>
                      </tr>
                    </thead>
                    <tbody>
                      {dashboard.assessments.map((item) => (
                        <tr key={item.id} className="border-t border-slate-100">
                          <td className="py-3 pr-4 font-medium text-slate-900">
                            {item.studentName}
                            <p className="text-xs text-slate-500">{item.enrollmentNumber}</p>
                          </td>
                          <td className="pr-4">
                            <Badge tone={item.riskLevel === 'HIGH' ? 'danger' : item.riskLevel === 'MEDIUM' ? 'warning' : 'success'}>
                              {item.riskLevel}
                            </Badge>
                          </td>
                          <td className="pr-4">{item.attendancePercentage}%</td>
                          <td className="pr-4">{item.academicPercentage}%</td>
                          <td className="pr-4">{item.clusterLabel}</td>
                          <td className="max-w-md py-3 text-slate-600">{item.explanationSummary}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>
          </>
        )}
      </div>
    </DashboardLayout>
  )
}
