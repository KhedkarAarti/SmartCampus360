import type { UserRole } from '@/types/auth'

export interface SuperAdminUser {
  id: number
  fullName: string
  email: string
  role: UserRole
  enabled: boolean
  accountNonLocked: boolean
  createdAt: string
}
