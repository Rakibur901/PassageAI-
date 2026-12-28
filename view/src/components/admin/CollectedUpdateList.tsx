import { useEffect, useState } from 'react'

import {
  listCollectedUpdates,
  reviewCollectedUpdate,
} from '@/api/dataSources'
import { getApiErrorMessage } from '@/api/errors'
import { Pager } from '@/components/admin/Pager'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { EmptyState } from '@/components/ui/empty-state'
import { Skeleton } from '@/components/ui/skeleton'
import { formatDateTime } from '@/lib/format'
import { dataTypeLabel, fieldLabel } from '@/lib/reference-options'
import type { CollectedUpdate } from '@/types/dataSource'
import type { PageResponse } from '@/types/search'

const PAGE_SIZE = 10

interface CollectedUpdateListProps {
  /** Changes when a collection run may have queued new updates. */
  refreshKey: number
  onReviewed: () => void
}

export function CollectedUpdateList({
  refreshKey,
  onReviewed,
}: CollectedUpdateListProps) {
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<CollectedUpdate> | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)
  const [busyId, setBusyId] = useState<string | null>(null)

  useEffect(() => {
    let active = true

    listCollectedUpdates(page, PAGE_SIZE)
      .then((result) => {
        if (!active) {
          return
        }
        if (result.content.length === 0 && page > 0) {
          setPage(page - 1)
          return
        }
        setData(result)
        setError(null)
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load collected updates.'),
          )
        }
      })

    return () => {
      active = false
    }
  }, [page, refreshKey])

  async function review(update: CollectedUpdate, approved: boolean) {
    setBusyId(update.id)
    setActionError(null)
    try {
      await reviewCollectedUpdate(update.id, approved)
      onReviewed()
    } catch (reviewError: unknown) {
      setActionError(
        getApiErrorMessage(reviewError, 'Unable to save this decision.'),
      )
    } finally {
      setBusyId(null)
    }
  }

  if (error) {
    return (
      <div className="space-y-3">
        <Alert variant="destructive">{error}</Alert>
        <Button variant="outline" onClick={onReviewed}>
          Try again
        </Button>
      </div>
    )
  }

  if (!data) {
    return <Skeleton className="h-40 rounded-xl" />
  }

  if (data.content.length === 0) {
    return (
      <EmptyState
        title="Nothing to review"
        description="New and changed records from your sources wait here until you approve them."
      />
    )
  }

  return (
    <div className="space-y-3">
      {actionError ? <Alert variant="destructive">{actionError}</Alert> : null}

      <ul className="space-y-3">
        {data.content.map((update) => (
          <li
            key={update.id}
            className="bg-card space-y-3 rounded-xl border border-border/80 p-4"
          >
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div className="min-w-0 space-y-1">
                <p className="title-3">{update.label}</p>
                <p className="caption-2 text-muted-foreground">
                  {dataTypeLabel(update.dataType)} from {update.sourceName},{' '}
                  {formatDateTime(update.collectedAt)}
                </p>
              </div>
              <Badge tone={update.newRecord ? 'success' : 'brand'}>
                {update.newRecord ? 'New record' : 'Change'}
              </Badge>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="caption-3 text-muted-foreground">
                    <th className="py-1 pr-4 font-semibold">Field</th>
                    {update.newRecord ? null : (
                      <th className="py-1 pr-4 font-semibold">Now</th>
                    )}
                    <th className="py-1 font-semibold">
                      {update.newRecord ? 'Value' : 'Proposed'}
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {update.changes.map((change) => (
                    <tr
                      key={change.field}
                      className="border-t border-border/60 align-top"
                    >
                      <td className="py-1.5 pr-4 whitespace-nowrap">
                        {fieldLabel(change.field)}
                      </td>
                      {update.newRecord ? null : (
                        <td className="text-muted-foreground py-1.5 pr-4 break-words">
                          {change.current ?? 'Empty'}
                        </td>
                      )}
                      <td className="py-1.5 break-words">
                        {change.proposed ?? 'Empty'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="flex gap-2">
              <Button
                size="sm"
                disabled={busyId !== null}
                onClick={() => review(update, true)}
              >
                Approve
              </Button>
              <Button
                size="sm"
                variant="outline"
                disabled={busyId !== null}
                onClick={() => review(update, false)}
              >
                Reject
              </Button>
            </div>
          </li>
        ))}
      </ul>

      <Pager
        page={data.page}
        totalPages={data.totalPages}
        onPageChange={setPage}
      />
    </div>
  )
}
