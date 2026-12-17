import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { tokenStorage } from '@/auth/tokenStorage'
import { ENV } from '@/config/env'
import type { ApiError } from '@/types/common'

type UnauthorizedHandler = () => void
let unauthorizedHandler: UnauthorizedHandler | null = null

export function registerUnauthorizedHandler(handler: UnauthorizedHandler | null): void {
  unauthorizedHandler = handler
}

export const axiosClient = axios.create({
  baseURL: ENV.API_BASE_URL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
})

axiosClient.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const token = tokenStorage.getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error: AxiosError) => Promise.reject(error),
)

axiosClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError) => {
    const status = error.response?.status
    const requestUrl = error.config?.url ?? ''
    const isAuthLoginCall = requestUrl.includes('/api/auth/login')

    if (status === 401 && !isAuthLoginCall && unauthorizedHandler) {
      unauthorizedHandler()
    }
    return Promise.reject(error)
  },
)

export function normalizeApiError(error: unknown): ApiError {
  if (axios.isAxiosError(error)) {
    const status = error.response?.status ?? 0
    const requestUrl = error.config?.url ?? ''
    const data = error.response?.data as Partial<ApiError> | undefined

    let message = data?.message
    if (!message) {
      if (status === 0) {
        message =
          'Cannot reach the backend server at ' +
          ENV.API_BASE_URL +
          '. Ensure the Spring Boot backend is running and CORS/authentication APIs are enabled.'
      } else if (status === 404 && requestUrl.includes('/api/auth')) {
        message =
          'Authentication API is not available yet. Backend JWT authentication endpoints will be implemented in Phase 4.'
      } else if (status === 401 && requestUrl.includes('/api/auth/login')) {
        message =
          'Authentication rejected or backend authentication is not configured yet (Phase 4).'
      } else {
        message = error.message || 'An unexpected request error occurred.'
      }
    }

    return {
      status,
      message,
      path: data?.path,
      timestamp: data?.timestamp,
      fieldErrors: data?.fieldErrors,
    }
  }

  return {
    status: 0,
    message: error instanceof Error ? error.message : 'An unexpected error occurred.',
  }
}
