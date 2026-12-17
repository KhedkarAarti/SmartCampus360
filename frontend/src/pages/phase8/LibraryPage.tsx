import { useEffect, useState, type FormEvent } from 'react'
import { BookOpen, Check, Plus, RefreshCw, Search, Undo2 } from 'lucide-react'
import { normalizeApiError } from '@/api/axiosClient'
import { phase8Api } from '@/api/phase8Api'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { useAuth } from '@/auth/useAuth'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import { Phase8Pagination } from '@/components/phase8/Phase8Pagination'
import type { Book, BookCopy, BookIssue, LibraryBorrower, LibraryReport } from '@/types/phase8'

const FIELD =
  'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 shadow-xs outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-100'

function localDate(daysFromToday = 0) {
  const date = new Date()
  date.setDate(date.getDate() + daysFromToday)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

export function LibraryPage() {
  const { user } = useAuth()
  const role = user?.role ?? 'STUDENT'
  const manager = role === 'SUPER_ADMIN' || role === 'COLLEGE_ADMIN' || role === 'LIBRARIAN'
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [books, setBooks] = useState<Book[]>([])
  const [issues, setIssues] = useState<BookIssue[]>([])
  const [borrowers, setBorrowers] = useState<LibraryBorrower[]>([])
  const [report, setReport] = useState<LibraryReport | null>(null)
  const [copies, setCopies] = useState<BookCopy[]>([])
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [editingBookId, setEditingBookId] = useState<number | null>(null)
  const [searchText, setSearchText] = useState('')
  const [category, setCategory] = useState('')
  const [availableOnly, setAvailableOnly] = useState(false)
  const [bookPageNumber, setBookPageNumber] = useState(0)
  const [bookTotalPages, setBookTotalPages] = useState(0)
  const [issuePageNumber, setIssuePageNumber] = useState(0)
  const [issueTotalPages, setIssueTotalPages] = useState(0)
  const selectedBook = books.find((book) => book.id === selectedId) ?? null
  const selectedCopies = copies.filter((copy) => copy.bookId === selectedId)
  const editingBook = books.find((book) => book.id === editingBookId) ?? null

  async function load(
    search = searchText,
    categoryFilter = category,
    onlyAvailable = availableOnly,
    page = bookPageNumber,
  ) {
    setLoading(true)
    setError('')
    try {
      const bookResponse = await phase8Api.books({
        page,
        size: 20,
        search: search || undefined,
        category: categoryFilter || undefined,
        availableOnly: onlyAvailable || undefined,
      })
      setBooks(bookResponse.data.content)
      setBookTotalPages(bookResponse.data.totalPages)
      setSelectedId((current) => current && bookResponse.data.content.some((book) => book.id === current)
        ? current : bookResponse.data.content[0]?.id ?? null)
      if (manager) {
        const [issueResponse, borrowerResponse, reportResponse] = await Promise.all([
          phase8Api.issues({ page: issuePageNumber, size: 20 }),
          phase8Api.borrowers(),
          phase8Api.libraryReport(),
        ])
        setIssues(issueResponse.data.content)
        setIssueTotalPages(issueResponse.data.totalPages)
        setBorrowers(borrowerResponse.data)
        setReport(reportResponse.data)
      } else {
        const issueResponse = await phase8Api.myIssues({ page: issuePageNumber, size: 20 })
        setIssues(issueResponse.data.content)
        setIssueTotalPages(issueResponse.data.totalPages)
      }
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setLoading(false)
    }
  }

  async function loadCopies(bookId: number) {
    try {
      const response = await phase8Api.bookCopies(bookId)
      setCopies(response.data)
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    }
  }

  useEffect(() => {
    void Promise.resolve().then(() => load('', '', false))
    // Load the catalog based on the user's role.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [role, bookPageNumber, issuePageNumber])

  useEffect(() => {
    if (selectedId !== null) void Promise.resolve().then(() => loadCopies(selectedId))
    // Load copies for the selected title only.
  }, [selectedId])

  async function submit(
    event: FormEvent<HTMLFormElement>,
    action: (form: FormData) => Promise<void>,
  ) {
    event.preventDefault()
    const formElement = event.currentTarget
    const formData = new FormData(formElement)
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await action(formData)
      await load()
      if (selectedId !== null) await loadCopies(selectedId)
      formElement.reset()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function saveBook(form: FormData) {
    const payload = {
      isbn: form.get('isbn'),
      title: form.get('title'),
      author: form.get('author'),
      publisher: form.get('publisher') || null,
      category: form.get('category'),
      publicationYear: form.get('publicationYear') ? Number(form.get('publicationYear')) : null,
      edition: form.get('edition') || null,
    }
    if (editingBookId !== null) {
      await phase8Api.updateBook(editingBookId, payload)
      setNotice('Book details updated.')
      setEditingBookId(null)
    } else {
      const response = await phase8Api.createBook(payload)
      setNotice('Book added to the catalog.')
      setSelectedId(response.data.id)
    }
  }

  async function addCopy(form: FormData) {
    if (selectedId === null) return
    await phase8Api.addBookCopy(selectedId, {
      accessionNumber: form.get('accessionNumber'),
      shelfLocation: form.get('shelfLocation') || null,
    })
    setNotice('Book copy added.')
  }

  async function issueBook(form: FormData) {
    await phase8Api.issueBook({
      copyId: Number(form.get('copyId')),
      borrowerUserId: Number(form.get('borrowerUserId')),
      issueDate: form.get('issueDate'),
      dueDate: form.get('dueDate'),
    })
    setNotice('Book issued.')
  }

  async function performAction(action: () => Promise<unknown>, message: string) {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await action()
      setNotice(message)
      await load()
      if (selectedId !== null) await loadCopies(selectedId)
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <DashboardLayout role={role}><LoadingSpinner label="Loading library..." /></DashboardLayout>

  return (
    <DashboardLayout role={role}>
      <div className="space-y-6">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <p className="text-sm font-medium text-brand-700">Phase 8 · Library services</p>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">Library</h1>
            <p className="mt-1 text-sm text-slate-500">Catalog, copy inventory, circulation and overdue fines.</p>
          </div>
          <Button variant="outline" leftIcon={<RefreshCw className="h-4 w-4" />} onClick={() => void load()}>Refresh</Button>
        </div>
        {error && <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        {notice && <div role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700">{notice}</div>}

        {manager && report && (
          <>
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-7">
              {[['Titles', report.titles], ['Copies', report.totalCopies], ['Available', report.availableCopies],
                ['Issued', report.issuedCopies], ['Overdue', report.overdueIssues],
                ['Fines collected', report.finesCollected.toFixed(2)], ['Fines pending', report.finesPending.toFixed(2)]].map(([label, value]) => (
                <Card key={label}><p className="text-xs text-slate-500">{label}</p><p className="mt-1 text-xl font-bold text-slate-900">{value}</p></Card>
              ))}
            </div>
            <Card title="Inventory and fine overview" subtitle="Actual copy and recorded-fine totals">
              <div className="h-56 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={[
                    { metric: 'Available copies', value: report.availableCopies },
                    { metric: 'Issued copies', value: report.issuedCopies },
                    { metric: 'Overdue loans', value: report.overdueIssues },
                    { metric: 'Fines collected', value: report.finesCollected },
                    { metric: 'Fines pending', value: report.finesPending },
                  ]}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="metric" tick={{ fontSize: 10 }} />
                    <YAxis />
                    <Tooltip />
                    <Bar dataKey="value" fill="#2563eb" name="Current total" />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </Card>
          </>
        )}

        <Card title="Search catalog" subtitle="Search by title, author, ISBN or category">
          <form className="grid gap-3 md:grid-cols-[1fr_0.7fr_auto_auto]" onSubmit={(event) => {
            event.preventDefault()
            void load(searchText, category, availableOnly, 0)
            setBookPageNumber(0)
          }}>
            <input className={FIELD} value={searchText} onChange={(event) => setSearchText(event.target.value)} placeholder="Title, author, ISBN..." />
            <input className={FIELD} value={category} onChange={(event) => setCategory(event.target.value)} placeholder="Category" />
            <label className="flex items-center gap-2 text-sm text-slate-600"><input type="checkbox" checked={availableOnly} onChange={(event) => setAvailableOnly(event.target.checked)} /> Available only</label>
            <Button type="submit" leftIcon={<Search className="h-4 w-4" />}>Search</Button>
          </form>
        </Card>

        <div className="grid gap-5 xl:grid-cols-[minmax(0,1.15fr)_minmax(0,1fr)]">
          <Card title="Book catalog" subtitle={`${books.length} titles shown`} action={manager && <BookOpen className="h-5 w-5 text-brand-600" />}>
            {books.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
              <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Title</th><th>ISBN / Author</th><th>Available</th><th>Actions</th></tr></thead>
              <tbody>{books.map((book) => <tr key={book.id} className={`border-t border-slate-100 ${selectedId === book.id ? 'bg-brand-50/50' : ''}`}>
                <td className="py-3"><button className="text-left font-semibold text-slate-900 hover:text-brand-700" onClick={() => setSelectedId(book.id)}>{book.title}</button><p className="text-xs text-slate-500">{book.category}</p></td>
                <td>{book.isbn}<p className="text-xs text-slate-500">{book.author}</p></td>
                <td>{book.availableCopies} / {book.totalCopies}</td>
                <td><div className="flex flex-wrap gap-2">
                  {manager && <button className="text-xs text-brand-700 hover:underline" onClick={() => { setSelectedId(book.id); setEditingBookId(book.id) }}>Edit</button>}
                  {manager && <button className="text-xs text-brand-700 hover:underline" onClick={() => void performAction(
                    () => phase8Api.setBookActive(book.id, !book.active), `Book ${book.active ? 'deactivated' : 'activated'}.`,
                  )}>{book.active ? 'Deactivate' : 'Activate'}</button>}
                  {!book.active && <Badge tone="neutral">Inactive</Badge>}
                </div></td>
              </tr>)}</tbody>
            </table></div> : <EmptyState title="No books found" description="Try another search or add a title to the catalog." />}
            <Phase8Pagination page={bookPageNumber} totalPages={bookTotalPages} onPageChange={setBookPageNumber} />
          </Card>

          <div className="space-y-5">
            {manager && (
              <Card title={editingBook ? 'Edit book' : 'Add book'} subtitle="ISBN values must be unique">
                <form key={editingBook?.id ?? 'new-book'} className="grid gap-3 sm:grid-cols-2" onSubmit={(event) => void submit(event, saveBook)}>
                  <input className={FIELD} name="isbn" placeholder="ISBN" required defaultValue={editingBook?.isbn ?? ''} maxLength={20} />
                  <input className={FIELD} name="title" placeholder="Title" required defaultValue={editingBook?.title ?? ''} maxLength={200} />
                  <input className={FIELD} name="author" placeholder="Author" required defaultValue={editingBook?.author ?? ''} maxLength={150} />
                  <input className={FIELD} name="publisher" placeholder="Publisher" defaultValue={editingBook?.publisher ?? ''} maxLength={150} />
                  <input className={FIELD} name="category" placeholder="Category" required defaultValue={editingBook?.category ?? ''} maxLength={80} />
                  <input className={FIELD} name="publicationYear" type="number" placeholder="Publication year" defaultValue={editingBook?.publicationYear ?? ''} />
                  <input className={FIELD} name="edition" placeholder="Edition" defaultValue={editingBook?.edition ?? ''} maxLength={40} />
                  <div className="flex gap-2"><Button type="submit" isLoading={busy} leftIcon={<Plus className="h-4 w-4" />}>{editingBook ? 'Save changes' : 'Add book'}</Button>
                    {editingBook && <Button variant="outline" onClick={() => setEditingBookId(null)}>Cancel</Button>}</div>
                </form>
              </Card>
            )}

            {selectedBook && (
              <Card title={`${selectedBook.title} · Copies`} subtitle={`${selectedBook.availableCopies} available of ${selectedBook.totalCopies}`}>
                {selectedCopies.length ? <div className="mb-4 space-y-2">{selectedCopies.map((copy) => (
                  <div key={copy.id} className="flex items-center justify-between rounded-md border border-slate-100 px-3 py-2 text-sm">
                    <span>{copy.accessionNumber} · {copy.shelfLocation || 'No shelf assigned'}</span>
                    {manager && copy.status !== 'ISSUED' ? <select className="rounded border border-slate-300 px-2 py-1 text-xs" value={copy.status}
                      onChange={(event) => void performAction(
                        () => phase8Api.updateBookCopy(copy.bookId, copy.id, event.target.value),
                        'Copy status updated.',
                      )}>
                      {['AVAILABLE', 'RESERVED', 'LOST', 'DAMAGED'].map((status) => <option key={status}>{status}</option>)}
                    </select> : <Badge tone={copy.status === 'AVAILABLE' ? 'success' : 'neutral'}>{copy.status}</Badge>}
                  </div>
                ))}</div> : <EmptyState title="No copies" description="Inventory copies have not been added for this title." />}
                {manager && <form className="grid gap-2 sm:grid-cols-3" onSubmit={(event) => void submit(event, addCopy)}>
                  <input className={FIELD} name="accessionNumber" placeholder="Accession number" required maxLength={50} />
                  <input className={FIELD} name="shelfLocation" placeholder="Shelf location" maxLength={60} />
                  <Button type="submit" isLoading={busy}>Add copy</Button>
                </form>}
              </Card>
            )}
          </div>
        </div>

        {manager && (
          <div className="grid gap-5 xl:grid-cols-2">
            <Card title="Issue a book" subtitle="Only active, eligible students and faculty can borrow">
              <form className="grid gap-3 sm:grid-cols-2" onSubmit={(event) => void submit(event, issueBook)}>
                <select className={FIELD} name="copyId" required defaultValue=""><option value="" disabled>Available copy</option>
                  {books.filter((book) => book.active && book.availableCopies > 0).flatMap((book) =>
                    (book.id === selectedId ? selectedCopies : []).filter((copy) => copy.status === 'AVAILABLE')
                      .map((copy) => <option key={copy.id} value={copy.id}>{book.title} · {copy.accessionNumber}</option>))}
                </select>
                <select className={FIELD} name="borrowerUserId" required defaultValue=""><option value="" disabled>Borrower</option>
                  {borrowers.map((borrower) => <option key={borrower.userId} value={borrower.userId}>{borrower.name} · {borrower.identifier} ({borrower.role})</option>)}
                </select>
                <input className={FIELD} name="issueDate" type="date" required defaultValue={localDate()} />
                <input className={FIELD} name="dueDate" type="date" required defaultValue={localDate(14)} />
                <Button type="submit" isLoading={busy} leftIcon={<Plus className="h-4 w-4" />}>Issue book</Button>
              </form>
              <p className="mt-2 text-xs text-slate-500">The configured fine rate and grace period are applied when a returned book is assessed.</p>
            </Card>
            <Card title="Circulation" subtitle="Open issues, returns and recorded fines">
              {issues.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Book / borrower</th><th>Due</th><th>Status / fine</th><th>Action</th></tr></thead>
                <tbody>{issues.map((issue) => <tr key={issue.id} className="border-t border-slate-100">
                  <td className="py-3">{issue.title}<p className="text-xs text-slate-500">{issue.borrowerName}</p></td>
                  <td>{issue.dueDate}</td><td><Badge tone={issue.overdue ? 'warning' : 'neutral'}>{issue.status}</Badge><p className="text-xs text-slate-500">{issue.fineAmount.toFixed(2)} · {issue.finePaid ? 'Paid' : 'Pending'}</p></td>
                  <td>{manager && !issue.returnDate && <Button size="sm" variant="outline" isLoading={busy} leftIcon={<Undo2 className="h-3 w-3" />} onClick={() => {
                    if (window.confirm(`Record return of ${issue.title}?`)) void performAction(() => phase8Api.returnBook(issue.id), 'Book return recorded.')
                  }}>Return</Button>}
                  {manager && issue.returnDate && issue.fineAmount > 0 && !issue.finePaid && <Button size="sm" variant="outline" isLoading={busy} leftIcon={<Check className="h-3 w-3" />} onClick={() => {
                    if (window.confirm('Record this fine as paid?')) void performAction(() => phase8Api.markFinePaid(issue.id), 'Fine payment recorded.')
                  }}>Mark paid</Button>}</td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No loan history" description="Issued books will appear here." />}
              <Phase8Pagination page={issuePageNumber} totalPages={issueTotalPages} onPageChange={setIssuePageNumber} />
            </Card>
          </div>
        )}

        {!manager && (
          <Card title="My library issues" subtitle="Your active and previous loans">
            {issues.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
              <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Book</th><th>Issued</th><th>Due</th><th>Status</th></tr></thead>
              <tbody>{issues.map((issue) => <tr key={issue.id} className="border-t border-slate-100">
                <td className="py-3">{issue.title}</td><td>{issue.issueDate}</td><td>{issue.dueDate}</td><td>{issue.status}</td>
              </tr>)}</tbody>
            </table></div> : <EmptyState title="No issues found" description="Your borrowing history will appear here." />}
            <Phase8Pagination page={issuePageNumber} totalPages={issueTotalPages} onPageChange={setIssuePageNumber} />
          </Card>
        )}
      </div>
    </DashboardLayout>
  )
}
