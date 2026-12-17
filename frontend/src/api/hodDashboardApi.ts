import { axiosClient } from '@/api/axiosClient'
import type { HodDashboardResponse } from '@/types/hodDashboard'

export const hodDashboardApi = {
  dashboard: () => axiosClient.get<HodDashboardResponse>('/api/dashboard/hod'),
}
