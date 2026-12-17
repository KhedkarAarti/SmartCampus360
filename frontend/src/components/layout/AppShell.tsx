import { useState, type ReactNode } from 'react'
import { Sidebar } from '@/components/layout/Sidebar'
import { Topbar } from '@/components/layout/Topbar'
import type { NavItem } from '@/config/navigation'

export interface AppShellProps {
  title: string
  subtitle?: string
  navItems: NavItem[]
  roleLabel?: string
  userName?: string
  userEmail?: string
  userRoleLabel?: string
  onLogout?: () => void
  collapsibleSidebar?: boolean
  headerRight?: ReactNode
  children: ReactNode
}

export function AppShell({
  title,
  subtitle,
  navItems,
  roleLabel,
  userName,
  userEmail,
  userRoleLabel,
  onLogout,
  collapsibleSidebar = false,
  headerRight,
  children,
}: AppShellProps) {
  const [mobileNavOpen, setMobileNavOpen] = useState(false)
  const [desktopSidebarCollapsed, setDesktopSidebarCollapsed] = useState(false)

  return (
    <div className="flex min-h-screen bg-canvas text-slate-900">
      <aside className={`hidden shrink-0 border-r border-slate-200 transition-[width] duration-200 lg:block ${
        collapsibleSidebar && desktopSidebarCollapsed ? 'w-20' : 'w-64'
      }`}>
        <div className="sticky top-0 h-screen">
          <Sidebar
            navItems={navItems}
            roleLabel={roleLabel}
            collapsed={collapsibleSidebar && desktopSidebarCollapsed}
            onToggleCollapse={collapsibleSidebar
              ? () => setDesktopSidebarCollapsed((collapsed) => !collapsed)
              : undefined}
          />
        </div>
      </aside>

      {mobileNavOpen && (
        <div className="fixed inset-0 z-40 flex lg:hidden" role="dialog" aria-modal="true">
          <div
            className="fixed inset-0 bg-slate-900/60 backdrop-blur-xs"
            onClick={() => setMobileNavOpen(false)}
            aria-hidden="true"
          />
          <aside className="relative z-50 w-64 max-w-[80vw] shrink-0 shadow-xl">
            <Sidebar
              navItems={navItems}
              roleLabel={roleLabel}
              onCloseMobile={() => setMobileNavOpen(false)}
            />
          </aside>
        </div>
      )}

      <div className="flex min-w-0 flex-1 flex-col">
        <Topbar
          title={title}
          subtitle={subtitle}
          onOpenMobileNav={() => setMobileNavOpen(true)}
          userName={userName}
          userEmail={userEmail}
          userRoleLabel={userRoleLabel}
          onLogout={onLogout}
          rightSlot={headerRight}
        />

        <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 lg:px-8">
          {children}
        </main>
      </div>
    </div>
  )
}
