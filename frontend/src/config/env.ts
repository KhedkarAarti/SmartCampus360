export const ENV = {
  APP_NAME: 'Smart Campus 360',
  APP_TAGLINE: 'AI-Powered Campus Management & Intelligence',
  API_BASE_URL:
    (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/+$/, '') ||
    'http://localhost:8080',
  TOKEN_STORAGE_KEY: 'sc360_access_token',
} as const
