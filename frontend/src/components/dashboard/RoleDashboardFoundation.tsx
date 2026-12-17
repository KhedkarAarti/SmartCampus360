import { Database, Layers } from 'lucide-react'
import { useAuth } from '@/auth/useAuth'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Badge } from '@/components/ui/Badge'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { ROLE_DASHBOARD_CONFIGS } from '@/config/navigation'
import { ROLE_LABELS, type UserRole } from '@/types/auth'

export interface RoleDashboardFoundationProps {
  role: UserRole
}

export function RoleDashboardFoundation({ role }: RoleDashboardFoundationProps) {
  const { user } = useAuth()
  const config = ROLE_DASHBOARD_CONFIGS[role]
  const roleLabel = ROLE_LABELS[role]

  return (
    <DashboardLayout role={role}>
      <div className="space-y-6">
        <Card
          title={`Welcome${user?.fullName ? `, ${user.fullName}` : ''}`}
          subtitle={config.subtitle}
          action={<Badge tone="brand">{roleLabel}</Badge>}
        >
          <EmptyState
            title="Live Campus Data Pending Backend Modules"
            description="Your role workspace layout and route protection are ready. Real-time statistics and records will populate here once the corresponding backend APIs are implemented in Phases 4–12."
            icon={<Database className="h-5 w-5 text-brand-600" aria-hidden="true" />}
          />
        </Card>

        <Card
          title="Assigned Role Modules"
          subtitle="Core modules scoped to this dashboard"
          action={
            <span className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-500">
              <Layers className="h-3.5 w-3.5" aria-hidden="true" />
              {config.modules.length} modules
            </span>
          }
        >
          <div className="grid gap-4 sm:grid-cols-2">
            {config.modules.map((mod) => {
              const Icon = mod.icon
              return (
                <div
                  key={mod.title}
                  className="flex items-start gap-3.5 rounded-xl border border-slate-200 bg-slate-50/60 p-4"
                >
                  <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-brand-50 text-brand-600">
                    <Icon className="h-5 w-5" aria-hidden="true" />
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <h3 className="text-sm font-semibold text-slate-900">{mod.title}</h3>
                      <Badge tone="neutral">{mod.phase}</Badge>
                    </div>
                    <p className="mt-1 text-xs leading-relaxed text-slate-600">
                      {mod.description}
                    </p>
                  </div>
                </div>
              )
            })}
          </div>
        </Card>
      </div>
    </DashboardLayout>
  )
}
