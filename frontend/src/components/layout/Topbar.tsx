import { useEffect, useRef, useState, type ReactNode } from 'react'
import { ChevronDown, LogOut, Menu, UserCircle2 } from 'lucide-react'
import { Button } from '@/components/ui/Button'

export interface TopbarProps {
  title: string
  subtitle?: string
  onOpenMobileNav: () => void
  userName?: string
  userEmail?: string
  userRoleLabel?: string
  onLogout?: () => void
  rightSlot?: ReactNode
}

export function Topbar({
  title,
  subtitle,
  onOpenMobileNav,
  userName,
  userEmail,
  userRoleLabel,
  onLogout,
  rightSlot,
}: TopbarProps) {
  const [profileOpen, setProfileOpen] = useState(false)
  const profileRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!profileOpen) return

    const closeOnOutsideClick = (event: PointerEvent) => {
      if (event.target instanceof Node && !profileRef.current?.contains(event.target)) {
        setProfileOpen(false)
      }
    }
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setProfileOpen(false)
    }

    document.addEventListener('pointerdown', closeOnOutsideClick)
    document.addEventListener('keydown', closeOnEscape)
    return () => {
      document.removeEventListener('pointerdown', closeOnOutsideClick)
      document.removeEventListener('keydown', closeOnEscape)
    }
  }, [profileOpen])

  return (
    <header className="sticky top-0 z-30 flex h-16 items-center justify-between gap-4 border-b border-slate-200 bg-white/90 px-4 backdrop-blur-sm sm:px-6">
      <div className="flex min-w-0 items-center gap-3">
        <button
          type="button"
          onClick={onOpenMobileNav}
          className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-50 lg:hidden"
          aria-label="Open navigation menu"
        >
          <Menu className="h-5 w-5" />
        </button>
        <div className="min-w-0">
          <h1 className="truncate text-lg font-semibold text-slate-900">{title}</h1>
          {subtitle && (
            <p className="hidden truncate text-xs text-slate-500 sm:block">{subtitle}</p>
          )}
        </div>
      </div>

      <div className="flex shrink-0 items-center gap-3">
        {rightSlot}

        {userName && (
          <div className="relative" ref={profileRef}>
            <button
              type="button"
              onClick={() => setProfileOpen((open) => !open)}
              className="flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-2.5 py-2 text-left hover:bg-slate-50"
              aria-haspopup="dialog"
              aria-expanded={profileOpen}
              aria-label="Open profile menu"
            >
              <UserCircle2 className="h-5 w-5 shrink-0 text-brand-700" aria-hidden="true" />
              <span className="hidden max-w-36 leading-tight sm:block">
                <span className="block truncate text-xs font-semibold text-slate-900">{userName}</span>
                {userRoleLabel && <span className="block truncate text-[11px] text-slate-500">{userRoleLabel}</span>}
              </span>
              <ChevronDown className="hidden h-3.5 w-3.5 text-slate-500 sm:block" aria-hidden="true" />
            </button>
            {profileOpen && (
              <div
                className="absolute right-0 top-full z-50 mt-2 w-72 rounded-xl border border-slate-200 bg-white p-4 shadow-lg"
                role="dialog"
                aria-label="Profile details"
              >
                <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Signed in as</p>
                <p className="mt-1 truncate text-sm font-semibold text-slate-900">{userName}</p>
                {userEmail && <p className="mt-0.5 truncate text-xs text-slate-600">{userEmail}</p>}
                {userRoleLabel && (
                  <p className="mt-3 inline-flex rounded-full bg-brand-50 px-2.5 py-1 text-xs font-medium text-brand-700">
                    {userRoleLabel}
                  </p>
                )}
              </div>
            )}
          </div>
        )}

        {onLogout && (
          <Button
            variant="outline"
            size="sm"
            leftIcon={<LogOut className="h-3.5 w-3.5" aria-hidden="true" />}
            onClick={onLogout}
          >
            Sign Out
          </Button>
        )}
      </div>
    </header>
  )
}
