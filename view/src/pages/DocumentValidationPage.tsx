import {
  CheckCircleIcon,
  FileMagnifyingGlassIcon,
  FolderOpenIcon,
  WarningCircleIcon,
} from '@phosphor-icons/react'
import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { listApplications } from '@/api/applications'
import {
  getDocumentCheck,
  validateDocument,
} from '@/api/documents'
import { getApiErrorMessage } from '@/api/errors'
import {
  DocumentRequirementList,
  NoRequirementHint,
} from '@/components/documents/DocumentRequirementList'
import { DocumentValidationList } from '@/components/documents/DocumentValidationList'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader } from '@/components/ui/card'
import { EmptyState } from '@/components/ui/empty-state'
import { Skeleton } from '@/components/ui/skeleton'
import { DOCUMENT_CHECK_STATUS_META } from '@/lib/document-options'
import { cn } from '@/lib/utils'
import type { ApplicationSummary } from '@/types/application'
import type { DocumentCheck, DocumentRecord } from '@/types/document'

const APPLICATION_PAGE_SIZE = 20

export function DocumentValidationPage() {
  const [applications, setApplications] = useState<ApplicationSummary[]>([])
  const [listLoading, setListLoading] = useState(true)
  const [listError, setListError] = useState<string | null>(null)
  const [listReload, setListReload] = useState(0)

  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [check, setCheck] = useState<DocumentCheck | null>(null)
  const [checkLoading, setCheckLoading] = useState(false)
  const [checkError, setCheckError] = useState<string | null>(null)
  const [checkReload, setCheckReload] = useState(0)

  const [busyId, setBusyId] = useState<string | null>(null)
  const [recheckingAll, setRecheckingAll] = useState(false)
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
      setCheck(null)
      return
    }

    let active = true
    setCheckLoading(true)
    setCheckError(null)

    getDocumentCheck(selectedId)
      .then((result) => {
        if (active) {
          setCheck(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setCheckError(
            getApiErrorMessage(loadError, 'Unable to load the document check.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setCheckLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [selectedId, checkReload])

  const reloadCheck = useCallback(() => {
    setCheckReload((key) => key + 1)
  }, [])

  async function handleValidate(document: DocumentRecord) {
    setBusyId(document.id)
    setActionError(null)
    setConfirmation(null)
    try {
      const updated = await validateDocument(document.id)
      setConfirmation(
        updated.validationStatus === 'VALID'
          ? `“${updated.fileName}” passed every check.`
          : `“${updated.fileName}” was checked. See its notes below.`,
      )
      reloadCheck()
    } catch (failure: unknown) {
      setActionError(
        getApiErrorMessage(failure, 'Unable to validate the document.'),
      )
    } finally {
      setBusyId(null)
    }
  }

  async function handleRecheckAll() {
    if (!check || check.documents.length === 0) {
      return
    }
    setRecheckingAll(true)
    setActionError(null)
    setConfirmation(null)
    try {
      for (const document of check.documents) {
        setBusyId(document.id)
        await validateDocument(document.id)
      }
      setConfirmation(
        `Checked ${check.documents.length} ${
          check.documents.length === 1 ? 'document' : 'documents'
        }.`,
      )
      reloadCheck()
    } catch (failure: unknown) {
      setActionError(
        getApiErrorMessage(failure, 'Unable to validate every document.'),
      )
    } finally {
      setBusyId(null)
      setRecheckingAll(false)
    }
  }

  const selectedApplication =
    applications.find((application) => application.id === selectedId) ?? null

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Document check</p>
          <h1 className="heading-4 text-balance">
            Know if your documents are actually ready
          </h1>
          <p className="body-3 text-muted-foreground">
            Each file is checked against the type, size, storage and expiry
            rules. The checklist then compares your documents with the visa
            requirement for the destination country.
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
            icon={<FileMagnifyingGlassIcon />}
            title="No applications yet"
            description="The document check runs against an application and its destination country. Create one first."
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
                    {selectedApplication?.universityName ?? 'Document check'}
                  </h2>
                  <p className="caption-2 text-muted-foreground">
                    {selectedApplication?.programName}
                  </p>
                </div>
                <Button
                  variant="outline"
                  disabled={
                    recheckingAll || busyId !== null || !check?.documents.length
                  }
                  onClick={handleRecheckAll}
                >
                  Re-check all documents
                </Button>
              </div>

              {confirmation ? <Alert variant="success">{confirmation}</Alert> : null}
              {actionError ? (
                <Alert variant="destructive">{actionError}</Alert>
              ) : null}

              {checkError ? (
                <div className="space-y-3">
                  <Alert variant="destructive">{checkError}</Alert>
                  <Button variant="outline" onClick={reloadCheck}>
                    Try again
                  </Button>
                </div>
              ) : null}

              {!checkError && checkLoading ? (
                <div className="space-y-3">
                  <Skeleton className="h-40 rounded-xl" />
                  <Skeleton className="h-56 rounded-xl" />
                </div>
              ) : null}

              {!checkError && !checkLoading && check ? (
                <DocumentCheckPanel
                  check={check}
                  busyId={busyId}
                  onValidate={handleValidate}
                />
              ) : null}
            </div>
          </div>
        ) : null}
      </section>
    </main>
  )
}

function DocumentCheckPanel({
  check,
  busyId,
  onValidate,
}: {
  check: DocumentCheck
  busyId: string | null
  onValidate: (document: DocumentRecord) => void
}) {
  const meta = DOCUMENT_CHECK_STATUS_META[check.status]
  return (
    <>
      <Card>
        <CardHeader>
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div className="space-y-1">
              <p className="caption-3 text-muted-foreground">
                {check.country ?? 'Destination'}
                {check.visaType ? ` · ${check.visaType}` : ''}
              </p>
              <p className="title-2">{meta.label}</p>
            </div>
            <Badge tone={meta.tone} size="md">
              {meta.label}
            </Badge>
          </div>
        </CardHeader>

        <CardContent className="space-y-5">
          <p className="body-3 text-muted-foreground">{check.summary}</p>

          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <CheckCount
              icon={CheckCircleIcon}
              label="Required ready"
              value={check.satisfiedCount}
              tone="success"
            />
            <CheckCount
              icon={WarningCircleIcon}
              label="Missing"
              value={check.missingCount}
              tone="warning"
            />
            <CheckCount
              icon={WarningCircleIcon}
              label="Invalid or expired"
              value={check.invalidDocumentCount}
              tone="warning"
            />
            <CheckCount
              icon={FileMagnifyingGlassIcon}
              label="Not checked"
              value={check.unvalidatedDocumentCount}
              tone="brand"
            />
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="title-1">Required documents</p>
              <p className="caption-2 text-muted-foreground">
                {check.requiredCount}{' '}
                {check.requiredCount === 1 ? 'type' : 'types'} for this visa
              </p>
            </div>
          </div>
        </CardHeader>
        <CardContent>
          {check.status === 'NO_REQUIREMENTS' ? (
            <NoRequirementHint country={check.country} />
          ) : (
            <DocumentRequirementList requirements={check.requirements} />
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <div>
            <p className="title-1">Your documents</p>
            <p className="caption-2 text-muted-foreground">
              Run the checks again whenever a file or its expiry changes.
            </p>
          </div>
        </CardHeader>
        <CardContent>
          {check.documents.length === 0 ? (
            <EmptyState
              icon={<FolderOpenIcon />}
              title="No documents uploaded"
              description="Upload your passport, transcript and other files, then come back to run the check."
              action={
                <Button asChild variant="outline">
                  <Link to="/documents">Upload documents</Link>
                </Button>
              }
            />
          ) : (
            <DocumentValidationList
              documents={check.documents}
              busyId={busyId}
              onValidate={onValidate}
            />
          )}
        </CardContent>
      </Card>
    </>
  )
}

const COUNT_TONES = {
  success: 'bg-success-soft text-success',
  warning: 'bg-destructive/5 text-destructive',
  brand: 'bg-brand-50 text-brand-600',
} as const

function CheckCount({
  icon: Icon,
  label,
  value,
  tone,
}: {
  icon: typeof CheckCircleIcon
  label: string
  value: number
  tone: keyof typeof COUNT_TONES
}) {
  return (
    <div className="bg-card flex items-center gap-3 rounded-xl border border-border/80 p-4">
      <span
        className={cn(
          'flex size-9 items-center justify-center rounded-lg',
          COUNT_TONES[tone],
        )}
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
