import { NavLink } from 'react-router-dom'
import { GraduationCap, PanelLeftClose, PanelLeftOpen, X } from 'lucide-react'
import { Badge } from '@/components/ui/Badge'
import { ENV } from '@/config/env'
import type { NavItem } from '@/config/navigation'

export interface SidebarProps {
  navItems: NavItem[]
  roleLabel?: string
  onCloseMobile?: () => void
  collapsed?: boolean
  onToggleCollapse?: () => void
}

export function Sidebar({
  navItems,
  roleLabel,
  onCloseMobile,
  collapsed = false,
  onToggleCollapse,
}: SidebarProps) {
  return (
    <div className="flex h-full flex-col bg-slate-900 text-slate-100">
      <div className={`flex h-16 items-center border-b border-slate-800 ${
        collapsed ? 'justify-between px-2' : 'justify-between px-5'
      }`}>
        <div className={`flex min-w-0 items-center ${collapsed ? '' : 'gap-2.5'}`}>
          <div
            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-brand-600 text-white shadow-xs"
            title={collapsed ? ENV.APP_NAME : undefined}
          >
            <GraduationCap className="h-5 w-5" aria-hidden="true" />
          </div>
          {!collapsed && <div className="min-w-0 leading-tight">
            <span className="block truncate text-sm font-semibold tracking-tight text-white">
              {ENV.APP_NAME}
            </span>
            <span className="block text-[11px] text-slate-400">Campus Intelligence</span>
          </div>}
        </div>
        {onToggleCollapse && (
          <button
            type="button"
            onClick={onToggleCollapse}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-800 hover:text-white"
            aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
            title={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          >
            {collapsed
              ? <PanelLeftOpen className="h-4 w-4" aria-hidden="true" />
              : <PanelLeftClose className="h-4 w-4" aria-hidden="true" />}
          </button>
        )}
        {onCloseMobile && (
          <button
            type="button"
            onClick={onCloseMobile}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-800 hover:text-white lg:hidden"
            aria-label="Close navigation menu"
          >
            <X className="h-5 w-5" />
          </button>
        )}
      </div>

      {roleLabel && (
        <div className={`border-b border-slate-800/80 px-4 py-3 ${collapsed ? 'sr-only' : ''}`}>
          <p className="text-[11px] font-medium tracking-wider text-slate-400 uppercase">
            Active Role
          </p>
          <div className="mt-1.5">
            <Badge tone="brand" className="bg-brand-600/20 text-brand-200 ring-brand-500/40">
              {roleLabel}
            </Badge>
          </div>
        </div>
      )}

      <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4" aria-label="Main navigation">
        {navItems.map((item) => {
          const Icon = item.icon
          return (
            <NavLink
              key={item.to}
              to={item.to}
              end
              onClick={onCloseMobile}
              title={collapsed ? item.label : undefined}
              className={({ isActive }) =>
                `flex items-center rounded-lg py-2.5 text-sm font-medium transition-colors ${
                  collapsed ? 'justify-center px-2' : 'gap-3 px-3'
                } ${
                  isActive
                    ? 'bg-brand-600 text-white shadow-xs'
                    : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                }`
              }
            >
              <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
              <span className={collapsed ? 'sr-only' : ''}>{item.label}</span>
            </NavLink>
          )
        })}
      </nav>

      {!collapsed && <div className="border-t border-slate-800 px-4 py-3">
        <p className="text-xs font-medium text-slate-400">API Target</p>
        <p className="mt-0.5 truncate font-mono text-xs text-slate-300">
          {ENV.API_BASE_URL}
        </p>
      </div>}
    </div>
  )
}
