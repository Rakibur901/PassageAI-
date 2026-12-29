import { useState } from 'react'
import { Link } from 'react-router-dom'

import { updateApplicationStatus } from '@/api/applications'
import { getApiErrorMessage } from '@/api/errors'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import {
  applicationStatusAction,
  applicationStatusLabel,
} from '@/lib/application-options'
import { formatDateTime } from '@/lib/format'
import type {
  ApplicationProgress,
  ApplicationStatus,
} from '@/types/application'

interface ApplicationStatusPanelProps {
  progress: ApplicationProgress
  onChanged: (progress: ApplicationProgress) => void
}

/**
 * Records the next step of an application. The backend sends the steps that are
 * allowed, and a step cannot be undone, so each one is confirmed first.
 */
export function ApplicationStatusPanel({
  progress,
  onChanged,
}: ApplicationStatusPanelProps) {
  const [pending, setPending] = useState<ApplicationStatus | null>(null)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)

  function close() {
    if (!saving) {
      setPending(null)
      setError(null)
    }
  }

  async function confirm(status: ApplicationStatus) {
    setSaving(true)
    setError(null)
    try {
      onChanged(await updateApplicationStatus(progress.applicationId, status))
      setPending(null)
    } catch (updateError: unknown) {
      setError(
        getApiErrorMessage(updateError, 'Unable to update the application.'),
      )
    } finally {
      setSaving(false)
    }
  }

  const beforeSubmission = progress.nextStatuses.includes('SUBMITTED')

  return (
    <div className="bg-card space-y-3 rounded-lg border border-border/80 p-4">
      <div className="space-y-1">
        <p className="title-3">
          {progress.nextStatuses.length > 0
            ? 'Record the next step'
            : `This application is closed: ${applicationStatusLabel(progress.status).toLowerCase()}`}
        </p>
        {progress.submittedAt ? (
          <p className="caption-2 text-muted-foreground">
            Submitted {formatDateTime(progress.submittedAt)}
          </p>
        ) : null}
        {beforeSubmission ? (
          <p className="caption-2 text-muted-foreground">
            Submit on the university site first.{' '}
            <Link to="/readiness-review" className="text-brand-700 underline">
              Run the final review
            </Link>{' '}
            to see what is still missing.
          </p>
        ) : null}
      </div>

      {progress.nextStatuses.length > 0 ? (
        <div className="flex flex-wrap gap-2">
          {progress.nextStatuses.map((status) => (
            <Button
              key={status}
              size="sm"
              variant={status === 'REJECTED' ? 'outline' : 'default'}
              onClick={() => setPending(status)}
            >
              {applicationStatusAction(status)}
            </Button>
          ))}
        </div>
      ) : null}

      {pending ? (
        <Dialog
          title={applicationStatusAction(pending)}
          onClose={close}
          className="max-w-md"
          footer={
            <>
              <Button variant="outline" onClick={close} disabled={saving}>
                Cancel
              </Button>
              <Button onClick={() => void confirm(pending)} disabled={saving}>
                {saving ? 'Saving' : 'Confirm'}
              </Button>
            </>
          }
        >
          <div className="space-y-3">
            <p className="body-3">
              The status changes from {applicationStatusLabel(progress.status)}{' '}
              to {applicationStatusLabel(pending)}. You cannot undo this.
            </p>
            {error ? <Alert variant="destructive">{error}</Alert> : null}
          </div>
        </Dialog>
      ) : null}
    </div>
  )
}
