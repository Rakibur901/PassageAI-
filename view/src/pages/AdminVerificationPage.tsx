import { MagnifyingGlassIcon } from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'

import { getApiErrorMessage } from '@/api/errors'
import { listVerifications, saveVerification } from '@/api/verifications'
import { Pager } from '@/components/admin/Pager'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState } from '@/components/ui/empty-state'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import { formatDateTime } from '@/lib/format'
import {
  dataTypeLabel,
  REFERENCE_DATA_TYPES,
  VERIFICATION_STATUSES,
} from '@/lib/reference-options'
import type { ReferenceDataType } from '@/types/dataSource'
import type { PageResponse } from '@/types/search'
import type { Verification } from '@/types/verification'

const PAGE_SIZE = 20

function checkedText(record: Verification): string {
  if (!record.verifiedAt) {
    return 'Nobody has checked this record yet.'
  }
  const date = formatDateTime(record.verifiedAt)
  return record.verifiedBy
    ? `Checked by ${record.verifiedBy}, ${date}`
    : `Last checked ${date}`
}

export function AdminVerificationPage() {
  const [type, setType] = useState<ReferenceDataType>('UNIVERSITY')
  const [page, setPage] = useState(0)
  const [searchInput, setSearchInput] = useState('')
  const [query, setQuery] = useState('')
  const [reload, setReload] = useState(0)

  const [data, setData] = useState<PageResponse<Verification> | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)
  const [busyId, setBusyId] = useState<string | null>(null)
  const [outdating, setOutdating] = useState<Verification | null>(null)
  const [notes, setNotes] = useState('')

  useEffect(() => {
    let active = true

    listVerifications(type, page, PAGE_SIZE, query)
      .then((result) => {
        if (active) {
          setData(result)
          setError(null)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load verification data.'),
          )
        }
      })

    return () => {
      active = false
    }
  }, [type, page, query, reload])

  function handleTypeChange(next: ReferenceDataType) {
    setType(next)
    setPage(0)
    setData(null)
  }

  function handleSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPage(0)
    setQuery(searchInput.trim())
  }

  async function save(
    record: Verification,
    status: 'VERIFIED' | 'OUTDATED',
    note: string | null,
  ) {
    setBusyId(record.targetId)
    setActionError(null)
    try {
      const saved = await saveVerification(
        record.targetType,
        record.targetId,
        status,
        note,
      )
      setData((current) =>
        current
          ? {
              ...current,
              content: current.content.map((item) =>
                item.targetId === saved.targetId ? saved : item,
              ),
            }
          : current,
      )
    } catch (saveError: unknown) {
      setActionError(
        getApiErrorMessage(saveError, 'Unable to save this check.'),
      )
    } finally {
      setBusyId(null)
      setOutdating(null)
      setNotes('')
    }
  }

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[720px] space-y-2">
          <p className="caption-3 text-brand-600">Admin</p>
          <h1 className="heading-4 text-balance">Verify reference data</h1>
          <p className="body-3 text-muted-foreground">
            Compare each record with its source and mark it verified or
            outdated. Checks expire on their own when they get too old.
          </p>
        </header>

        <div className="flex flex-wrap items-end gap-3">
          <div className="w-full sm:w-56">
            <FormField id="verification-type" label="Data type">
              <Select
                id="verification-type"
                value={type}
                onChange={(event) =>
                  handleTypeChange(event.target.value as ReferenceDataType)
                }
              >
                {REFERENCE_DATA_TYPES.map((option) => (
                  <option key={option} value={option}>
                    {dataTypeLabel(option)}
                  </option>
                ))}
              </Select>
            </FormField>
          </div>
          <form
            onSubmit={handleSearch}
            className="flex w-full max-w-sm items-center gap-2"
          >
            <Input
              value={searchInput}
              onChange={(event) => setSearchInput(event.target.value)}
              placeholder="Search by name"
              aria-label="Search records"
            />
            <Button type="submit" variant="outline">
              <MagnifyingGlassIcon className="size-4" />
              Search
            </Button>
          </form>
        </div>

        {actionError ? <Alert variant="destructive">{actionError}</Alert> : null}

        {error ? (
          <div className="space-y-3">
            <Alert variant="destructive">{error}</Alert>
            <Button
              variant="outline"
              onClick={() => setReload((key) => key + 1)}
            >
              Try again
            </Button>
          </div>
        ) : null}

        {!error && !data ? <Skeleton className="h-72 rounded-xl" /> : null}

        {!error && data?.content.length === 0 ? (
          <EmptyState
            title="No records found"
            description={
              query
                ? 'Nothing matches this search. Try another name.'
                : 'Add records on the admin dashboard or collect them from a source.'
            }
          />
        ) : null}

        {!error && data && data.content.length > 0 ? (
          <div className="space-y-4">
            <ul className="space-y-3">
              {data.content.map((record) => {
                const status = VERIFICATION_STATUSES[record.status]
                return (
                  <li
                    key={record.targetId}
                    className="bg-card flex flex-wrap items-start justify-between gap-4 rounded-xl border border-border/80 p-4"
                  >
                    <div className="min-w-0 flex-1 basis-72 space-y-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <p className="title-3">{record.label}</p>
                        <Badge tone={status.tone}>{status.label}</Badge>
                      </div>
                      <p className="caption-2 text-muted-foreground">
                        {checkedText(record)}
                      </p>
                      {record.notes ? (
                        <p className="caption-2">{record.notes}</p>
                      ) : null}
                      <p className="caption-2 text-muted-foreground break-all">
                        {record.sourceUrl ? (
                          <>
                            Source:{' '}
                            <a
                              href={record.sourceUrl}
                              target="_blank"
                              rel="noreferrer"
                              className="text-brand-700 underline"
                            >
                              {record.sourceName}
                            </a>
                            {record.sourceLastRetrievedAt
                              ? `, last retrieved ${formatDateTime(record.sourceLastRetrievedAt)}`
                              : ''}
                          </>
                        ) : (
                          'Source: entered by an admin'
                        )}
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-2">
                      <Button
                        size="sm"
                        disabled={busyId !== null}
                        onClick={() => save(record, 'VERIFIED', null)}
                      >
                        Mark verified
                      </Button>
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={busyId !== null}
                        onClick={() => setOutdating(record)}
                      >
                        Mark outdated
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
          </div>
        ) : null}
      </section>

      {outdating ? (
        <Dialog
          title="Mark as outdated"
          description={outdating.label}
          onClose={() => setOutdating(null)}
          className="max-w-md"
          footer={
            <>
              <Button
                variant="outline"
                disabled={busyId !== null}
                onClick={() => setOutdating(null)}
              >
                Cancel
              </Button>
              <Button
                disabled={busyId !== null}
                onClick={() => save(outdating, 'OUTDATED', notes || null)}
              >
                Mark outdated
              </Button>
            </>
          }
        >
          <FormField id="verification-notes" label="What is wrong? (optional)">
            <Textarea
              id="verification-notes"
              rows={3}
              maxLength={500}
              value={notes}
              onChange={(event) => setNotes(event.target.value)}
            />
          </FormField>
        </Dialog>
      ) : null}
    </main>
  )
}
