import {
  CalendarPlusIcon,
  CheckCircleIcon,
  ClockIcon,
  ListChecksIcon,
  WarningCircleIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import {
  getApplicationProgress,
  listApplications,
  updateTaskStatus,
  type EditableTaskStatus,
} from '@/api/applications'
import { getApiErrorMessage } from '@/api/errors'
import { ApplicationStatusPanel } from '@/components/applications/ApplicationStatusPanel'
import { TimelineTaskList } from '@/components/applications/TimelineTaskList'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader } from '@/components/ui/card'
import { EmptyState } from '@/components/ui/empty-state'
import { Progress } from '@/components/ui/progress'
import { Skeleton } from '@/components/ui/skeleton'
import {
  applicationStatusLabel,
  applicationStatusTone,
} from '@/lib/application-options'
import { formatDate } from '@/lib/format'
import { exportTasksToIcs } from '@/lib/ics'
import { cn } from '@/lib/utils'
import type {
  ApplicationProgress,
  ApplicationSummary,
} from '@/types/application'

const APPLICATION_PAGE_SIZE = 20

interface ProgressCountProps {
  icon: typeof CheckCircleIcon
  label: string
  value: number
  tone: 'success' | 'brand' | 'warning'
}

const COUNT_TONES: Record<ProgressCountProps['tone'], string> = {
  success: 'bg-success-soft text-success',
  brand: 'bg-brand-50 text-brand-600',
  warning: 'bg-destructive/5 text-destructive',
}

function ProgressCount({ icon: Icon, label, value, tone }: ProgressCountProps) {
  return (
    <div className="bg-card flex items-center gap-3 rounded-xl border border-border/80 p-4">
      <span
        className={cn('flex size-9 items-center justify-center rounded-lg', COUNT_TONES[tone])}
      >
        <Icon className="size-5" weight="fill" aria-hidden />
      </span>
      <div className="min-w-0">
        <p className="title-3">{value}</p>
        <p className="caption-3 text-muted-foreground">{label}</p>
      </div>
    </div>
  )
}

export function ApplicationTrackingPage() {
  const [applications, setApplications] = useState<ApplicationSummary[]>([])
  const [listLoading, setListLoading] = useState(true)
  const [listError, setListError] = useState<string | null>(null)
  const [listReload, setListReload] = useState(0)

  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [progress, setProgress] = useState<ApplicationProgress | null>(null)
  const [progressLoading, setProgressLoading] = useState(false)
  const [progressError, setProgressError] = useState<string | null>(null)
  const [progressReload, setProgressReload] = useState(0)

  const [actionError, setActionError] = useState<string | null>(null)
  const [updatingTaskId, setUpdatingTaskId] = useState<string | null>(null)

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
      setProgress(null)
      return
    }

    let active = true
    setProgressLoading(true)
    setProgressError(null)

    getApplicationProgress(selectedId)
      .then((next) => {
        if (active) {
          setProgress(next)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setProgressError(
            getApiErrorMessage(loadError, 'Unable to load application progress.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setProgressLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [selectedId, progressReload])

  const selectedSummary =
    applications.find((application) => application.id === selectedId) ?? null

  /** Keeps the open application and its row in the list in step. */
  function applyProgress(next: ApplicationProgress) {
    setProgress(next)
    setApplications((current) =>
      current.map((application) =>
        application.id === next.applicationId
          ? {
              ...application,
              status: next.status,
              progressPercent: next.progressPercent,
              taskCount: next.taskCount,
              completedTaskCount: next.completedTaskCount,
              submittedAt: next.submittedAt,
            }
          : application,
      ),
    )
  }

  async function handleStatusChange(
    taskId: string,
    status: EditableTaskStatus,
  ) {
    if (!selectedId) {
      return
    }
    setUpdatingTaskId(taskId)
    setActionError(null)
    try {
      await updateTaskStatus(taskId, status)
      const next = await getApplicationProgress(selectedId)
      applyProgress(next)
    } catch (updateError: unknown) {
      setActionError(
        getApiErrorMessage(updateError, 'Unable to update the task status.'),
      )
    } finally {
      setUpdatingTaskId(null)
    }
  }

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Progress tracking</p>
          <h1 className="heading-4 text-balance">Track every task to submission</h1>
          <p className="body-3 text-muted-foreground">
            Move tasks between to do, in progress and done. Progress and overdue
            counts are calculated by the backend, so they stay accurate.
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
            icon={<ListChecksIcon />}
            title="No applications to track"
            description="Create an application on the Timeline page first. Its tasks will appear here for tracking."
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
                        onClick={() => setSelectedId(application.id)}
                        className={cn(
                          'w-full rounded-xl border p-4 text-left transition-colors duration-300 ease-brand outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
                          active
                            ? 'border-brand-300 bg-brand-50'
                            : 'border-border/80 bg-card hover:border-brand-200 hover:bg-brand-50/40',
                        )}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div className="min-w-0 space-y-1">
                            <p className="title-3 truncate">
                              {application.universityName}
                            </p>
                            <p className="caption-2 text-muted-foreground truncate">
                              {application.programName}
                            </p>
                          </div>
                          <Badge tone={applicationStatusTone(application.status)}>
                            {applicationStatusLabel(application.status)}
                          </Badge>
                        </div>
                        <div className="mt-3 space-y-1.5">
                          <Progress value={application.progressPercent} />
                          <p className="caption-2 text-muted-foreground">
                            {application.completedTaskCount} of{' '}
                            {application.taskCount} tasks done
                          </p>
                        </div>
                      </button>
                    </li>
                  )
                })}
              </ul>
            </div>

            <div className="space-y-4">
              {actionError ? (
                <Alert variant="destructive">{actionError}</Alert>
              ) : null}

              {progressError ? (
                <div className="space-y-3">
                  <Alert variant="destructive">{progressError}</Alert>
                  <Button
                    variant="outline"
                    onClick={() => setProgressReload((key) => key + 1)}
                  >
                    Try again
                  </Button>
                </div>
              ) : null}

              {!progressError && progressLoading ? (
                <Skeleton className="h-64 rounded-xl" />
              ) : null}

              {!progressError && !progressLoading && progress && selectedSummary ? (
                <Card>
                  <CardHeader>
                    <div className="flex flex-wrap items-start justify-between gap-3">
                      <div className="space-y-1">
                        <h2 className="title-1">{selectedSummary.universityName}</h2>
                        <p className="caption-2 text-muted-foreground">
                          {selectedSummary.programName} · {selectedSummary.targetIntake}
                        </p>
                      </div>
                      <Badge tone={applicationStatusTone(progress.status)}>
                        {applicationStatusLabel(progress.status)}
                      </Badge>
                    </div>
                  </CardHeader>

                  <CardContent className="space-y-5">
                    <ApplicationStatusPanel
                      key={progress.applicationId}
                      progress={progress}
                      onChanged={applyProgress}
                    />

                    <div className="space-y-2">
                      <div className="flex items-center justify-between gap-3">
                        <p className="caption-2 text-muted-foreground">
                          {progress.completedTaskCount} of {progress.taskCount} tasks
                          complete
                        </p>
                        <p className="title-4">{progress.progressPercent}%</p>
                      </div>
                      <Progress value={progress.progressPercent} />
                    </div>

                    <div className="grid gap-3 sm:grid-cols-3">
                      <ProgressCount
                        icon={CheckCircleIcon}
                        label="Completed"
                        value={progress.completedTaskCount}
                        tone="success"
                      />
                      <ProgressCount
                        icon={ClockIcon}
                        label="In progress"
                        value={progress.inProgressTaskCount}
                        tone="brand"
                      />
                      <ProgressCount
                        icon={WarningCircleIcon}
                        label="Overdue"
                        value={progress.overdueTaskCount}
                        tone="warning"
                      />
                    </div>

                    {progress.nextTask && progress.nextStatuses.length > 0 ? (
                      <div className="bg-sand-50 rounded-lg border border-border/70 p-4">
                        <p className="caption-3 text-brand-600">Next up</p>
                        <p className="title-3 mt-1">{progress.nextTask.title}</p>
                        <p className="caption-2 text-muted-foreground">
                          Due {formatDate(progress.nextTask.dueDate)}
                        </p>
                      </div>
                    ) : null}

                    <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border/70 pt-4">
                      <p className="title-3">{progress.tasks.length} tasks</p>
                      {progress.tasks.some((t) => t.status !== 'DONE') ? (
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          onClick={() =>
                            exportTasksToIcs(
                              selectedSummary
                                ? `${selectedSummary.universityName} - ${selectedSummary.programName}`
                                : 'Application',
                              progress.tasks,
                            )
                          }
                        >
                          <CalendarPlusIcon className="size-4" aria-hidden />
                          Export .ics
                        </Button>
                      ) : null}
                    </div>

                    {progress.tasks.length > 0 ? (
                      <TimelineTaskList
                        tasks={progress.tasks}
                        onStatusChange={handleStatusChange}
                        updatingTaskId={updatingTaskId}
                      />
                    ) : (
                      <EmptyState
                        icon={<ListChecksIcon />}
                        title="No tasks yet"
                        description="Generate the timeline for this application to build its checklist."
                        action={
                          <Button asChild variant="outline">
                            <Link to="/timeline">Generate timeline</Link>
                          </Button>
                        }
                      />
                    )}
                  </CardContent>
                </Card>
              ) : null}
            </div>
          </div>
        ) : null}
      </section>
    </main>
  )
}
