import { axiosClient } from '@/api/axiosClient'
import type { AuthUser, LoginRequest, LoginResponse } from '@/types/auth'

export const authApi = {
  async login(payload: LoginRequest): Promise<LoginResponse> {
    const response = await axiosClient.post<LoginResponse>('/api/auth/login', {
      email: payload.email.trim(),
      password: payload.password,
      role: payload.role,
    })
    return response.data
  },

  async logout(): Promise<void> {
    await axiosClient.post('/api/auth/logout')
  },

  async getCurrentUser(): Promise<AuthUser> {
    const response = await axiosClient.get<AuthUser>('/api/auth/me')
    return response.data
  },
}
