import { axiosClient } from '@/api/axiosClient'
import type { RiskAssessment, RiskDashboard, RiskModel } from '@/types/phase10'

export const phase10Api = {
  dashboard: (semesterId?: number) =>
    axiosClient.get<RiskDashboard>('/api/analytics/risk', {
      params: { semesterId },
    }),
  assessments: (semesterId?: number, riskLevel?: string) =>
    axiosClient.get<RiskAssessment[]>('/api/analytics/risk-assessments', {
      params: { semesterId, riskLevel },
    }),
  studentAssessments: (studentId: number) =>
    axiosClient.get<RiskAssessment[]>(`/api/analytics/students/${studentId}/risk-assessments`),
  studentRisk: (studentId: number, semesterId?: number) =>
    axiosClient.get<RiskAssessment>(`/api/analytics/students/${studentId}/risk`, {
      params: { semesterId },
    }),
  generate: (studentId: number, semesterId: number) =>
    axiosClient.post<RiskAssessment>('/api/analytics/risk-assessments/generate', null, {
      params: { studentId, semesterId },
    }),
  models: () => axiosClient.get<RiskModel[]>('/api/analytics/models'),
}
