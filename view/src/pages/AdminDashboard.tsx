import {
  MagnifyingGlassIcon,
  PlusIcon,
  XIcon,
} from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'

import {
  deleteReference,
  getAdminStats,
  listReference,
  type AdminResource,
} from '@/api/admin'
import { getApiErrorMessage } from '@/api/errors'
import { AdminRecordForm } from '@/components/admin/AdminRecordForm'
import { AdminResourceTable } from '@/components/admin/AdminResourceTable'
import {
  RESOURCE_CONFIGS,
  RESOURCE_LIST,
  type Lookups,
} from '@/components/admin/resource-config'
import { UsageOverview } from '@/components/admin/UsageOverview'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'
import type { AdminStats, PageResponse, ReferenceRecord } from '@/types/reference'

const PAGE_SIZE = 20

const EMPTY_LOOKUPS: Lookups = { universities: [], hospitals: [] }

const statCards: { resource: AdminResource; label: string }[] = [
  { resource: 'universities', label: 'Universities' },
  { resource: 'programs', label: 'Programs' },
  { resource: 'scholarships', label: 'Scholarships' },
  { resource: 'occupations', label: 'Occupations' },
  { resource: 'hospitals', label: 'Hospitals' },
  { resource: 'departments', label: 'Departments' },
  { resource: 'visa-requirements', label: 'Visa rules' },
]

function statValue(stats: AdminStats | null, resource: AdminResource): number | undefined {
  if (!stats) {
    return undefined
  }
  if (resource === 'visa-requirements') {
    return stats.visaRequirements
  }
  return stats[resource]
}

export function AdminDashboard() {
  const [activeResource, setActiveResource] = useState<AdminResource>('universities')
  const config = RESOURCE_CONFIGS[activeResource]

  const [page, setPage] = useState(0)
  const [searchInput, setSearchInput] = useState('')
  const [query, setQuery] = useState('')
  const [data, setData] = useState<PageResponse<ReferenceRecord> | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  const [stats, setStats] = useState<AdminStats | null>(null)
  const [lookups, setLookups] = useState<Lookups>(EMPTY_LOOKUPS)

  const [isFormOpen, setIsFormOpen] = useState(false)
  const [editing, setEditing] = useState<ReferenceRecord | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<ReferenceRecord | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    setIsLoading(true)
    setError(null)

    listReference(config.key, page, PAGE_SIZE, query)
      .then((result) => {
        if (active) {
          setData(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load reference data.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setIsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [config.key, page, query, reloadKey])

  useEffect(() => {
    let active = true

    getAdminStats()
      .then((result) => {
        if (active) {
          setStats(result)
        }
      })
      .catch(() => {
        // The counts are a convenience; the table still works without them.
      })

    return () => {
      active = false
    }
  }, [reloadKey])

  useEffect(() => {
    let active = true

    Promise.all([
      listReference('universities', 0, 100),
      listReference('hospitals', 0, 100),
    ])
      .then(([universities, hospitals]) => {
        if (active) {
          setLookups({
            universities: universities.content.map((row) => ({
              value: String(row.id),
              label: String(row.name ?? row.id),
            })),
            hospitals: hospitals.content.map((row) => ({
              value: String(row.id),
              label: String(row.name ?? row.id),
            })),
          })
        }
      })
      .catch(() => {
        // Selects stay empty; the server still rejects invalid foreign keys.
      })

    return () => {
      active = false
    }
  }, [reloadKey])

  function reload() {
    setReloadKey((key) => key + 1)
  }

  function selectResource(resource: AdminResource) {
    if (resource === activeResource) {
      return
    }
    setActiveResource(resource)
    setPage(0)
    setQuery('')
    setSearchInput('')
    setData(null)
    setError(null)
  }

  function handleSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPage(0)
    setQuery(searchInput.trim())
  }

  function clearSearch() {
    setSearchInput('')
    setQuery('')
    setPage(0)
  }

  function openCreate() {
    setEditing(null)
    setIsFormOpen(true)
  }

  function openEdit(row: ReferenceRecord) {
    setEditing(row)
    setIsFormOpen(true)
  }

  function closeForm() {
    setIsFormOpen(false)
    setEditing(null)
  }

  function handleSaved() {
    closeForm()
    reload()
  }

  async function confirmDelete() {
    if (!deleteTarget) {
      return
    }
    setIsDeleting(true)
    setDeleteError(null)
    try {
      await deleteReference(config.key, String(deleteTarget.id))
      setDeleteTarget(null)
      reload()
    } catch (deleteFailure: unknown) {
      setDeleteError(
        getApiErrorMessage(
          deleteFailure,
          `Unable to delete this ${config.singular}.`,
        ),
      )
    } finally {
      setIsDeleting(false)
    }
  }

  const deleteName = deleteTarget
    ? String(
        deleteTarget.name ??
          deleteTarget.title ??
          deleteTarget.country ??
          'This record',
      )
    : ''

  const deleteWarning =
    config.key === 'universities'
      ? ' Its programs are removed too, and linked scholarships become open.'
      : config.key === 'hospitals'
        ? ' Its departments are removed too.'
        : ''

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[720px] space-y-2">
          <p className="caption-3 text-brand-600">Admin</p>
          <h1 className="heading-4 text-balance">Admin dashboard</h1>
          <p className="body-3 text-muted-foreground">
            How the platform is used, and the data its search features read
            from.
          </p>
        </header>

        <section className="space-y-4">
          <h2 className="title-1">Platform usage</h2>
          <UsageOverview />
        </section>

        <div className="space-y-1">
          <h2 className="title-1">Reference data</h2>
          <p className="caption-2 text-muted-foreground">
            Changes go live for applicants as soon as you save.
          </p>
        </div>

        <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-7">
          {statCards.map((card) => {
            const Icon = RESOURCE_CONFIGS[card.resource].icon
            const value = statValue(stats, card.resource)
            return (
              <div
                key={card.resource}
                className="bg-card rounded-xl border border-border/80 p-4"
              >
                <div className="text-muted-foreground flex items-center gap-2">
                  <Icon className="size-4" />
                  <span className="caption-3">{card.label}</span>
                </div>
                {value === undefined ? (
                  <Skeleton className="mt-2 h-7 w-10" />
                ) : (
                  <p className="heading-6 mt-1 tabular-nums">{value}</p>
                )}
              </div>
            )
          })}
        </div>

        <div className="space-y-4">
          <div
            role="tablist"
            aria-label="Reference data types"
            className="flex gap-1 overflow-x-auto pb-1"
          >
            {RESOURCE_LIST.map((resource) => {
              const Icon = resource.icon
              const isActive = resource.key === activeResource
              return (
                <button
                  key={resource.key}
                  type="button"
                  role="tab"
                  aria-selected={isActive}
                  onClick={() => selectResource(resource.key)}
                  className={cn(
                    'inline-flex h-9 shrink-0 items-center gap-2 rounded-lg px-3 text-sm font-medium transition-colors duration-300',
                    'outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
                    isActive
                      ? 'bg-brand-50 text-brand-700'
                      : 'text-muted-foreground hover:bg-muted hover:text-foreground',
                  )}
                >
                  <Icon className="size-4" />
                  {resource.label}
                </button>
              )
            })}
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3">
            <form
              onSubmit={handleSearch}
              className="flex w-full max-w-sm items-center gap-2"
            >
              <div className="relative flex-1">
                <MagnifyingGlassIcon
                  aria-hidden
                  className="text-muted-foreground pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2"
                />
                <Input
                  value={searchInput}
                  onChange={(event) => setSearchInput(event.target.value)}
                  placeholder={`Search ${config.label.toLowerCase()}`}
                  aria-label={`Search ${config.label}`}
                  className="pl-9"
                />
              </div>
              <Button type="submit" variant="outline">
                Search
              </Button>
              {query ? (
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  onClick={clearSearch}
                >
                  <XIcon className="size-4" />
                  Clear
                </Button>
              ) : null}
            </form>

            <Button onClick={openCreate}>
              <PlusIcon className="size-4" />
              New {config.singular}
            </Button>
          </div>

          <AdminResourceTable
            config={config}
            rows={data?.content ?? []}
            isLoading={isLoading}
            error={error}
            page={data?.page ?? page}
            totalPages={data?.totalPages ?? 0}
            totalItems={data?.totalItems ?? 0}
            onRetry={reload}
            onCreate={openCreate}
            onEdit={openEdit}
            onDelete={(row) => {
              setDeleteError(null)
              setDeleteTarget(row)
            }}
            onPageChange={setPage}
          />
        </div>
      </section>

      {isFormOpen ? (
        <AdminRecordForm
          key={editing ? String(editing.id) : 'new'}
          config={config}
          record={editing}
          lookups={lookups}
          onClose={closeForm}
          onSaved={handleSaved}
        />
      ) : null}

      {deleteTarget ? (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-foreground/30 p-4 backdrop-blur-sm"
          onMouseDown={() => {
            if (!isDeleting) {
              setDeleteTarget(null)
            }
          }}
        >
          <div
            role="alertdialog"
            aria-modal="true"
            aria-labelledby="admin-delete-title"
            className="bg-card w-full max-w-md rounded-2xl border border-border p-6 shadow-2xl"
            onMouseDown={(event) => event.stopPropagation()}
          >
            <h2 id="admin-delete-title" className="title-1">
              Delete {config.singular}?
            </h2>
            <p className="body-3 text-muted-foreground mt-2">
              “{deleteName}” will be removed. This cannot be undone.
              {deleteWarning}
            </p>

            {deleteError ? (
              <Alert variant="destructive" className="mt-3">
                {deleteError}
              </Alert>
            ) : null}

            <div className="mt-5 flex justify-end gap-2">
              <Button
                variant="outline"
                onClick={() => setDeleteTarget(null)}
                disabled={isDeleting}
              >
                Cancel
              </Button>
              <Button
                variant="destructive"
                onClick={confirmDelete}
                disabled={isDeleting}
              >
                {isDeleting ? 'Deleting…' : 'Delete'}
              </Button>
            </div>
          </div>
        </div>
      ) : null}
    </main>
  )
}
