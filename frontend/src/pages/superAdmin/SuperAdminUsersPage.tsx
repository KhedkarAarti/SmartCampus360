import { useEffect, useState } from 'react'
import { ChevronLeft, ChevronRight, Search, ShieldCheck, UserRoundCog } from 'lucide-react'
import { normalizeApiError } from '@/api/axiosClient'
import { superAdminApi } from '@/api/superAdminApi'
import { useAuth } from '@/auth/useAuth'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import { ROLE_LABELS, USER_ROLES } from '@/types/auth'
import type { PagedResponse } from '@/types/phase6'
import type { SuperAdminUser } from '@/types/superAdmin'

const PAGE_SIZE = 20

export function SuperAdminUsersPage() {
  const { user } = useAuth()
  const [pageData, setPageData] = useState<PagedResponse<SuperAdminUser> | null>(null)
  const [page, setPage] = useState(0)
  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState('')
  const [enabledFilter, setEnabledFilter] = useState('')
  const [refresh, setRefresh] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busyUserId, setBusyUserId] = useState<number | null>(null)

  useEffect(() => {
    let active = true
    async function loadUsers() {
      setLoading(true)
      try {
        const response = await superAdminApi.users({
          search: search.trim() || undefined,
          role: roleFilter || undefined,
          enabled: enabledFilter === '' ? undefined : enabledFilter === 'true',
          page,
          size: PAGE_SIZE,
          sortBy: 'fullName',
          sortDir: 'asc',
        })
        if (active) {
          setPageData(response.data)
          setError('')
          if (response.data.totalPages > 0 && page >= response.data.totalPages) {
            setPage(response.data.totalPages - 1)
          }
        }
      } catch (cause) {
        if (active) setError(normalizeApiError(cause).message)
      } finally {
        if (active) setLoading(false)
      }
    }
    void loadUsers()
    return () => { active = false }
  }, [enabledFilter, page, refresh, roleFilter, search])

  async function toggleUser(userRow: SuperAdminUser) {
    const nextEnabled = !userRow.enabled
    if (!window.confirm(`${nextEnabled ? 'Enable' : 'Disable'} sign-in for ${userRow.fullName}?`)) return
    setBusyUserId(userRow.id)
    setError('')
    setNotice('')
    try {
      await superAdminApi.setUserEnabled(userRow.id, nextEnabled)
      setNotice(`Account access ${nextEnabled ? 'enabled' : 'disabled'} for ${userRow.fullName}.`)
      setRefresh((value) => value + 1)
    } catch (cause) {
      setError(normalizeApiError(cause).message)
    } finally {
      setBusyUserId(null)
    }
  }

  const canToggle = (account: SuperAdminUser) =>
    account.role !== 'STUDENT' && account.role !== 'FACULTY' && account.id !== user?.id

  return (
    <DashboardLayout role="SUPER_ADMIN" collapsibleSidebar>
      <div className="space-y-5">
        <Card>
          <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
            <div>
              <p className="text-xs font-semibold uppercase tracking-wider text-brand-700">System governance</p>
              <h1 className="mt-1 text-2xl font-semibold text-slate-900">User accounts & roles</h1>
              <p className="mt-1 max-w-2xl text-sm text-slate-500">
                Review system accounts and assigned roles. Student and faculty access is managed through their profile status.
              </p>
            </div>
            {pageData && <Badge tone="neutral">{pageData.totalElements.toLocaleString()} accounts</Badge>}
          </div>
          <div className="mt-5 grid gap-3 md:grid-cols-[minmax(220px,1fr)_220px_180px]">
            <label className="relative">
              <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" aria-hidden="true" />
              <input
                aria-label="Search users"
                value={search}
                onChange={(event) => { setSearch(event.target.value); setPage(0) }}
                placeholder="Search name or email"
                className="h-10 w-full rounded-lg border border-slate-300 pl-9 pr-3 text-sm"
              />
            </label>
            <select
              aria-label="Filter by role"
              value={roleFilter}
              onChange={(event) => { setRoleFilter(event.target.value); setPage(0) }}
              className="h-10 rounded-lg border border-slate-300 px-3 text-sm"
            >
              <option value="">All roles</option>
              {USER_ROLES.map((role) => <option key={role} value={role}>{ROLE_LABELS[role]}</option>)}
            </select>
            <select
              aria-label="Filter by account state"
              value={enabledFilter}
              onChange={(event) => { setEnabledFilter(event.target.value); setPage(0) }}
              className="h-10 rounded-lg border border-slate-300 px-3 text-sm"
            >
              <option value="">All account states</option>
              <option value="true">Enabled</option>
              <option value="false">Disabled</option>
            </select>
          </div>
        </Card>

        {notice && <p role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}
        {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</p>}

        <Card title="Accounts" subtitle="Roles are system-defined; this page manages eligible accounts' sign-in access.">
          {loading ? <div className="py-10"><LoadingSpinner label="Loading user accounts..." /></div>
            : !pageData || pageData.content.length === 0 ? (
              <EmptyState
                title="No user accounts found"
                description={search || roleFilter || enabledFilter ? 'Try changing or clearing the filters.' : 'Accounts will appear here when they are created through the campus workflows.'}
                icon={<UserRoundCog className="h-5 w-5 text-slate-500" />}
              />
            ) : (
              <>
                <div className="overflow-x-auto">
                  <table className="w-full min-w-[680px] text-left text-sm">
                    <thead className="text-xs uppercase text-slate-500">
                      <tr>
                        <th className="py-2 pr-4">Account</th>
                        <th className="pr-4">Role</th>
                        <th className="pr-4">Sign-in access</th>
                        <th className="pr-4">Created</th>
                        <th className="text-right">Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {pageData.content.map((account) => (
                        <tr key={account.id} className="border-t border-slate-100">
                          <td className="py-3 pr-4">
                            <span className="font-medium text-slate-900">{account.fullName}</span>
                            <span className="block break-all text-xs text-slate-500">{account.email}</span>
                          </td>
                          <td className="pr-4">{ROLE_LABELS[account.role]}</td>
                          <td className="pr-4">
                            <div className="flex flex-wrap gap-1.5">
                              <Badge tone={account.enabled ? 'success' : 'danger'}>{account.enabled ? 'Enabled' : 'Disabled'}</Badge>
                              <Badge tone={account.accountNonLocked ? 'neutral' : 'warning'}>
                                {account.accountNonLocked ? 'Unlocked' : 'Locked'}
                              </Badge>
                            </div>
                          </td>
                          <td className="pr-4 text-slate-600">{new Date(account.createdAt).toLocaleDateString()}</td>
                          <td className="text-right">
                            {canToggle(account) ? (
                              <Button
                                size="sm"
                                variant={account.enabled ? 'danger' : 'outline'}
                                isLoading={busyUserId === account.id}
                                onClick={() => void toggleUser(account)}
                              >
                                {account.enabled ? 'Disable access' : 'Enable access'}
                              </Button>
                            ) : (
                              <span className="inline-flex items-center gap-1 text-xs text-slate-500">
                                <ShieldCheck className="h-4 w-4" aria-hidden="true" />
                                Managed elsewhere
                              </span>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <div className="mt-3 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3 text-sm text-slate-600">
                  <span>{pageData.totalElements.toLocaleString()} accounts · page {pageData.number + 1} of {Math.max(pageData.totalPages, 1)}</span>
                  <div className="flex gap-2">
                    <Button variant="outline" size="sm" disabled={pageData.first} onClick={() => setPage((value) => Math.max(value - 1, 0))}>
                      <ChevronLeft className="h-4 w-4" /> Previous
                    </Button>
                    <Button variant="outline" size="sm" disabled={pageData.last} onClick={() => setPage((value) => value + 1)}>
                      Next <ChevronRight className="h-4 w-4" />
                    </Button>
                  </div>
                </div>
              </>
            )}
        </Card>
      </div>
    </DashboardLayout>
  )
}
