import type { ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '@/auth/useAuth'
import { AppShell } from '@/components/layout/AppShell'
import { ROLE_DASHBOARD_CONFIGS } from '@/config/navigation'
import { ROLE_LABELS, type UserRole } from '@/types/auth'

export interface DashboardLayoutProps {
  role: UserRole
  children: ReactNode
  collapsibleSidebar?: boolean
}

export function DashboardLayout({ role, children, collapsibleSidebar = false }: DashboardLayoutProps) {
  const navigate = useNavigate()
  const { user, logout } = useAuth()
  const config = ROLE_DASHBOARD_CONFIGS[role]
  const roleLabel = ROLE_LABELS[role]

  async function handleLogout() {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <AppShell
      title={config.title}
      subtitle={config.subtitle}
      navItems={config.navItems}
      roleLabel={roleLabel}
      userName={user?.fullName ?? user?.email}
      userEmail={user?.email}
      userRoleLabel={roleLabel}
      onLogout={() => void handleLogout()}
      collapsibleSidebar={collapsibleSidebar}
    >
      {children}
    </AppShell>
  )
}
