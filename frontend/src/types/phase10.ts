export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH'

export interface RiskAssessment {
  id: number
  studentId: number
  studentName: string
  enrollmentNumber: string
  semesterId: number
  semesterNumber: number
  riskLevel: RiskLevel
  attendanceRiskFlag: boolean
  academicRiskFlag: boolean
  clusterLabel: string
  explanationSummary: string
  attendancePercentage: number
  academicPercentage: number
  predictedScore: number
  confidence: number | null
  assessedAt: string
}

export interface RiskModel {
  id: number
  modelName: string
  modelVersion: string
  algorithm: string
  targetDomain: string
  active: boolean
  trainedAt: string
}

export interface RiskDashboard {
  totalAssessments: number
  highRiskCount: number
  mediumRiskCount: number
  lowRiskCount: number
  assessments: RiskAssessment[]
}
