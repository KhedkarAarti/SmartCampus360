import { useEffect, useState, type FormEvent } from 'react'
import { CreditCard, Printer, RefreshCw, Wallet } from 'lucide-react'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { normalizeApiError } from '@/api/axiosClient'
import { phase6Api } from '@/api/phase6Api'
import { phase8Api } from '@/api/phase8Api'
import { useAuth } from '@/auth/useAuth'
import { DashboardLayout } from '@/components/layout/DashboardLayout'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { LoadingSpinner } from '@/components/ui/LoadingSpinner'
import { Phase8Pagination } from '@/components/phase8/Phase8Pagination'
import type { EligibleFeeStudent, FeeLookups, FeeReport, FeeStructure, PaymentReceipt, StudentFee } from '@/types/phase8'

const FIELD =
  'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-800 shadow-xs outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-100'

export function FeesPage() {
  const { user } = useAuth()
  const role = user?.role ?? 'STUDENT'
  const manager = role === 'SUPER_ADMIN' || role === 'COLLEGE_ADMIN' || role === 'ACCOUNTANT'
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [structures, setStructures] = useState<FeeStructure[]>([])
  const [studentFees, setStudentFees] = useState<StudentFee[]>([])
  const [studentStatement, setStudentStatement] = useState<StudentFee[]>([])
  const [lookups, setLookups] = useState<FeeLookups>({ programs: [], academicYears: [] })
  const [report, setReport] = useState<FeeReport | null>(null)
  const [eligibleStudents, setEligibleStudents] = useState<EligibleFeeStudent[]>([])
  const [selectedStructureId, setSelectedStructureId] = useState('')
  const [selectedFeeId, setSelectedFeeId] = useState('')
  const [editingId, setEditingId] = useState<number | null>(null)
  const [receipt, setReceipt] = useState<PaymentReceipt | null>(null)
  const [structurePage, setStructurePage] = useState(0)
  const [structureTotalPages, setStructureTotalPages] = useState(0)
  const [feePage, setFeePage] = useState(0)
  const [feeTotalPages, setFeeTotalPages] = useState(0)
  const selectedStructure = structures.find((item) => String(item.id) === String(editingId))
  const selectedFee = studentFees.find((fee) => String(fee.id) === selectedFeeId)

  async function load() {
    setLoading(true)
    setError('')
    try {
      if (manager) {
        const [lookupResponse, structureResponse, feeResponse, reportResponse] = await Promise.all([
          phase8Api.feeLookups(),
          phase8Api.feeStructures({ page: structurePage, size: 20 }),
          phase8Api.studentFees({ page: feePage, size: 20 }),
          phase8Api.feeReport(),
        ])
        setLookups(lookupResponse.data)
        setStructures(structureResponse.data.content)
        setStudentFees(feeResponse.data.content)
        setStructureTotalPages(structureResponse.data.totalPages)
        setFeeTotalPages(feeResponse.data.totalPages)
        setReport(reportResponse.data)
        setSelectedFeeId((current) => current && feeResponse.data.content.some((fee) => String(fee.id) === current)
          ? current : feeResponse.data.content[0] ? String(feeResponse.data.content[0].id) : '')
      } else {
        const student = await phase6Api.studentMe()
        const statement = await phase8Api.studentStatement(student.data.id)
        setStudentStatement(statement.data)
      }
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setLoading(false)
    }
  }

  async function loadEligibleStudents(structureId: string) {
    setSelectedStructureId(structureId)
    setEligibleStudents([])
    if (!structureId) return
    try {
      const response = await phase8Api.eligibleFeeStudents(Number(structureId))
      setEligibleStudents(response.data)
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    }
  }

  useEffect(() => {
    void Promise.resolve().then(() => load())
    // Load fee data for the current authenticated role.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [role, structurePage, feePage])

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
      formElement.reset()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  async function saveStructure(form: FormData) {
    const payload = {
      programId: Number(form.get('programId')),
      academicYearId: Number(form.get('academicYearId')),
      semesterNumber: Number(form.get('semesterNumber')),
      feeCategory: form.get('feeCategory'),
      title: form.get('title'),
      amount: Number(form.get('amount')),
      dueDate: form.get('dueDate'),
      applicableStudentCategory: form.get('applicableStudentCategory'),
      active: selectedStructure?.active ?? true,
    }
    if (editingId !== null) {
      await phase8Api.updateFeeStructure(editingId, payload)
      setNotice('Fee structure updated.')
      setEditingId(null)
    } else {
      await phase8Api.createFeeStructure(payload)
      setNotice('Fee structure created.')
    }
  }

  async function assignFee(form: FormData) {
    await phase8Api.assignFee(Number(form.get('studentId')), Number(form.get('feeStructureId')))
    setNotice('Fee structure assigned to student.')
  }

  async function recordPayment(form: FormData) {
    const response = await phase8Api.recordFeePayment({
      studentFeeId: Number(form.get('studentFeeId')),
      paymentReference: form.get('paymentReference'),
      amount: Number(form.get('amount')),
      paymentMethod: form.get('paymentMethod'),
      remarks: form.get('remarks') || null,
    })
    setNotice(`Payment recorded: ${response.data.paymentReference}`)
  }

  async function printReceipt(paymentId: number) {
    setError('')
    try {
      const response = await phase8Api.paymentReceipt(paymentId)
      setReceipt(response.data)
      window.setTimeout(() => window.print(), 100)
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    }
  }

  async function toggleActive(structure: FeeStructure) {
    if (!window.confirm(`${structure.active ? 'Deactivate' : 'Activate'} ${structure.title}?`)) return
    setBusy(true)
    try {
      await phase8Api.setFeeStructureActive(structure.id, !structure.active)
      setNotice('Fee structure status updated.')
      await load()
    } catch (requestError) {
      setError(normalizeApiError(requestError).message)
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <DashboardLayout role={role}><LoadingSpinner label="Loading fees..." /></DashboardLayout>

  return (
    <DashboardLayout role={role}>
      <style>{`@media print { body * { visibility: hidden !important; } .receipt-print, .receipt-print * { visibility: visible !important; } .receipt-print { position: absolute; inset: 0; width: 100%; padding: 2rem; background: white; } }`}</style>
      <div className="space-y-6 print:hidden">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <p className="text-sm font-medium text-brand-700">Phase 8 · Finance operations</p>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">{manager ? 'Fees & Finance' : 'My Fee Statement'}</h1>
            <p className="mt-1 text-sm text-slate-500">Recorded fee assignments and manual payments. No payment gateway is connected.</p>
          </div>
          <Button variant="outline" leftIcon={<RefreshCw className="h-4 w-4" />} onClick={() => void load()}>Refresh</Button>
        </div>
        {error && <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        {notice && <div role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700">{notice}</div>}

        {manager && report && (
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {[['Fees assigned', report.totalAssigned], ['Collected', report.totalCollected],
              ['Pending', report.totalPending], ['Overdue', report.totalOverdue]].map(([label, amount]) => (
              <Card key={label}><p className="text-xs text-slate-500">{label}</p><p className="mt-1 text-xl font-bold text-slate-900">{Number(amount).toFixed(2)}</p></Card>
            ))}
          </div>
        )}

        {manager ? (
          <>
            <div className="grid gap-5 xl:grid-cols-2">
              <Card title={editingId !== null ? 'Edit fee structure' : 'Create fee structure'} subtitle="Fee structures are scoped by program, academic year, semester and category">
                <form key={editingId ?? 'new-fee'} className="grid gap-3 sm:grid-cols-2" onSubmit={(event) => void submit(event, saveStructure)}>
                  <select className={FIELD} name="programId" required defaultValue={selectedStructure?.programId ?? ''}>
                    <option value="" disabled>Program</option>{lookups.programs.map((program) => <option key={program.id} value={program.id}>{program.code} · {program.name}</option>)}
                  </select>
                  <select className={FIELD} name="academicYearId" required defaultValue={selectedStructure?.academicYearId ?? ''}>
                    <option value="" disabled>Academic year</option>{lookups.academicYears.map((year) => <option key={year.id} value={year.id}>{year.yearCode}</option>)}
                  </select>
                  <input className={FIELD} name="semesterNumber" type="number" min="0" placeholder="Semester (0 = all)" required defaultValue={selectedStructure?.semesterNumber ?? 0} />
                  <select className={FIELD} name="feeCategory" required defaultValue={selectedStructure?.feeCategory ?? ''}>
                    <option value="" disabled>Fee component</option>{['TUITION', 'EXAM', 'HOSTEL', 'LIBRARY', 'TRANSPORT', 'LAB', 'OTHER'].map((category) => <option key={category}>{category}</option>)}
                  </select>
                  <input className={FIELD} name="title" placeholder="Structure title" required maxLength={120} defaultValue={selectedStructure?.title ?? ''} />
                  <input className={FIELD} name="amount" type="number" min="0" step="0.01" placeholder="Amount" required defaultValue={selectedStructure?.amount ?? ''} />
                  <input className={FIELD} name="dueDate" type="date" required defaultValue={selectedStructure?.dueDate ?? ''} />
                  <select className={FIELD} name="applicableStudentCategory" required defaultValue={selectedStructure?.applicableStudentCategory ?? 'ALL'}>
                    <option value="ALL">All students</option>
                  </select>
                  <div className="flex gap-2"><Button type="submit" isLoading={busy} leftIcon={<CreditCard className="h-4 w-4" />}>{editingId !== null ? 'Save changes' : 'Create structure'}</Button>
                    {editingId !== null && <Button variant="outline" onClick={() => setEditingId(null)}>Cancel</Button>}</div>
                </form>
              </Card>

              <Card title="Assign a fee" subtitle="Only active students matching the structure scope are selectable">
                <form className="space-y-3" onSubmit={(event) => void submit(event, assignFee)}>
                  <select className={FIELD} name="feeStructureId" required value={selectedStructureId}
                    onChange={(event) => void loadEligibleStudents(event.target.value)}>
                    <option value="">Select fee structure</option>
                    {structures.filter((structure) => structure.active).map((structure) => (
                      <option key={structure.id} value={structure.id}>{structure.title} · {structure.programName} · {structure.amount}</option>
                    ))}
                  </select>
                  <select className={FIELD} name="studentId" required defaultValue="">
                    <option value="" disabled>Eligible student</option>
                    {eligibleStudents.map((student) => <option key={student.id} value={student.id}>
                      {student.enrollmentNumber} · {student.fullName} · {student.category}
                    </option>)}
                  </select>
                  <Button type="submit" isLoading={busy}>Assign fee</Button>
                </form>
              </Card>
            </div>

            <Card title="Fee structures" subtitle={`${structures.length} records loaded`}>
              {structures.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Title</th><th>Scope</th><th>Component</th><th>Amount / due</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>{structures.map((structure) => <tr key={structure.id} className="border-t border-slate-100">
                  <td className="py-3">{structure.title}</td><td>{structure.programName} · {structure.academicYear} · {structure.semesterNumber || 'All'}</td>
                  <td>{structure.feeCategory}</td><td>{structure.amount.toFixed(2)}<p className="text-xs text-slate-500">{structure.dueDate}</p></td>
                  <td><Badge tone={structure.active ? 'success' : 'neutral'}>{structure.active ? 'ACTIVE' : 'INACTIVE'}</Badge></td>
                  <td><div className="flex gap-2"><button className="text-xs text-brand-700 hover:underline" onClick={() => setEditingId(structure.id)}>Edit</button>
                    <button className="text-xs text-brand-700 hover:underline" onClick={() => void toggleActive(structure)}>{structure.active ? 'Deactivate' : 'Activate'}</button></div></td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No fee structures" description="Create a structure to start assigning fees." />}
              <Phase8Pagination page={structurePage} totalPages={structureTotalPages} onPageChange={setStructurePage} />
            </Card>

            <div className="grid gap-5 xl:grid-cols-2">
              <Card title="Record a payment" subtitle="Manual record only; online payment processing is not available">
                <form className="grid gap-3 sm:grid-cols-2" onSubmit={(event) => void submit(event, recordPayment)}>
                  <select className={FIELD} name="studentFeeId" required value={selectedFeeId} onChange={(event) => setSelectedFeeId(event.target.value)}>
                    <option value="">Student fee</option>{studentFees.filter((fee) => fee.outstandingBalance > 0).map((fee) => <option key={fee.id} value={fee.id}>
                      {fee.enrollmentNumber} · {fee.feeTitle} · due {fee.outstandingBalance.toFixed(2)}
                    </option>)}
                  </select>
                  <input className={FIELD} name="amount" type="number" min="0.01" max={selectedFee?.outstandingBalance} step="0.01" placeholder="Amount" required />
                  <input className={FIELD} name="paymentReference" placeholder="Receipt / reference number" required maxLength={80} />
                  <select className={FIELD} name="paymentMethod" required defaultValue=""><option value="" disabled>Payment method</option>
                    {['UPI', 'NET_BANKING', 'CHALLAN', 'CASH'].map((method) => <option key={method}>{method}</option>)}
                  </select>
                  <input className={`${FIELD} sm:col-span-2`} name="remarks" placeholder="Remarks (optional)" maxLength={255} />
                  <Button type="submit" isLoading={busy} leftIcon={<Wallet className="h-4 w-4" />}>Record payment</Button>
                </form>
              </Card>
              <Card title="Program-wise collection" subtitle="Based on assigned fees and successful payment records">
                {report?.programCollections.length ? <div className="h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={report.programCollections} margin={{ top: 8, right: 12, left: 0, bottom: 8 }}>
                      <CartesianGrid strokeDasharray="3 3" />
                      <XAxis dataKey="programName" tick={{ fontSize: 11 }} />
                      <YAxis />
                      <Tooltip />
                      <Bar dataKey="collected" fill="#2563eb" name="Collected" />
                      <Bar dataKey="outstanding" fill="#f59e0b" name="Outstanding" />
                    </BarChart>
                  </ResponsiveContainer>
                </div> : <EmptyState title="No fee data" description="Program collections will appear when fees are assigned." />}
              </Card>
            </div>

            <Card title="Student fee records" subtitle="Current totals are calculated from successful payment rows">
              {studentFees.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
                <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Student</th><th>Fee</th><th>Assigned</th><th>Paid</th><th>Balance / due</th><th>Status</th><th>Receipt</th></tr></thead>
                <tbody>{studentFees.map((fee) => <tr key={fee.id} className="border-t border-slate-100">
                  <td className="py-3">{fee.studentName}<p className="text-xs text-slate-500">{fee.enrollmentNumber}</p></td>
                  <td>{fee.feeTitle}</td><td>{fee.totalAmount.toFixed(2)}</td><td>{fee.amountPaid.toFixed(2)}</td>
                  <td>{fee.outstandingBalance.toFixed(2)}<p className="text-xs text-slate-500">{fee.dueDate}</p></td>
                  <td><Badge tone={fee.status === 'PAID' ? 'success' : fee.status === 'OVERDUE' ? 'warning' : 'neutral'}>{fee.status}</Badge></td>
                  <td>{fee.payments.filter((payment) => payment.status === 'SUCCESS').map((payment) => (
                    <button key={payment.id} className="mr-2 text-xs text-brand-700 hover:underline" onClick={() => void printReceipt(payment.id)}>{payment.paymentReference}</button>
                  ))}</td>
                </tr>)}</tbody>
              </table></div> : <EmptyState title="No student fees assigned" description="Assign a fee structure to an eligible student." />}
              <Phase8Pagination page={feePage} totalPages={feeTotalPages} onPageChange={setFeePage} />
            </Card>
          </>
        ) : (
          <Card title="My fees and payments" subtitle="Amounts and payment history are limited to your own account">
            {studentStatement.length ? <div className="overflow-x-auto"><table className="w-full text-left text-sm">
              <thead className="text-xs uppercase text-slate-500"><tr><th className="py-2">Fee</th><th>Academic scope</th><th>Assigned</th><th>Paid</th><th>Balance</th><th>Status</th><th>Receipts</th></tr></thead>
              <tbody>{studentStatement.map((fee) => <tr key={fee.id} className="border-t border-slate-100">
                <td className="py-3">{fee.feeTitle}<p className="text-xs text-slate-500">{fee.category}</p></td>
                <td>{fee.programName} · {fee.academicYear} · {fee.semesterNumber || 'All'}</td>
                <td>{fee.totalAmount.toFixed(2)}</td><td>{fee.amountPaid.toFixed(2)}</td><td>{fee.outstandingBalance.toFixed(2)}<p className="text-xs text-slate-500">Due {fee.dueDate}</p></td>
                <td><Badge tone={fee.status === 'PAID' ? 'success' : fee.status === 'OVERDUE' ? 'warning' : 'neutral'}>{fee.status}</Badge></td>
                <td>{fee.payments.filter((payment) => payment.status === 'SUCCESS').map((payment) => (
                  <button key={payment.id} className="mr-2 text-xs text-brand-700 hover:underline" onClick={() => void printReceipt(payment.id)}>{payment.paymentReference}</button>
                ))}</td>
              </tr>)}</tbody>
            </table></div> : <EmptyState title="No fee statement available" description="Your fee assignments will appear here when posted." />}
          </Card>
        )}
      </div>

      {receipt && <section className="receipt-print hidden rounded-lg border border-slate-300 bg-white p-8 text-slate-900 print:block">
        <h1 className="text-2xl font-bold">Smart Campus 360 · Payment Receipt</h1>
        <p className="mt-5">Receipt: {receipt.receiptNumber}</p>
        <p>Student: {receipt.studentName} ({receipt.enrollmentNumber})</p>
        <p>Fee: {receipt.feeTitle}</p>
        <p>Amount: {receipt.amount.toFixed(2)}</p>
        <p>Payment method: {receipt.paymentMethod}</p>
        <p>Paid at: {new Date(receipt.paidAt).toLocaleString()}</p>
        <p>Reference: {receipt.paymentReference}</p>
        {receipt.recordedBy && <p>Recorded by: {receipt.recordedBy}</p>}
        <p className="mt-8 border-t pt-4 text-sm">This receipt confirms a recorded payment only. It does not represent an online payment gateway transaction.</p>
        <Button className="print:hidden mt-4" leftIcon={<Printer className="h-4 w-4" />} onClick={() => window.print()}>Print receipt</Button>
      </section>}
    </DashboardLayout>
  )
}
