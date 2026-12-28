import { useEffect, useState, type FormEvent, type ReactNode } from 'react'

import { updateTaskStatus, type EditableTaskStatus } from '@/api/applications'
import { getApiErrorMessage } from '@/api/errors'
import { TimelineTaskList } from '@/components/applications/TimelineTaskList'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader } from '@/components/ui/card'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Progress } from '@/components/ui/progress'
import { Skeleton } from '@/components/ui/skeleton'
import type { TravelPlan } from '@/types/travelPlan'

interface TravelPlanPanelProps {
  applicationId: string
  dateLabel: string
  /** Shown until the first save. */
  intro: string
  load: (applicationId: string) => Promise<TravelPlan>
  save: (applicationId: string, date: string) => Promise<TravelPlan>
  /** The saved date, or the best starting point for the date field. */
  dateOf: (plan: TravelPlan) => string | null
  /** Extra content under the checklist. */
  children?: (plan: TravelPlan) => ReactNode
}

/** Date form plus checklist, shared by the departure and arrival pages. */
export function TravelPlanPanel({
  applicationId,
  dateLabel,
  intro,
  load,
  save,
  dateOf,
  children,
}: TravelPlanPanelProps) {
  const [plan, setPlan] = useState<TravelPlan | null>(null)
  const [date, setDate] = useState('')
  const [loadError, setLoadError] = useState<string | null>(null)
  const [reload, setReload] = useState(0)
  const [actionError, setActionError] = useState<string | null>(null)
  const [isSaving, setIsSaving] = useState(false)
  const [updatingTaskId, setUpdatingTaskId] = useState<string | null>(null)

  useEffect(() => {
    let active = true

    load(applicationId)
      .then((data) => {
        if (active) {
          setPlan(data)
          setDate(dateOf(data) ?? '')
        }
      })
      .catch((error: unknown) => {
        if (active) {
          setLoadError(getApiErrorMessage(error, 'Unable to load this plan.'))
        }
      })

    return () => {
      active = false
    }
  }, [applicationId, load, dateOf, reload])

  async function handleSave(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setIsSaving(true)
    setActionError(null)
    try {
      setPlan(await save(applicationId, date))
    } catch (error: unknown) {
      setActionError(getApiErrorMessage(error, 'Unable to save this plan.'))
    } finally {
      setIsSaving(false)
    }
  }

  async function handleStatusChange(
    taskId: string,
    status: EditableTaskStatus,
  ) {
    setUpdatingTaskId(taskId)
    setActionError(null)
    try {
      await updateTaskStatus(taskId, status)
      setPlan(await load(applicationId))
    } catch (error: unknown) {
      setActionError(getApiErrorMessage(error, 'Unable to update the task.'))
    } finally {
      setUpdatingTaskId(null)
    }
  }

  if (loadError) {
    return (
      <div className="space-y-3">
        <Alert variant="destructive">{loadError}</Alert>
        <Button
          variant="outline"
          onClick={() => {
            setLoadError(null)
            setReload((key) => key + 1)
          }}
        >
          Try again
        </Button>
      </div>
    )
  }

  if (!plan) {
    return (
      <div className="space-y-4" aria-busy>
        <Skeleton className="h-44 rounded-xl" />
        <Skeleton className="h-72 rounded-xl" />
      </div>
    )
  }

  const created = plan.taskCount > 0

  return (
    <>
      <Card>
        <CardHeader>
          <h2 className="title-1">{plan.universityName}</h2>
          <p className="caption-2 text-muted-foreground">
            {plan.city}, {plan.country}
          </p>
        </CardHeader>
        <CardContent className="space-y-5">
          {created ? (
            <div className="space-y-2">
              <div className="flex items-center justify-between gap-3">
                <p className="caption-2 text-muted-foreground">
                  {plan.completedTaskCount} of {plan.taskCount} tasks done
                </p>
                <p className="title-4">{plan.progressPercent}%</p>
              </div>
              <Progress value={plan.progressPercent} />
            </div>
          ) : (
            <p className="body-3 text-muted-foreground">{intro}</p>
          )}

          <form
            onSubmit={handleSave}
            className="flex flex-wrap items-end gap-3"
          >
            <div className="w-full sm:w-56">
              <FormField id="travel-date" label={dateLabel}>
                <Input
                  id="travel-date"
                  type="date"
                  required
                  value={date}
                  onChange={(event) => setDate(event.target.value)}
                />
              </FormField>
            </div>
            <Button
              type="submit"
              variant={created ? 'outline' : 'default'}
              disabled={isSaving}
            >
              {isSaving
                ? 'Saving…'
                : created
                  ? 'Move plan to this date'
                  : 'Create plan'}
            </Button>
          </form>

          {actionError ? (
            <Alert variant="destructive">{actionError}</Alert>
          ) : null}
        </CardContent>
      </Card>

      {created ? (
        <TimelineTaskList
          tasks={plan.tasks}
          onStatusChange={handleStatusChange}
          updatingTaskId={updatingTaskId}
        />
      ) : null}

      {children?.(plan)}
    </>
  )
}
