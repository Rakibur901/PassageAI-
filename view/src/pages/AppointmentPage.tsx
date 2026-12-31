import {
  CalendarBlankIcon,
  CalendarCheckIcon,
  CalendarPlusIcon,
  PlusIcon,
} from '@phosphor-icons/react'
import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { listApplications } from '@/api/applications'
import {
  listAppointments,
  scheduleAppointment,
  updateAppointment,
  updateAppointmentStatus,
} from '@/api/appointments'
import { getApiErrorMessage } from '@/api/errors'
import { AppointmentCard } from '@/components/appointments/AppointmentCard'
import { AppointmentFormDialog } from '@/components/appointments/AppointmentFormDialog'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState } from '@/components/ui/empty-state'
import { Skeleton } from '@/components/ui/skeleton'
import { formatDateTime } from '@/lib/format'
import { exportAppointmentsToIcs } from '@/lib/ics'
import { cn } from '@/lib/utils'
import type { ApplicationSummary } from '@/types/application'
import type {
  AppointmentRecord,
  CreateAppointmentInput,
} from '@/types/appointment'

const APPLICATION_PAGE_SIZE = 20
const APPOINTMENT_PAGE_SIZE = 50

type FormState =
  | { mode: 'create' }
  | { mode: 'edit'; appointment: AppointmentRecord }
  | null

export function AppointmentPage() {
  const [applications, setApplications] = useState<ApplicationSummary[]>([])
  const [listLoading, setListLoading] = useState(true)
  const [listError, setListError] = useState<string | null>(null)
  const [listReload, setListReload] = useState(0)

  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [appointments, setAppointments] = useState<AppointmentRecord[]>([])
  const [appointmentsLoading, setAppointmentsLoading] = useState(false)
  const [appointmentsError, setAppointmentsError] = useState<string | null>(null)
  const [appointmentsReload, setAppointmentsReload] = useState(0)

  const [form, setForm] = useState<FormState>(null)
  const [submitting, setSubmitting] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const [cancelTarget, setCancelTarget] = useState<AppointmentRecord | null>(null)
  const [busyId, setBusyId] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)
  const [confirmation, setConfirmation] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    setListLoading(true)
    setListError(null)

    listApplications(0, APPLICATION_PAGE_SIZE)
      .then((page) => {
        if (!active) {
          return
        }
        setApplications(page.content)
        setSelectedId((current) =>
          current && page.content.some((application) => application.id === current)
            ? current
            : (page.content[0]?.id ?? null),
        )
      })
      .catch((loadError: unknown) => {
        if (active) {
          setListError(
            getApiErrorMessage(loadError, 'Unable to load your applications.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setListLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [listReload])

  useEffect(() => {
    if (!selectedId) {
      setAppointments([])
      return
    }

    let active = true
    setAppointmentsLoading(true)
    setAppointmentsError(null)

    listAppointments(selectedId, 0, APPOINTMENT_PAGE_SIZE)
      .then((page) => {
        if (active) {
          setAppointments(page.content)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setAppointmentsError(
            getApiErrorMessage(loadError, 'Unable to load the appointments.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setAppointmentsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [selectedId, appointmentsReload])

  const selectedApplication =
    applications.find((application) => application.id === selectedId) ?? null
  const applicationLabel = selectedApplication
    ? `${selectedApplication.universityName} · ${selectedApplication.programName}`
    : ''

  const reloadAppointments = useCallback(() => {
    setAppointmentsReload((key) => key + 1)
  }, [])

  async function handleSubmit(input: CreateAppointmentInput) {
    if (!selectedId || !form) {
      return
    }
    setSubmitting(true)
    setFormError(null)
    try {
      if (form.mode === 'create') {
        const created = await scheduleAppointment(selectedId, input)
        setConfirmation(`“${created.title}” is scheduled.`)
      } else {
        const updated = await updateAppointment(form.appointment.id, input)
        setConfirmation(`“${updated.title}” was updated.`)
      }
      setForm(null)
      reloadAppointments()
    } catch (submitError: unknown) {
      setFormError(
        getApiErrorMessage(submitError, 'Unable to save the appointment.'),
      )
    } finally {
      setSubmitting(false)
    }
  }

  async function handleStatusChange(
    appointment: AppointmentRecord,
    status: 'COMPLETED' | 'CANCELLED',
  ) {
    setBusyId(appointment.id)
    setActionError(null)
    setConfirmation(null)
    try {
      const updated = await updateAppointmentStatus(appointment.id, status)
      setConfirmation(
        status === 'CANCELLED'
          ? `“${updated.title}” was cancelled. Its reminder was dismissed too.`
          : `“${updated.title}” was marked completed.`,
      )
      setCancelTarget(null)
      reloadAppointments()
    } catch (actionFailure: unknown) {
      setActionError(
        getApiErrorMessage(actionFailure, 'Unable to update the appointment.'),
      )
    } finally {
      setBusyId(null)
    }
  }

  const upcoming = appointments
    .filter((appointment) => appointment.status === 'SCHEDULED')
    .sort(
      (left, right) =>
        new Date(left.scheduledAt).getTime() -
        new Date(right.scheduledAt).getTime(),
    )
  const past = appointments
    .filter((appointment) => appointment.status !== 'SCHEDULED')
    .sort(
      (left, right) =>
        new Date(right.scheduledAt).getTime() -
        new Date(left.scheduledAt).getTime(),
    )

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Appointments</p>
          <h1 className="heading-4 text-balance">Book every interview in one place</h1>
          <p className="body-3 text-muted-foreground">
            Keep embassy interviews, biometrics, tests and medical checks against
            the application they belong to. Each booking creates its own reminder.
          </p>
        </header>

        {listError ? (
          <div className="space-y-3">
            <Alert variant="destructive">{listError}</Alert>
            <Button
              variant="outline"
              onClick={() => setListReload((key) => key + 1)}
            >
              Try again
            </Button>
          </div>
        ) : null}

        {!listError && listLoading ? (
          <div className="grid gap-6 lg:grid-cols-[320px_1fr]">
            <Skeleton className="h-64 rounded-xl" />
            <Skeleton className="h-96 rounded-xl" />
          </div>
        ) : null}

        {!listError && !listLoading && applications.length === 0 ? (
          <EmptyState
            icon={<CalendarCheckIcon />}
            title="No applications yet"
            description="Appointments belong to an application. Create one on the Timeline page first."
            action={
              <Button asChild variant="outline">
                <Link to="/timeline">Open timeline</Link>
              </Button>
            }
          />
        ) : null}

        {!listError && !listLoading && applications.length > 0 ? (
          <div className="grid gap-6 lg:grid-cols-[320px_1fr] lg:items-start">
            <div className="space-y-2">
              <p className="caption-4 text-muted-foreground">
                {applications.length}{' '}
                {applications.length === 1 ? 'application' : 'applications'}
              </p>
              <ul className="space-y-2">
                {applications.map((application) => {
                  const active = application.id === selectedId
                  return (
                    <li key={application.id}>
                      <button
                        type="button"
                        aria-pressed={active}
                        onClick={() => {
                          setSelectedId(application.id)
                          setConfirmation(null)
                          setActionError(null)
                        }}
                        className={cn(
                          'w-full rounded-xl border p-4 text-left transition-colors duration-300 ease-brand outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
                          active
                            ? 'border-brand-300 bg-brand-50'
                            : 'border-border/80 bg-card hover:border-brand-200 hover:bg-brand-50/40',
                        )}
                      >
                        <p className="title-3 truncate">
                          {application.universityName}
                        </p>
                        <p className="caption-2 text-muted-foreground truncate">
                          {application.programName}
                        </p>
                        <p className="caption-4 text-muted-foreground mt-1">
                          {application.targetIntake}
                        </p>
                      </button>
                    </li>
                  )
                })}
              </ul>
            </div>

            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h2 className="title-1">
                    {selectedApplication?.universityName ?? 'Appointments'}
                  </h2>
                  <p className="caption-2 text-muted-foreground">
                    {selectedApplication?.programName}
                  </p>
                </div>
                <Button onClick={() => { setFormError(null); setForm({ mode: 'create' }) }}>
                  <PlusIcon className="size-4" aria-hidden />
                  Schedule appointment
                </Button>
              </div>

              {confirmation ? (
                <Alert variant="success">{confirmation}</Alert>
              ) : null}
              {actionError ? (
                <Alert variant="destructive">{actionError}</Alert>
              ) : null}

              {appointmentsError ? (
                <div className="space-y-3">
                  <Alert variant="destructive">{appointmentsError}</Alert>
                  <Button variant="outline" onClick={reloadAppointments}>
                    Try again
                  </Button>
                </div>
              ) : null}

              {!appointmentsError && appointmentsLoading ? (
                <div className="space-y-3">
                  <Skeleton className="h-32 rounded-xl" />
                  <Skeleton className="h-32 rounded-xl" />
                </div>
              ) : null}

              {!appointmentsError &&
              !appointmentsLoading &&
              appointments.length === 0 ? (
                <EmptyState
                  icon={<CalendarBlankIcon />}
                  title="Nothing booked yet"
                  description="Schedule the embassy interview, biometrics or a language test. A reminder is created with each booking."
                  action={
                    <Button
                      variant="outline"
                      onClick={() => {
                        setFormError(null)
                        setForm({ mode: 'create' })
                      }}
                    >
                      Schedule appointment
                    </Button>
                  }
                />
              ) : null}

              {!appointmentsError &&
              !appointmentsLoading &&
              upcoming.length > 0 ? (
                <div className="space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <p className="title-4 text-muted-foreground">Upcoming</p>
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      onClick={() =>
                        exportAppointmentsToIcs(applicationLabel, upcoming)
                      }
                    >
                      <CalendarPlusIcon className="size-4" aria-hidden />
                      Export .ics
                    </Button>
                  </div>
                  {upcoming.map((appointment) => (
                    <AppointmentCard
                      key={appointment.id}
                      appointment={appointment}
                      busy={busyId === appointment.id}
                      onEdit={() => {
                        setFormError(null)
                        setForm({ mode: 'edit', appointment })
                      }}
                      onComplete={() =>
                        handleStatusChange(appointment, 'COMPLETED')
                      }
                      onCancel={() => setCancelTarget(appointment)}
                    />
                  ))}
                </div>
              ) : null}

              {!appointmentsError &&
              !appointmentsLoading &&
              past.length > 0 ? (
                <div className="space-y-3">
                  <p className="title-4 text-muted-foreground">Past and cancelled</p>
                  {past.map((appointment) => (
                    <AppointmentCard
                      key={appointment.id}
                      appointment={appointment}
                      busy={busyId === appointment.id}
                      onEdit={() => undefined}
                      onComplete={() => undefined}
                      onCancel={() => undefined}
                    />
                  ))}
                </div>
              ) : null}
            </div>
          </div>
        ) : null}
      </section>

      {form ? (
        <AppointmentFormDialog
          mode={form.mode}
          applicationLabel={applicationLabel}
          initial={form.mode === 'edit' ? form.appointment : undefined}
          submitting={submitting}
          error={formError}
          onClose={() => {
            setForm(null)
            setFormError(null)
          }}
          onSubmit={handleSubmit}
        />
      ) : null}

      {cancelTarget ? (
        <Dialog
          eyebrow="Cancel appointment"
          title={cancelTarget.title}
          description="This cannot be undone. The appointment stays in your history as cancelled."
          onClose={() => setCancelTarget(null)}
          footer={
            <>
              <Button variant="ghost" onClick={() => setCancelTarget(null)}>
                Keep it
              </Button>
              <Button
                variant="destructive"
                disabled={busyId === cancelTarget.id}
                onClick={() => handleStatusChange(cancelTarget, 'CANCELLED')}
              >
                Cancel appointment
              </Button>
            </>
          }
        >
          <Card>
            <CardContent className="space-y-1">
              <p className="caption-2 text-muted-foreground">Scheduled for</p>
              <p className="title-3">{formatDateTime(cancelTarget.scheduledAt)}</p>
              <p className="caption-2 text-muted-foreground">
                Its in-app reminder will be dismissed.
              </p>
            </CardContent>
          </Card>
        </Dialog>
      ) : null}
    </main>
  )
}
