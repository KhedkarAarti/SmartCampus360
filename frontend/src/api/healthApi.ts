import { axiosClient } from '@/api/axiosClient'
import type { ActuatorHealthResponse } from '@/types/common'

export async function fetchBackendHealth(): Promise<ActuatorHealthResponse> {
  const response = await axiosClient.get<ActuatorHealthResponse>('/actuator/health')
  return response.data
}
