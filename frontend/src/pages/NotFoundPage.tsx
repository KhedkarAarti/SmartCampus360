import { Link } from 'react-router-dom'
import { ArrowLeft } from 'lucide-react'
import { EmptyState } from '@/components/ui/EmptyState'

export function NotFoundPage() {
  return (
    <div className="py-12">
      <EmptyState
        title="Page not found"
        description="The requested route does not exist in this Smart Campus 360 workspace."
        action={
          <Link
            to="/"
            className="inline-flex items-center gap-2 rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white hover:bg-brand-700"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            Back to Workspace
          </Link>
        }
      />
    </div>
  )
}
