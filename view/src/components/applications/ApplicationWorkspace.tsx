import { ListChecksIcon } from '@phosphor-icons/react'
import { useEffect, useState, type ReactNode } from 'react'
import { Link } from 'react-router-dom'

import { listApplications } from '@/api/applications'
import { getApiErrorMessage } from '@/api/errors'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { EmptyState } from '@/components/ui/empty-state'
import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'
import type { ApplicationSummary } from '@/types/application'

const APPLICATION_PAGE_SIZE = 20

interface ApplicationWorkspaceProps {
  /** Why this page needs an application, shown when there are none. */
  emptyDescription: string
  /** Rendered beside the list. Remounted when another application is picked. */
  children: (application: ApplicationSummary) => ReactNode
}

/**
 * Application list on the left, one application's content on the right. Owns
 * the loading, error and empty states of the list so pages only handle theirs.
 */
export function ApplicationWorkspace({
  emptyDescription,
  children,
}: ApplicationWorkspaceProps) {
  const [applications, setApplications] = useState<ApplicationSummary[] | null>(
    null,
  )
  const [error, setError] = useState<string | null>(null)
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let active = true

    listApplications(0, APPLICATION_PAGE_SIZE)
      .then((page) => {
        if (active) {
          setApplications(page.content)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load your applications.'),
          )
        }
      })

    return () => {
      active = false
    }
  }, [reload])

  if (error) {
    return (
      <div className="space-y-3">
        <Alert variant="destructive">{error}</Alert>
        <Button
          variant="outline"
          onClick={() => {
            setError(null)
            setReload((key) => key + 1)
          }}
        >
          Try again
        </Button>
      </div>
    )
  }

  if (!applications) {
    return (
      <div className="grid gap-6 lg:grid-cols-[320px_1fr]" aria-busy>
        <Skeleton className="h-64 rounded-xl" />
        <Skeleton className="h-96 rounded-xl" />
      </div>
    )
  }

  const selected =
    applications.find((application) => application.id === selectedId) ??
    applications[0]

  if (!selected) {
    return (
      <EmptyState
        icon={<ListChecksIcon />}
        title="No applications yet"
        description={emptyDescription}
        action={
          <Button asChild variant="outline">
            <Link to="/timeline">Create an application</Link>
          </Button>
        }
      />
    )
  }

  return (
    <div className="grid gap-6 lg:grid-cols-[320px_1fr] lg:items-start">
      <div className="space-y-2">
        <p className="caption-4 text-muted-foreground">
          {applications.length}{' '}
          {applications.length === 1 ? 'application' : 'applications'}
        </p>
        <ul className="space-y-2">
          {applications.map((application) => {
            const active = application.id === selected.id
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

      <div key={selected.id} className="min-w-0 space-y-4">
        {children(selected)}
      </div>
    </div>
  )
}
