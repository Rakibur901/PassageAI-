import { XIcon } from '@phosphor-icons/react'
import { useEffect, useState, type ChangeEvent, type FormEvent } from 'react'

import { createReference, updateReference } from '@/api/admin'
import { getApiErrorMessage, getApiFieldErrors } from '@/api/errors'
import {
  documentOptions,
  type FieldDef,
  type LookupOption,
  type Lookups,
  type ResourceConfig,
} from '@/components/admin/resource-config'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import type { ReferenceRecord } from '@/types/reference'

interface AdminRecordFormProps {
  config: ResourceConfig
  record: ReferenceRecord | null
  lookups: Lookups
  onClose: () => void
  onSaved: () => void
}

function toFormValue(value: unknown): string {
  if (value === null || value === undefined) {
    return ''
  }
  if (Array.isArray(value)) {
    return value.map(String).join(', ')
  }
  if (typeof value === 'boolean') {
    return value ? 'true' : 'false'
  }
  return String(value)
}

function initialValues(
  config: ResourceConfig,
  record: ReferenceRecord | null,
): Record<string, string> {
  const values: Record<string, string> = {}
  for (const field of config.fields) {
    if (record) {
      values[field.key] = toFormValue(record[field.key])
    } else {
      values[field.key] =
        field.type === 'boolean'
          ? (field.defaultValue ?? 'false')
          : (field.defaultValue ?? '')
    }
  }
  return values
}

function splitList(value: string): string[] {
  return value
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
}

function buildPayload(
  config: ResourceConfig,
  values: Record<string, string>,
): Record<string, unknown> {
  const payload: Record<string, unknown> = {}
  for (const field of config.fields) {
    const raw = (values[field.key] ?? '').trim()
    switch (field.type) {
      case 'number':
        payload[field.key] = raw === '' ? null : Number(raw)
        break
      case 'boolean':
        payload[field.key] = values[field.key] === 'true'
        break
      case 'tags':
      case 'documents':
        payload[field.key] = splitList(raw)
        break
      default:
        payload[field.key] = raw === '' ? null : raw
    }
  }
  return payload
}

function optionsFor(field: FieldDef, lookups: Lookups): LookupOption[] {
  if (field.lookup) {
    return lookups[field.lookup]
  }
  return field.options ?? []
}

export function AdminRecordForm({
  config,
  record,
  lookups,
  onClose,
  onSaved,
}: AdminRecordFormProps) {
  const [values, setValues] = useState<Record<string, string>>(() =>
    initialValues(config, record),
  )
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [isSaving, setIsSaving] = useState(false)

  useEffect(() => {
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        onClose()
      }
    }

    window.addEventListener('keydown', handleKeyDown)
    return () => {
      document.body.style.overflow = previousOverflow
      window.removeEventListener('keydown', handleKeyDown)
    }
  }, [onClose])

  function updateValue(key: string, value: string) {
    setValues((current) => ({ ...current, [key]: value }))
  }

  function toggleDocument(key: string, value: string) {
    setValues((current) => {
      const selected = splitList(current[key] ?? '')
      const next = selected.includes(value)
        ? selected.filter((item) => item !== value)
        : [...selected, value]
      return { ...current, [key]: next.join(',') }
    })
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const nextErrors: Record<string, string> = {}
    for (const field of config.fields) {
      if (field.required && !(values[field.key] ?? '').trim()) {
        nextErrors[field.key] = `${field.label} is required`
      }
    }
    if (Object.keys(nextErrors).length > 0) {
      setFieldErrors(nextErrors)
      return
    }

    setIsSaving(true)
    setFormError(null)
    setFieldErrors({})

    try {
      const payload = buildPayload(config, values)
      if (record) {
        await updateReference(config.key, String(record.id), payload)
      } else {
        await createReference(config.key, payload)
      }
      onSaved()
    } catch (error) {
      setFormError(
        getApiErrorMessage(error, `Unable to save the ${config.singular}.`),
      )
      setFieldErrors(getApiFieldErrors(error))
    } finally {
      setIsSaving(false)
    }
  }

  function renderControl(field: FieldDef) {
    const value = values[field.key] ?? ''
    const invalid = Boolean(fieldErrors[field.key])
    const common = {
      id: `admin-${field.key}`,
      value,
      'aria-invalid': invalid,
      onChange: (
        event: ChangeEvent<
          HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement
        >,
      ) => updateValue(field.key, event.target.value),
    }

    if (field.type === 'textarea') {
      return <Textarea {...common} rows={3} placeholder={field.placeholder} />
    }

    if (field.type === 'select') {
      const options = optionsFor(field, lookups)
      return (
        <Select {...common}>
          <option value="">{field.required ? 'Select…' : 'None'}</option>
          {options.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </Select>
      )
    }

    if (field.type === 'number') {
      return (
        <Input
          {...common}
          type="number"
          step="any"
          placeholder={field.placeholder}
        />
      )
    }

    if (field.type === 'date') {
      return <Input {...common} type="date" />
    }

    return (
      <Input
        {...common}
        type="text"
        placeholder={field.placeholder}
        autoComplete="off"
      />
    )
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-foreground/30 p-0 backdrop-blur-sm sm:items-center sm:p-6"
      onMouseDown={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="admin-form-title"
        className="bg-card max-h-[92svh] w-full max-w-2xl overflow-y-auto rounded-t-2xl border border-border shadow-2xl sm:rounded-2xl"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <div className="bg-card sticky top-0 z-10 flex items-start justify-between gap-4 border-b border-border/70 px-6 py-4">
          <div>
            <h2 id="admin-form-title" className="title-1">
              {record ? `Edit ${config.singular}` : `New ${config.singular}`}
            </h2>
            <p className="caption-2 text-muted-foreground mt-1">
              {config.description}
            </p>
          </div>
          <Button
            type="button"
            variant="ghost"
            size="icon-sm"
            onClick={onClose}
            aria-label="Close form"
          >
            <XIcon className="size-4" />
          </Button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="space-y-4 px-6 py-5">
            {formError ? <Alert variant="destructive">{formError}</Alert> : null}

            <div className="grid gap-4 sm:grid-cols-2">
              {config.fields.map((field) => {
                if (field.type === 'boolean') {
                  return (
                    <label
                      key={field.key}
                      className="flex items-center gap-2.5 rounded-lg border border-border px-3 py-2.5"
                    >
                      <input
                        id={`admin-${field.key}`}
                        type="checkbox"
                        checked={values[field.key] === 'true'}
                        onChange={(event) =>
                          updateValue(field.key, String(event.target.checked))
                        }
                        className="accent-brand-600 size-4"
                      />
                      <span className="title-4">{field.label}</span>
                    </label>
                  )
                }

                if (field.type === 'documents') {
                  const selected = splitList(values[field.key] ?? '')
                  return (
                    <fieldset key={field.key} className="space-y-2 sm:col-span-2">
                      <legend className="title-4 mb-2">{field.label}</legend>
                      <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
                        {documentOptions.map((option) => (
                          <label
                            key={option.value}
                            className="flex items-center gap-2 text-sm"
                          >
                            <input
                              type="checkbox"
                              checked={selected.includes(option.value)}
                              onChange={() =>
                                toggleDocument(field.key, option.value)
                              }
                              className="accent-brand-600 size-4"
                            />
                            {option.label}
                          </label>
                        ))}
                      </div>
                    </fieldset>
                  )
                }

                const wide = field.type === 'textarea' || field.type === 'tags'
                return (
                  <div key={field.key} className={wide ? 'sm:col-span-2' : ''}>
                    <FormField
                      id={`admin-${field.key}`}
                      label={field.required ? `${field.label} *` : field.label}
                      error={fieldErrors[field.key]}
                    >
                      {renderControl(field)}
                      {field.help ? (
                        <p className="caption-2 text-muted-foreground">
                          {field.help}
                        </p>
                      ) : null}
                    </FormField>
                  </div>
                )
              })}
            </div>
          </div>

          <div className="bg-card sticky bottom-0 flex flex-wrap items-center justify-end gap-2 border-t border-border/70 px-6 py-4">
            <Button
              type="button"
              variant="outline"
              onClick={onClose}
              disabled={isSaving}
            >
              Cancel
            </Button>
            <Button type="submit" disabled={isSaving}>
              {isSaving
                ? 'Saving…'
                : record
                  ? 'Save changes'
                  : `Create ${config.singular}`}
            </Button>
          </div>
        </form>
      </div>
    </div>
  )
}
