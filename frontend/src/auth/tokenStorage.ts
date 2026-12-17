import { ENV } from '@/config/env'

export const tokenStorage = {
  getToken(): string | null {
    return (
      localStorage.getItem(ENV.TOKEN_STORAGE_KEY) ??
      sessionStorage.getItem(ENV.TOKEN_STORAGE_KEY)
    )
  },

  setToken(token: string, rememberMe: boolean): void {
    if (rememberMe) {
      localStorage.setItem(ENV.TOKEN_STORAGE_KEY, token)
      sessionStorage.removeItem(ENV.TOKEN_STORAGE_KEY)
    } else {
      sessionStorage.setItem(ENV.TOKEN_STORAGE_KEY, token)
      localStorage.removeItem(ENV.TOKEN_STORAGE_KEY)
    }
  },

  clearToken(): void {
    localStorage.removeItem(ENV.TOKEN_STORAGE_KEY)
    sessionStorage.removeItem(ENV.TOKEN_STORAGE_KEY)
  },

  hasToken(): boolean {
    return Boolean(this.getToken())
  },
}
