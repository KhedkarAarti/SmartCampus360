import { axiosClient } from '@/api/axiosClient'
import type { PagedResponse } from '@/types/phase6'
import type { SuperAdminUser } from '@/types/superAdmin'

type UserQuery = {
  search?: string
  role?: string
  enabled?: boolean
  page: number
  size: number
  sortBy: string
  sortDir: string
}

export const superAdminApi = {
  users: (params: UserQuery) =>
    axiosClient.get<PagedResponse<SuperAdminUser>>('/api/super-admin/users', { params }),
  setUserEnabled: (id: number, enabled: boolean) =>
    axiosClient.patch<SuperAdminUser>(`/api/super-admin/users/${id}/enabled`, null, {
      params: { enabled },
    }),
}
