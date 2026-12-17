import { useState, type FormEvent } from 'react'
import { Button } from '@/components/ui/Button'

export interface FormOption {
  label: string
  value: string
}

export interface FormField {
  key: string
  label: string
  type?: 'text' | 'email' | 'password' | 'date' | 'number' | 'select' | 'checkbox' | 'time'
  required?: boolean
  options?: FormOption[]
  help?: string
}

interface Props {
  title: string
  fields: FormField[]
  initial?: Record<string, unknown>
  onClose: () => void
  onSubmit: (data: Record<string, string>) => Promise<void>
}

export function RecordFormDialog({ title, fields, initial, onClose, onSubmit }: Props) {
  const [values, setValues] = useState<Record<string, string>>(() => {
    const next: Record<string, string> = {}
    for (const field of fields) {
      const value = initial?.[field.key]
      next[field.key] = value == null ? '' : String(value)
    }
    return next
  })
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setSaving(true)
    try {
      await onSubmit(values)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to save this record.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4" role="presentation">
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby="phase6-form-title"
        className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-2xl bg-white shadow-xl"
      >
        <form onSubmit={(event) => void submit(event)}>
          <div className="border-b border-slate-200 px-5 py-4">
            <h2 id="phase6-form-title" className="text-lg font-semibold text-slate-900">{title}</h2>
          </div>
          <div className="grid gap-4 p-5 sm:grid-cols-2">
            {fields.map((field) => (
              <label key={field.key} className={`block text-sm ${field.type === 'checkbox' ? 'flex items-center gap-2' : ''}`}>
                {field.type === 'checkbox' ? (
                  <>
                    <input
                      type="checkbox"
                      checked={values[field.key] === 'true'}
                      onChange={(event) => setValues((current) => ({ ...current, [field.key]: String(event.target.checked) }))}
                      className="h-4 w-4 rounded border-slate-300 text-brand-600 focus:ring-brand-500"
                    />
                    <span className="font-medium text-slate-700">{field.label}</span>
                  </>
                ) : (
                  <>
                    <span className="mb-1.5 block font-medium text-slate-700">{field.label}{field.required ? ' *' : ''}</span>
                    {field.type === 'select' ? (
                      <select
                        required={field.required}
                        value={values[field.key] ?? ''}
                        onChange={(event) => setValues((current) => ({ ...current, [field.key]: event.target.value }))}
                        className="h-10 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-100"
                      >
                        <option value="">Select…</option>
                        {field.options?.map((option) => (
                          <option key={option.value} value={option.value}>{option.label}</option>
                        ))}
                      </select>
                    ) : (
                      <input
                        type={field.type ?? 'text'}
                        required={field.required}
                        min={field.type === 'number' ? 0 : undefined}
                        step={field.type === 'number' ? 'any' : undefined}
                        value={values[field.key] ?? ''}
                        onChange={(event) => setValues((current) => ({ ...current, [field.key]: event.target.value }))}
                        className="h-10 w-full rounded-lg border border-slate-300 px-3 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-100"
                      />
                    )}
                    {field.help && <span className="mt-1 block text-xs text-slate-500">{field.help}</span>}
                  </>
                )}
              </label>
            ))}
          </div>
          {error && <p role="alert" className="mx-5 rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">{error}</p>}
          <div className="flex justify-end gap-2 border-t border-slate-200 px-5 py-4">
            <Button type="button" variant="outline" onClick={onClose}>Cancel</Button>
            <Button type="submit" isLoading={saving}>Save</Button>
          </div>
        </form>
      </section>
    </div>
  )
}
