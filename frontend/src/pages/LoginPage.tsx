import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import {
  AlertCircle,
  BrainCircuit,
  CalendarCheck,
  Eye,
  EyeOff,
  GraduationCap,
  Lock,
  Mail,
  ShieldCheck,
  Sparkles,
} from 'lucide-react'
import { normalizeApiError } from '@/api/axiosClient'
import { useAuth } from '@/auth/useAuth'
import { Button } from '@/components/ui/Button'
import { ENV } from '@/config/env'
import { ROLE_DASHBOARD_PATHS, USER_ROLES, type UserRole } from '@/types/auth'

interface LoginFormErrors {
  role?: string
  email?: string
  password?: string
}

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const LOGIN_ROLE_LABELS: Record<UserRole, string> = {
  SUPER_ADMIN: 'Super Admin',
  COLLEGE_ADMIN: 'College Admin',
  HOD: 'HOD',
  FACULTY: 'Faculty',
  STUDENT: 'Student',
  LIBRARIAN: 'Librarian',
  ACCOUNTANT: 'Accountant',
  PLACEMENT_OFFICER: 'Placement Officer',
}

function isUserRole(value: string): value is UserRole {
  return USER_ROLES.some((role) => role === value)
}

const CAMPUS_PILLARS = [
  {
    icon: CalendarCheck,
    title: 'Academic & Attendance Operations',
    description: 'Dynamic QR attendance, smart timetables, exams, library, fees, and placements.',
  },
  {
    icon: ShieldCheck,
    title: 'Role-Based Access Control',
    description: 'Dedicated workspaces for Admins, HODs, Faculty, Students, and Staff.',
  },
  {
    icon: BrainCircuit,
    title: 'Explainable AI/ML Analytics',
    description: 'Performance prediction, risk classification, and student clustering.',
  },
  {
    icon: Sparkles,
    title: 'Generative AI Campus Assistant',
    description: 'Policy & FAQ answers powered by Retrieval-Augmented Generation.',
  },
] as const

export function LoginPage() {
  const navigate = useNavigate()
  const { isAuthenticated, user, login, isSubmitting } = useAuth()

  const [selectedRole, setSelectedRole] = useState<UserRole | ''>('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [rememberMe, setRememberMe] = useState(true)
  const [showPassword, setShowPassword] = useState(false)
  const [fieldErrors, setFieldErrors] = useState<LoginFormErrors>({})
  const [submitError, setSubmitError] = useState<string | null>(null)

  if (isAuthenticated && user) {
    return <Navigate to={ROLE_DASHBOARD_PATHS[user.role]} replace />
  }

  function validate(): LoginFormErrors {
    const errors: LoginFormErrors = {}
    const trimmedEmail = email.trim()

    if (!selectedRole) {
      errors.role = 'Please select your campus role.'
    }

    if (!trimmedEmail) {
      errors.email = 'Institutional email is required.'
    } else if (trimmedEmail.length > 150) {
      errors.email = 'Email must not exceed 150 characters.'
    } else if (!EMAIL_PATTERN.test(trimmedEmail)) {
      errors.email = 'Please enter a valid email address.'
    }

    if (!password) {
      errors.password = 'Password is required.'
    } else if (password.length < 6) {
      errors.password = 'Password must be at least 6 characters.'
    } else if (password.length > 128) {
      errors.password = 'Password must not exceed 128 characters.'
    }

    return errors
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSubmitError(null)

    const errors = validate()
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0) {
      return
    }
    if (!selectedRole) return

    try {
      const authenticatedUser = await login({
        email: email.trim(),
        password,
        role: selectedRole,
        rememberMe,
      })
      navigate(ROLE_DASHBOARD_PATHS[authenticatedUser.role], { replace: true })
    } catch (error) {
      const normalized = normalizeApiError(error)
      setSubmitError(normalized.message)
    }
  }

  return (
    <div className="grid min-h-screen bg-canvas lg:grid-cols-12">
      {/* Left Institutional Showcase Panel */}
      <aside className="relative hidden flex-col justify-between overflow-hidden bg-slate-900 p-10 text-white lg:col-span-5 lg:flex xl:p-12">
        <div
          className="pointer-events-none absolute -top-24 -left-24 h-80 w-80 rounded-full bg-brand-600/25 blur-3xl"
          aria-hidden="true"
        />
        <div
          className="pointer-events-none absolute -right-24 -bottom-24 h-80 w-80 rounded-full bg-accent-500/20 blur-3xl"
          aria-hidden="true"
        />

        <div className="relative z-10">
          <div className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-brand-600 shadow-sm">
              <GraduationCap className="h-6 w-6 text-white" aria-hidden="true" />
            </div>
            <div>
              <span className="block text-lg font-bold tracking-tight text-white">
                {ENV.APP_NAME}
              </span>
              <span className="block text-xs font-medium text-slate-300">
                {ENV.APP_TAGLINE}
              </span>
            </div>
          </div>

          <div className="mt-10">
            <h1 className="text-3xl leading-tight font-bold text-white">
              Unified intelligence for modern campus administration.
            </h1>
            <p className="mt-3 text-sm leading-relaxed text-slate-300">
              Sign in with your verified university credentials to access your role-specific
              workspace, academic analytics, and AI assistant.
            </p>
          </div>

          <ul className="mt-8 space-y-4">
            {CAMPUS_PILLARS.map((pillar) => {
              const Icon = pillar.icon
              return (
                <li
                  key={pillar.title}
                  className="flex items-start gap-3.5 rounded-xl border border-slate-800 bg-slate-800/40 p-3.5"
                >
                  <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-brand-600/20 text-brand-200">
                    <Icon className="h-4 w-4" aria-hidden="true" />
                  </div>
                  <div>
                    <p className="text-sm font-semibold text-white">{pillar.title}</p>
                    <p className="mt-0.5 text-xs leading-relaxed text-slate-300">
                      {pillar.description}
                    </p>
                  </div>
                </li>
              )
            })}
          </ul>
        </div>

        <div className="relative z-10 flex items-center justify-between border-t border-slate-800 pt-5 text-xs text-slate-400">
          <span>Secure campus access</span>
          <span>Role-based workspace</span>
        </div>
      </aside>

      {/* Right Authentication Form Area */}
      <main className="flex flex-col items-center justify-center px-4 py-8 sm:px-6 lg:col-span-7 lg:px-12">
        <div className="w-full max-w-md">
          {/* Compact Brand Header for Mobile & Tablet */}
          <div className="mb-6 flex items-center justify-center gap-3 lg:hidden">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-600 text-white shadow-xs">
              <GraduationCap className="h-5 w-5" aria-hidden="true" />
            </div>
            <div>
              <p className="text-base font-bold text-slate-900">{ENV.APP_NAME}</p>
              <p className="text-xs text-slate-500">Smart Campus Management System</p>
            </div>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
            <div className="mb-6">
              <h2 className="text-2xl font-bold text-slate-900">Welcome Back</h2>
              <p className="mt-1 text-sm text-slate-500">
                Sign in to access your campus workspace.
              </p>
            </div>

            {submitError && (
              <div
                role="alert"
                className="mb-5 flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 p-3.5 text-sm text-red-800"
              >
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" aria-hidden="true" />
                <div>
                  <p className="font-semibold">Unable to sign in</p>
                  <p className="mt-0.5 text-xs leading-relaxed text-red-700">{submitError}</p>
                </div>
              </div>
            )}

            <form onSubmit={handleSubmit} noValidate className="space-y-4">
              <div>
                <label htmlFor="login-role" className="mb-1.5 block text-sm font-medium text-slate-700">
                  Campus Role
                </label>
                <select
                  id="login-role"
                  name="role"
                  value={selectedRole}
                  onChange={(event) => {
                    const value = event.target.value
                    setSelectedRole(isUserRole(value) ? value : '')
                    setSubmitError(null)
                    if (fieldErrors.role) {
                      setFieldErrors((previous) => ({ ...previous, role: undefined }))
                    }
                  }}
                  aria-invalid={Boolean(fieldErrors.role)}
                  aria-describedby={fieldErrors.role ? 'login-role-error' : undefined}
                  className={`h-11 w-full rounded-lg border bg-white px-3.5 text-sm text-slate-900 focus:ring-2 focus:outline-none ${
                    fieldErrors.role
                      ? 'border-red-400 focus:border-red-500 focus:ring-red-200'
                      : 'border-slate-300 focus:border-brand-600 focus:ring-brand-100'
                  }`}
                >
                  <option value="">Select your role</option>
                  {USER_ROLES.map((role) => (
                    <option key={role} value={role}>{LOGIN_ROLE_LABELS[role]}</option>
                  ))}
                </select>
                {fieldErrors.role && (
                  <p id="login-role-error" className="mt-1.5 text-xs font-medium text-red-600">
                    {fieldErrors.role}
                  </p>
                )}
              </div>

              <div>
                <label htmlFor="login-email" className="mb-1.5 block text-sm font-medium text-slate-700">
                  Email Address
                </label>
                <div className="relative">
                  <Mail
                    className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400"
                    aria-hidden="true"
                  />
                  <input
                    id="login-email"
                    name="email"
                    type="email"
                    autoComplete="email"
                    value={email}
                    onChange={(e) => {
                      setEmail(e.target.value)
                      setSubmitError(null)
                      if (fieldErrors.email) {
                        setFieldErrors((prev) => ({ ...prev, email: undefined }))
                      }
                    }}
                    placeholder="name@campus.edu"
                    aria-invalid={Boolean(fieldErrors.email)}
                    aria-describedby={fieldErrors.email ? 'login-email-error' : undefined}
                    className={`h-11 w-full rounded-lg border bg-white pr-3.5 pl-10 text-sm text-slate-900 placeholder:text-slate-400 focus:ring-2 focus:outline-none ${
                      fieldErrors.email
                        ? 'border-red-400 focus:border-red-500 focus:ring-red-200'
                        : 'border-slate-300 focus:border-brand-600 focus:ring-brand-100'
                    }`}
                  />
                </div>
                {fieldErrors.email && (
                  <p id="login-email-error" className="mt-1.5 text-xs font-medium text-red-600">
                    {fieldErrors.email}
                  </p>
                )}
              </div>

              <div>
                <label
                  htmlFor="login-password"
                  className="mb-1.5 block text-sm font-medium text-slate-700"
                >
                  Password
                </label>
                <div className="relative">
                  <Lock
                    className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400"
                    aria-hidden="true"
                  />
                  <input
                    id="login-password"
                    name="password"
                    type={showPassword ? 'text' : 'password'}
                    autoComplete="current-password"
                    value={password}
                    onChange={(e) => {
                      setPassword(e.target.value)
                      setSubmitError(null)
                      if (fieldErrors.password) {
                        setFieldErrors((prev) => ({ ...prev, password: undefined }))
                      }
                    }}
                    placeholder="Enter your password"
                    aria-invalid={Boolean(fieldErrors.password)}
                    aria-describedby={fieldErrors.password ? 'login-password-error' : undefined}
                    className={`h-11 w-full rounded-lg border bg-white pr-11 pl-10 text-sm text-slate-900 placeholder:text-slate-400 focus:ring-2 focus:outline-none ${
                      fieldErrors.password
                        ? 'border-red-400 focus:border-red-500 focus:ring-red-200'
                        : 'border-slate-300 focus:border-brand-600 focus:ring-brand-100'
                    }`}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((prev) => !prev)}
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                    className="absolute top-1/2 right-2.5 -translate-y-1/2 rounded-md p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
                  >
                    {showPassword ? (
                      <EyeOff className="h-4 w-4" aria-hidden="true" />
                    ) : (
                      <Eye className="h-4 w-4" aria-hidden="true" />
                    )}
                  </button>
                </div>
                {fieldErrors.password && (
                  <p id="login-password-error" className="mt-1.5 text-xs font-medium text-red-600">
                    {fieldErrors.password}
                  </p>
                )}
              </div>

              <div className="flex items-center justify-start pt-1">
                <label className="inline-flex cursor-pointer items-center gap-2 text-sm text-slate-600 select-none">
                  <input
                    type="checkbox"
                    checked={rememberMe}
                    onChange={(e) => setRememberMe(e.target.checked)}
                    className="h-4 w-4 rounded border-slate-300 text-brand-600 focus:ring-brand-500"
                  />
                  <span>Remember me</span>
                </label>
              </div>

              <Button
                type="submit"
                variant="primary"
                size="lg"
                isLoading={isSubmitting}
                className="mt-2 w-full"
              >
                {isSubmitting ? 'Signing in...' : 'Sign In'}
              </Button>
            </form>
          </div>

          <div className="mt-5 flex flex-wrap items-center justify-between gap-2 px-1 text-xs text-slate-500">
            <span>Protected by JWT Role-Based Access Control</span>
            <Link to="/system-status" className="font-medium text-brand-600 hover:underline">
              Check Backend Status
            </Link>
          </div>
        </div>
      </main>
    </div>
  )
}
