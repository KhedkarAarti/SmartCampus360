import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { authApi } from '@/api/authApi'
import { registerUnauthorizedHandler } from '@/api/axiosClient'
import { AuthContext } from '@/auth/authContextInstance'
import { tokenStorage } from '@/auth/tokenStorage'
import type { AuthStatus, AuthUser, LoginRequest } from '@/types/auth'

export interface AuthProviderProps {
  children: ReactNode
}

export function AuthProvider({ children }: AuthProviderProps) {
  const [user, setUser] = useState<AuthUser | null>(null)
  const [token, setToken] = useState<string | null>(() => tokenStorage.getToken())
  const [status, setStatus] = useState<AuthStatus>(() =>
    tokenStorage.hasToken() ? 'checking' : 'unauthenticated',
  )
  const [isSubmitting, setIsSubmitting] = useState(false)

  const clearSession = useCallback(() => {
    tokenStorage.clearToken()
    setToken(null)
    setUser(null)
    setStatus('unauthenticated')
  }, [])

  useEffect(() => {
    registerUnauthorizedHandler(clearSession)
    return () => registerUnauthorizedHandler(null)
  }, [clearSession])

  useEffect(() => {
    let active = true
    const storedToken = tokenStorage.getToken()

    if (!storedToken) {
      return
    }

    authApi
      .getCurrentUser()
      .then((currentUser) => {
        if (!active) return
        setUser(currentUser)
        setToken(storedToken)
        setStatus('authenticated')
      })
      .catch(() => {
        if (!active) return
        clearSession()
      })

    return () => {
      active = false
    }
  }, [clearSession])

  const login = useCallback(async (payload: LoginRequest): Promise<AuthUser> => {
    setIsSubmitting(true)
    try {
      const response = await authApi.login(payload)
      tokenStorage.setToken(response.accessToken, Boolean(payload.rememberMe))
      setToken(response.accessToken)
      setUser(response.user)
      setStatus('authenticated')
      return response.user
    } catch (error) {
      tokenStorage.clearToken()
      setToken(null)
      setUser(null)
      setStatus('unauthenticated')
      throw error
    } finally {
      setIsSubmitting(false)
    }
  }, [])

  const logout = useCallback(async () => {
    try {
      if (tokenStorage.hasToken()) {
        await authApi.logout()
      }
    } catch {
      // Backend logout endpoint may not exist yet or token may already be expired.
    } finally {
      clearSession()
    }
  }, [clearSession])

  const value = useMemo(
    () => ({
      user,
      token,
      status,
      isAuthenticated: status === 'authenticated' && user !== null,
      isSubmitting,
      login,
      logout,
      clearSession,
    }),
    [user, token, status, isSubmitting, login, logout, clearSession],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
