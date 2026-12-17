import { ChevronLeft, ChevronRight } from 'lucide-react'

interface Phase8PaginationProps {
  page: number
  totalPages: number
  onPageChange: (page: number) => void
}

export function Phase8Pagination({ page, totalPages, onPageChange }: Phase8PaginationProps) {
  if (totalPages <= 1) return null
  return (
    <nav className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3" aria-label="Pagination">
      <span className="text-xs text-slate-500">Page {page + 1} of {totalPages}</span>
      <div className="flex gap-2">
        <button className="rounded-md border border-slate-300 p-2 text-slate-600 disabled:opacity-40"
          aria-label="Previous page" disabled={page === 0} onClick={() => onPageChange(page - 1)}>
          <ChevronLeft className="h-4 w-4" />
        </button>
        <button className="rounded-md border border-slate-300 p-2 text-slate-600 disabled:opacity-40"
          aria-label="Next page" disabled={page + 1 >= totalPages} onClick={() => onPageChange(page + 1)}>
          <ChevronRight className="h-4 w-4" />
        </button>
      </div>
    </nav>
  )
}
