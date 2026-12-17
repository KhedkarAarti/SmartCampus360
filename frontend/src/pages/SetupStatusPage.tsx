import { useState } from 'react'
import { Activity, CheckCircle2, Palette, Server, ShieldCheck, XCircle } from 'lucide-react'
import { normalizeApiError } from '@/api/axiosClient'
import { fetchBackendHealth } from '@/api/healthApi'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { ENV } from '@/config/env'

type ConnectionState =
  | { kind: 'idle' }
  | { kind: 'loading' }
  | { kind: 'connected'; status: string }
  | { kind: 'error'; message: string; httpStatus: number }

export function SetupStatusPage() {
  const [connection, setConnection] = useState<ConnectionState>({ kind: 'idle' })

  async function handleCheckBackend() {
    setConnection({ kind: 'loading' })
    try {
      const data = await fetchBackendHealth()
      setConnection({ kind: 'connected', status: data.status })
    } catch (error) {
      const normalized = normalizeApiError(error)
      setConnection({
        kind: 'error',
        message: normalized.message,
        httpStatus: normalized.status,
      })
    }
  }

  return (
    <div className="space-y-6">
      <Card
        title="Frontend Application Status"
        subtitle="React, TypeScript, Vite, Tailwind CSS, React Router, Axios, Lucide & Recharts"
        action={<Badge tone="brand">Application Ready</Badge>}
      >
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div className="rounded-lg border border-slate-200 bg-slate-50/70 p-4">
            <div className="flex items-center gap-2 text-sm font-semibold text-slate-900">
              <Server className="h-4 w-4 text-brand-600" aria-hidden="true" />
              <span>Backend API Base URL</span>
            </div>
            <p className="mt-2 font-mono text-xs text-slate-700">{ENV.API_BASE_URL}</p>
            <p className="mt-1 text-xs text-slate-500">
              Configured via Axios client and Vite environment variables.
            </p>
          </div>

          <div className="rounded-lg border border-slate-200 bg-slate-50/70 p-4">
            <div className="flex items-center gap-2 text-sm font-semibold text-slate-900">
              <Palette className="h-4 w-4 text-accent-600" aria-hidden="true" />
              <span>Design System</span>
            </div>
            <div className="mt-2 flex flex-wrap gap-1.5">
              <Badge tone="brand">Brand</Badge>
              <Badge tone="success">Success</Badge>
              <Badge tone="warning">Warning</Badge>
              <Badge tone="danger">Alert</Badge>
            </div>
            <p className="mt-2 text-xs text-slate-500">
              Inter UI &amp; JetBrains Mono typography with responsive Tailwind tokens.
            </p>
          </div>

          <div className="rounded-lg border border-slate-200 bg-slate-50/70 p-4 sm:col-span-2 lg:col-span-1">
            <div className="flex items-center gap-2 text-sm font-semibold text-slate-900">
              <ShieldCheck className="h-4 w-4 text-brand-600" aria-hidden="true" />
              <span>Workspace capabilities</span>
            </div>
            <p className="mt-2 text-xs text-slate-600">
              Authenticated workspaces use role-based routes, and protected APIs enforce access
              using the signed-in account role.
            </p>
          </div>
        </div>
      </Card>

      <Card
        title="Backend Connectivity Verification"
        subtitle="Calls the live Spring Boot actuator endpoint at /actuator/health via Axios"
        action={
          <Button
            variant="primary"
            size="sm"
            leftIcon={<Activity className="h-4 w-4" aria-hidden="true" />}
            isLoading={connection.kind === 'loading'}
            onClick={handleCheckBackend}
          >
            Check Backend Health
          </Button>
        }
      >
        {connection.kind === 'idle' && (
          <p className="text-sm text-slate-600">
            Click <span className="font-medium text-slate-900">Check Backend Health</span> when
            your Spring Boot server is running on{' '}
            <code className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-xs">
              {ENV.API_BASE_URL}
            </code>{' '}
            to test the Axios connection. (Note: CORS and public{' '}
            <code className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-xs">
              /actuator/health
            </code>{' '}
            access will be configured on the backend in Phase 4.)
          </p>
        )}

        {connection.kind === 'loading' && (
          <p className="text-sm text-slate-600">
            Contacting <span className="font-mono text-xs">{ENV.API_BASE_URL}/actuator/health</span>
            ...
          </p>
        )}

        {connection.kind === 'connected' && (
          <div className="flex items-center gap-3 rounded-lg border border-emerald-200 bg-emerald-50 p-4 text-emerald-900">
            <CheckCircle2 className="h-5 w-5 shrink-0 text-emerald-600" aria-hidden="true" />
            <div>
              <p className="text-sm font-semibold">Backend Reachable — Status: {connection.status}</p>
              <p className="text-xs text-emerald-700">
                Successfully received response from {ENV.API_BASE_URL}/actuator/health.
              </p>
            </div>
          </div>
        )}

        {connection.kind === 'error' && (
          <div className="flex items-start gap-3 rounded-lg border border-amber-200 bg-amber-50 p-4 text-amber-900">
            <XCircle className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" aria-hidden="true" />
            <div>
              <p className="text-sm font-semibold">
                Request Did Not Succeed
                {connection.httpStatus > 0 ? ` (HTTP ${connection.httpStatus})` : ''}
              </p>
              <p className="mt-0.5 text-xs text-amber-800">{connection.message}</p>
            </div>
          </div>
        )}
      </Card>
    </div>
  )
}
