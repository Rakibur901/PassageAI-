import { useEffect, useId, useState, type FormEvent } from 'react'

import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import {
  APPOINTMENT_TYPE_OPTIONS,
  appointmentTypeLabel,
} from '@/lib/appointment-options'
import { formatDateTime, fromDateTimeInput, toDateTimeInput } from '@/lib/format'
import type {
  AppointmentRecord,
  AppointmentType,
  CreateAppointmentInput,
} from '@/types/appointment'

interface AppointmentFormDialogProps {
  mode: 'create' | 'edit'
  applicationLabel: string
  initial?: AppointmentRecord
  submitting: boolean
  error: string | null
  onClose: () => void
  onSubmit: (input: CreateAppointmentInput) => void
}

/**
 * Create or reschedule an appointment (F17). The backend still validates every
 * field; this form only catches obvious mistakes before the request.
 */
export function AppointmentFormDialog({
  mode,
  applicationLabel,
  initial,
  submitting,
  error,
  onClose,
  onSubmit,
}: AppointmentFormDialogProps) {
  const fieldId = useId()
  const [type, setType] = useState<AppointmentType>(initial?.type ?? 'EMBASSY')
  const [title, setTitle] = useState(initial?.title ?? '')
  const [location, setLocation] = useState(initial?.location ?? '')
  const [scheduledAt, setScheduledAt] = useState(
    initial ? toDateTimeInput(initial.scheduledAt) : '',
  )
  const [notes, setNotes] = useState(initial?.notes ?? '')
  const [localError, setLocalError] = useState<string | null>(null)

  useEffect(() => {
    setLocalError(null)
  }, [initial])

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (!scheduledAt) {
      setLocalError('Choose the date and time of the appointment.')
      return
    }
    const instant = fromDateTimeInput(scheduledAt)
    if (Number.isNaN(new Date(instant).getTime())) {
      setLocalError('That date and time could not be read. Pick it again.')
      return
    }
    if (new Date(instant).getTime() <= Date.now()) {
      setLocalError('The appointment must be in the future.')
      return
    }

    setLocalError(null)
    onSubmit({
      type,
      title: title.trim() || undefined,
      location: location.trim() || undefined,
      scheduledAt: instant,
      notes: notes.trim() || undefined,
    })
  }

  return (
    <Dialog
      eyebrow={mode === 'create' ? 'New appointment' : 'Edit appointment'}
      title={mode === 'create' ? 'Schedule an appointment' : initial?.title ?? 'Edit appointment'}
      description={applicationLabel}
      onClose={onClose}
      footer={
        <>
          <Button type="button" variant="ghost" onClick={onClose}>
            Close
          </Button>
          <Button type="submit" form={`${fieldId}-form`} disabled={submitting}>
            {submitting
              ? 'Saving…'
              : mode === 'create'
                ? 'Schedule'
                : 'Save changes'}
          </Button>
        </>
      }
    >
      <form
        id={`${fieldId}-form`}
        className="space-y-4"
        onSubmit={handleSubmit}
        noValidate
      >
        {localError ? <Alert variant="destructive">{localError}</Alert> : null}
        {error ? <Alert variant="destructive">{error}</Alert> : null}

        <div className="grid gap-4 sm:grid-cols-2">
          <FormField id={`${fieldId}-type`} label="Type">
            <Select
              id={`${fieldId}-type`}
              value={type}
              onChange={(event) =>
                setType(event.target.value as AppointmentType)
              }
            >
              {APPOINTMENT_TYPE_OPTIONS.map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </Select>
          </FormField>

          <FormField id={`${fieldId}-title`} label="Title (optional)">
            <Input
              id={`${fieldId}-title`}
              value={title}
              maxLength={180}
              placeholder={appointmentTypeLabel(type)}
              onChange={(event) => setTitle(event.target.value)}
            />
          </FormField>

          <FormField id={`${fieldId}-time`} label="Date and time">
            <Input
              id={`${fieldId}-time`}
              type="datetime-local"
              value={scheduledAt}
              onChange={(event) => setScheduledAt(event.target.value)}
              required
            />
          </FormField>

          <FormField id={`${fieldId}-location`} label="Location (optional)">
            <Input
              id={`${fieldId}-location`}
              value={location}
              maxLength={200}
              placeholder="Embassy, test centre, hospital…"
              onChange={(event) => setLocation(event.target.value)}
            />
          </FormField>
        </div>

        <FormField id={`${fieldId}-notes`} label="Notes (optional)">
          <Textarea
            id={`${fieldId}-notes`}
            value={notes}
            maxLength={1000}
            placeholder="Documents to bring, slot number, contact person…"
            onChange={(event) => setNotes(event.target.value)}
          />
        </FormField>

        {initial ? (
          <p className="caption-2 text-muted-foreground">
            Currently scheduled for {formatDateTime(initial.scheduledAt)}. Saving
            moves its reminder too.
          </p>
        ) : (
          <p className="caption-2 text-muted-foreground">
            An in-app reminder is created automatically before the appointment.
          </p>
        )}
      </form>
    </Dialog>
  )
}
