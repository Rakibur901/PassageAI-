import { PlusIcon } from '@phosphor-icons/react'
import { useEffect, useState } from 'react'

import { collectSource, deleteSource, listSources } from '@/api/dataSources'
import { getApiErrorMessage } from '@/api/errors'
import { CollectedUpdateList } from '@/components/admin/CollectedUpdateList'
import { Pager } from '@/components/admin/Pager'
import { SourceFormDialog } from '@/components/admin/SourceFormDialog'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState } from '@/components/ui/empty-state'
import { Skeleton } from '@/components/ui/skeleton'
import { formatDateTime } from '@/lib/format'
import { dataTypeLabel, SOURCE_STATUSES } from '@/lib/reference-options'
import type { CollectionResult, ReferenceSource } from '@/types/dataSource'
import type { PageResponse } from '@/types/search'

const PAGE_SIZE = 10

function resultSummary(name: string, result: CollectionResult): string {
  const parts = [
    `${result.waitingForReview} waiting for review`,
    `${result.unchanged} unchanged`,
  ]
  if (result.previouslyRejected > 0) {
    parts.push(`${result.previouslyRejected} rejected before`)
  }
  if (result.invalid > 0) {
    parts.push(`${result.invalid} invalid and skipped`)
  }
  return `${name}: ${result.received} records received. ${parts.join(', ')}.`
}

export function AdminSourcesPage() {
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<ReferenceSource> | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)

  const [form, setForm] = useState<{ source: ReferenceSource | null } | null>(
    null,
  )
  const [deleting, setDeleting] = useState<ReferenceSource | null>(null)
  const [busyId, setBusyId] = useState<string | null>(null)
  const [message, setMessage] = useState<{
    text: string
    failed: boolean
  } | null>(null)

  useEffect(() => {
    let active = true

    listSources(page, PAGE_SIZE)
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
          setError(getApiErrorMessage(loadError, 'Unable to load sources.'))
        }
      })

    return () => {
      active = false
    }
  }, [page, refreshKey])

  function refresh() {
    setRefreshKey((key) => key + 1)
  }

  async function handleCollect(source: ReferenceSource) {
    setBusyId(source.id)
    setMessage(null)
    try {
      const result = await collectSource(source.id)
      setMessage({ text: resultSummary(source.name, result), failed: false })
    } catch (collectError: unknown) {
      setMessage({
        text: `${source.name}: ${getApiErrorMessage(collectError, 'Collection failed.')}`,
        failed: true,
      })
    } finally {
      setBusyId(null)
      refresh()
    }
  }

  async function handleDelete() {
    if (!deleting) {
      return
    }
    setBusyId(deleting.id)
    setMessage(null)
    try {
      await deleteSource(deleting.id)
    } catch (deleteError: unknown) {
      setMessage({
        text: getApiErrorMessage(deleteError, 'Unable to delete this source.'),
        failed: true,
      })
    } finally {
      setBusyId(null)
      setDeleting(null)
      refresh()
    }
  }

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-10 px-4 py-10 sm:px-6">
        <header className="max-w-[720px] space-y-2">
          <p className="caption-3 text-brand-600">Admin</p>
          <h1 className="heading-4 text-balance">Data sources</h1>
          <p className="body-3 text-muted-foreground">
            Sources are collected on a schedule. Nothing reaches applicants
            until you approve it below.
          </p>
        </header>

        <section className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="title-1">Sources</h2>
            <Button onClick={() => setForm({ source: null })}>
              <PlusIcon className="size-4" />
              New source
            </Button>
          </div>

          {message ? (
            <Alert variant={message.failed ? 'destructive' : 'success'}>
              {message.text}
            </Alert>
          ) : null}

          {error ? (
            <div className="space-y-3">
              <Alert variant="destructive">{error}</Alert>
              <Button variant="outline" onClick={refresh}>
                Try again
              </Button>
            </div>
          ) : null}

          {!error && !data ? <Skeleton className="h-40 rounded-xl" /> : null}

          {!error && data?.content.length === 0 ? (
            <EmptyState
              title="No sources yet"
              description="Add a web address that returns a JSON list of universities, scholarships, occupations, hospitals or visa requirements."
            />
          ) : null}

          {!error && data && data.content.length > 0 ? (
            <>
              <ul className="space-y-3">
                {data.content.map((source) => {
                  const status = SOURCE_STATUSES[source.status]
                  return (
                    <li
                      key={source.id}
                      className="bg-card flex flex-wrap items-start justify-between gap-4 rounded-xl border border-border/80 p-4"
                    >
                      <div className="min-w-0 flex-1 basis-72 space-y-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <p className="title-3">{source.name}</p>
                          <Badge tone={status.tone}>{status.label}</Badge>
                          <Badge tone="neutral">
                            {dataTypeLabel(source.dataType)}
                          </Badge>
                        </div>
                        <p className="caption-2 text-muted-foreground break-all">
                          {source.url}
                        </p>
                        <p className="caption-2 text-muted-foreground">
                          {source.lastRetrievedAt
                            ? `Last collected ${formatDateTime(source.lastRetrievedAt)}`
                            : 'Not collected yet'}
                          {source.refreshIntervalDays === 1
                            ? ', every day'
                            : `, every ${source.refreshIntervalDays} days`}
                          {`, ${source.pendingUpdateCount} waiting for review`}
                        </p>
                        {source.lastError ? (
                          <p className="caption-2 text-destructive">
                            {source.lastError}
                          </p>
                        ) : null}
                      </div>
                      <div className="flex flex-wrap gap-2">
                        <Button
                          size="sm"
                          disabled={busyId !== null}
                          onClick={() => handleCollect(source)}
                        >
                          {busyId === source.id ? 'Working…' : 'Collect now'}
                        </Button>
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={busyId !== null}
                          onClick={() => setForm({ source })}
                        >
                          Edit
                        </Button>
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={busyId !== null}
                          onClick={() => setDeleting(source)}
                        >
                          Delete
                        </Button>
                      </div>
                    </li>
                  )
                })}
              </ul>
              <Pager
                page={data.page}
                totalPages={data.totalPages}
                onPageChange={setPage}
              />
            </>
          ) : null}
        </section>

        <section className="space-y-4">
          <h2 className="title-1">Waiting for review</h2>
          <CollectedUpdateList refreshKey={refreshKey} onReviewed={refresh} />
        </section>
      </section>

      {form ? (
        <SourceFormDialog
          source={form.source}
          onClose={() => setForm(null)}
          onSaved={() => {
            setForm(null)
            refresh()
          }}
        />
      ) : null}

      {deleting ? (
        <Dialog
          title="Delete source?"
          onClose={() => setDeleting(null)}
          className="max-w-md"
          footer={
            <>
              <Button
                variant="outline"
                disabled={busyId !== null}
                onClick={() => setDeleting(null)}
              >
                Cancel
              </Button>
              <Button
                variant="destructive"
                disabled={busyId !== null}
                onClick={handleDelete}
              >
                Delete
              </Button>
            </>
          }
        >
          <p className="body-3 text-muted-foreground">
            “{deleting.name}” and its updates waiting for review will be
            removed. Data you already approved stays.
          </p>
        </Dialog>
      ) : null}
    </main>
  )
}
