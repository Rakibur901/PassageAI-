import { useState, type FormEvent } from 'react'

import { createSource, updateSource } from '@/api/dataSources'
import { getApiErrorMessage, getApiFieldErrors } from '@/api/errors'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { dataTypeLabel, REFERENCE_DATA_TYPES } from '@/lib/reference-options'
import type { ReferenceDataType, ReferenceSource } from '@/types/dataSource'

interface SourceFormDialogProps {
  /** The source being edited, or null to add one. */
  source: ReferenceSource | null
  onClose: () => void
  onSaved: () => void
}

export function SourceFormDialog({
  source,
  onClose,
  onSaved,
}: SourceFormDialogProps) {
  const [name, setName] = useState(source?.name ?? '')
  const [url, setUrl] = useState(source?.url ?? '')
  const [dataType, setDataType] = useState<ReferenceDataType>(
    source?.dataType ?? 'UNIVERSITY',
  )
  const [interval, setInterval] = useState(
    String(source?.refreshIntervalDays ?? 7),
  )
  const [paused, setPaused] = useState(source?.status === 'PAUSED')
  const [error, setError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [isSaving, setIsSaving] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setIsSaving(true)
    setError(null)
    setFieldErrors({})
    const input = {
      name,
      url,
      dataType,
      refreshIntervalDays: Number(interval),
      paused,
    }
    try {
      if (source) {
        await updateSource(source.id, input)
      } else {
        await createSource(input)
      }
      onSaved()
    } catch (saveError: unknown) {
      setError(getApiErrorMessage(saveError, 'Unable to save this source.'))
      setFieldErrors(getApiFieldErrors(saveError))
      setIsSaving(false)
    }
  }

  return (
    <Dialog
      title={source ? 'Edit source' : 'New source'}
      description="A web address that returns a JSON list of records with the same fields as the admin forms."
      onClose={onClose}
      footer={
        <>
          <Button variant="outline" onClick={onClose} disabled={isSaving}>
            Cancel
          </Button>
          <Button type="submit" form="source-form" disabled={isSaving}>
            {isSaving ? 'Saving…' : 'Save source'}
          </Button>
        </>
      }
    >
      <form id="source-form" onSubmit={handleSubmit} className="space-y-4">
        {error ? <Alert variant="destructive">{error}</Alert> : null}

        <FormField id="source-name" label="Name" error={fieldErrors.name}>
          <Input
            id="source-name"
            required
            maxLength={160}
            value={name}
            onChange={(event) => setName(event.target.value)}
          />
        </FormField>

        <FormField id="source-url" label="URL" error={fieldErrors.url}>
          <Input
            id="source-url"
            type="url"
            required
            maxLength={500}
            placeholder="https://example.org/universities.json"
            value={url}
            onChange={(event) => setUrl(event.target.value)}
          />
        </FormField>

        <div className="grid gap-4 sm:grid-cols-2">
          <FormField
            id="source-type"
            label="Data type"
            error={fieldErrors.dataType}
          >
            <Select
              id="source-type"
              value={dataType}
              disabled={source !== null}
              onChange={(event) =>
                setDataType(event.target.value as ReferenceDataType)
              }
            >
              {REFERENCE_DATA_TYPES.map((type) => (
                <option key={type} value={type}>
                  {dataTypeLabel(type)}
                </option>
              ))}
            </Select>
          </FormField>

          <FormField
            id="source-interval"
            label="Collect every (days)"
            error={fieldErrors.refreshIntervalDays}
          >
            <Input
              id="source-interval"
              type="number"
              required
              min={1}
              max={365}
              value={interval}
              onChange={(event) => setInterval(event.target.value)}
            />
          </FormField>
        </div>

        <label className="flex items-center gap-2.5">
          <input
            type="checkbox"
            checked={paused}
            onChange={(event) => setPaused(event.target.checked)}
            className="accent-brand-600 size-4"
          />
          <span className="title-4">Pause automatic collection</span>
        </label>
      </form>
    </Dialog>
  )
}
