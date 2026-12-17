import { useNavigate } from 'react-router-dom'
import { ShieldAlert } from 'lucide-react'
import { useAuth } from '@/auth/useAuth'
import { Button } from '@/components/ui/Button'
import { EmptyState } from '@/components/ui/EmptyState'
import { ROLE_DASHBOARD_PATHS, ROLE_LABELS } from '@/types/auth'

export function UnauthorizedPage() {
  const navigate = useNavigate()
  const { user, logout } = useAuth()

  function handleReturnToDashboard() {
    if (user) {
      navigate(ROLE_DASHBOARD_PATHS[user.role], { replace: true })
    } else {
      navigate('/login', { replace: true })
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-canvas px-4 py-12">
      <div className="w-full max-w-md">
        <EmptyState
          title="Access Restricted"
          description={
            user
              ? `Your current role (${ROLE_LABELS[user.role]}) does not have permission to view this page.`
              : 'You do not have permission to view this page.'
          }
          icon={<ShieldAlert className="h-5 w-5 text-red-600" aria-hidden="true" />}
          action={
            <div className="flex flex-wrap justify-center gap-2">
              <Button variant="primary" size="sm" onClick={handleReturnToDashboard}>
                Go to My Dashboard
              </Button>
              {user && (
                <Button variant="outline" size="sm" onClick={() => void logout()}>
                  Sign Out
                </Button>
              )}
            </div>
          }
        />
      </div>
    </div>
  )
}
