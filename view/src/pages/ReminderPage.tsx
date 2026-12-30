import {
  BellIcon,
  CalendarCheckIcon,
  CheckCircleIcon,
  ClockIcon,
  PaperPlaneTiltIcon,
  XIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'

import { getApiErrorMessage } from '@/api/errors'
import { dismissReminder, listReminders } from '@/api/reminders'
import { AppHeader } from '@/components/layout/AppHeader'
import { WeeklyDigestCard } from '@/components/reminders/WeeklyDigestCard'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { EmptyState } from '@/components/ui/empty-state'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'
import type { ReminderRecord, ReminderStatus } from '@/types/reminder'

type StatusFilter = 'ALL' | 'PENDING' | 'SENT'

const PAGE_SIZE = 20

const STATUS_LABELS: Record<ReminderStatus, string> = {
  PENDING: 'Pending',
  SENT: 'Sent',
  DISMISSED: 'Dismissed',
}

const STATUS_TONES: Record<ReminderStatus, 'brand' | 'neutral' | 'success' | 'warning'> = {
  PENDING: 'warning',
  SENT: 'success',
  DISMISSED: 'neutral',
}

function formatRemindAt(value: string): string {
  return new Date(value).toLocaleString(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  })
}

function ReminderIcon({ status }: { status: ReminderStatus }) {
  if (status === 'SENT') {
    return <CheckCircleIcon className="text-success size-5" weight="fill" aria-hidden />
  }
  if (status === 'PENDING') {
    return <ClockIcon className="text-brand-600 size-5" weight="fill" aria-hidden />
  }
  return <BellIcon className="text-muted-foreground size-5" aria-hidden />
}

export function ReminderPage() {
  const [reminders, setReminders] = useState<ReminderRecord[]>([])
  const [totalItems, setTotalItems] = useState(0)
  const [filter, setFilter] = useState<StatusFilter>('ALL')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [reload, setReload] = useState(0)
  const [dismissingId, setDismissingId] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError(null)

    listReminders(
      0,
      PAGE_SIZE,
      filter === 'ALL' ? undefined : filter,
    )
      .then((page) => {
        if (!active) {
          return
        }
        setReminders(page.content)
        setTotalItems(page.totalItems)
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load your reminders.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [filter, reload])

  async function handleDismiss(reminder: ReminderRecord) {
    setDismissingId(reminder.id)
    setActionError(null)
    try {
      await dismissReminder(reminder.id)
      setReminders((current) =>
        current.filter((item) => item.id !== reminder.id),
      )
      setTotalItems((current) => Math.max(0, current - 1))
    } catch (dismissError: unknown) {
      setActionError(
        getApiErrorMessage(dismissError, 'Unable to dismiss the reminder.'),
      )
    } finally {
      setDismissingId(null)
    }
  }

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-4xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Reminders</p>
          <h1 className="heading-4 text-balance">Stay ahead of every due date</h1>
          <p className="body-3 text-muted-foreground">
            Passage creates a reminder for each upcoming task and marks it sent
            when the day arrives. Dismiss one once you have handled it.
          </p>
        </header>

        <WeeklyDigestCard />

        <div className="flex flex-wrap items-end justify-between gap-3">
          <div className="space-y-1.5">
            <label htmlFor="reminder-filter" className="caption-2 text-muted-foreground">
              Show
            </label>
            <Select
              id="reminder-filter"
              className="w-44"
              value={filter}
              onChange={(event) => setFilter(event.target.value as StatusFilter)}
            >
              <option value="ALL">All reminders</option>
              <option value="PENDING">Pending</option>
              <option value="SENT">Sent</option>
            </Select>
          </div>
          {!loading && !error ? (
            <p className="caption-4 text-muted-foreground">
              {totalItems} {totalItems === 1 ? 'reminder' : 'reminders'}
            </p>
          ) : null}
        </div>

        {error ? (
          <div className="space-y-3">
            <Alert variant="destructive">{error}</Alert>
            <Button variant="outline" onClick={() => setReload((key) => key + 1)}>
              Try again
            </Button>
          </div>
        ) : null}

        {actionError ? <Alert variant="destructive">{actionError}</Alert> : null}

        {!error && loading ? (
          <div className="space-y-3">
            <Skeleton className="h-24 rounded-xl" />
            <Skeleton className="h-24 rounded-xl" />
            <Skeleton className="h-24 rounded-xl" />
          </div>
        ) : null}

        {!error && !loading && reminders.length === 0 ? (
          <EmptyState
            icon={<BellIcon />}
            title={
              filter === 'ALL'
                ? 'No reminders yet'
                : `No ${filter === 'PENDING' ? 'pending' : 'sent'} reminders`
            }
            description="Reminders appear automatically for tasks due in the next week. Create an application timeline to get started."
          />
        ) : null}

        {!error && !loading && reminders.length > 0 ? (
          <ul className="space-y-3">
            {reminders.map((reminder) => (
              <li key={reminder.id}>
                <Card>
                  <CardContent className="flex items-start gap-3">
                    <span className="mt-0.5 flex size-9 shrink-0 items-center justify-center rounded-lg bg-muted">
                      <ReminderIcon status={reminder.status} />
                    </span>

                    <div className="min-w-0 flex-1 space-y-2">
                      <p className="title-3">{reminder.message}</p>
                      <div className="flex flex-wrap items-center gap-2">
                        <Badge tone={STATUS_TONES[reminder.status]}>
                          {STATUS_LABELS[reminder.status]}
                        </Badge>
                        <Badge tone="neutral">
                          <PaperPlaneTiltIcon className="size-3.5" aria-hidden />
                          {reminder.channel === 'IN_APP' ? 'In app' : 'Email'}
                        </Badge>
                        <Badge tone="neutral">
                          <CalendarCheckIcon className="size-3.5" aria-hidden />
                          {reminder.appointmentId ? 'Appointment' : 'Task'}
                        </Badge>
                        <span className="caption-2 text-muted-foreground">
                          {reminder.status === 'SENT'
                            ? 'Sent'
                            : 'Due'}{' '}
                          <time dateTime={reminder.remindAt}>
                            {formatRemindAt(reminder.remindAt)}
                          </time>
                        </span>
                      </div>
                    </div>

                    <Button
                      variant="ghost"
                      size="sm"
                      className={cn(
                        'shrink-0',
                        dismissingId === reminder.id && 'opacity-50',
                      )}
                      disabled={dismissingId === reminder.id}
                      aria-label={`Dismiss reminder: ${reminder.message}`}
                      onClick={() => handleDismiss(reminder)}
                    >
                      <XIcon className="size-4" aria-hidden />
                      <span className="hidden sm:inline">Dismiss</span>
                    </Button>
                  </CardContent>
                </Card>
              </li>
            ))}
          </ul>
        ) : null}
      </section>
    </main>
  )
}
