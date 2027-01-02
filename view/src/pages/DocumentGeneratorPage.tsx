import {
  ArrowClockwiseIcon,
  FileTextIcon,
  FloppyDiskIcon,
  GraduationCapIcon,
  MagicWandIcon,
  SealCheckIcon,
} from '@phosphor-icons/react'
import { type FormEvent, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { listApplications } from '@/api/applications'
import { getApiErrorMessage } from '@/api/errors'
import {
  generateDocument,
  listGeneratedDocuments,
  streamGenerateDocument,
  updateGeneratedDocument,
} from '@/api/generatedDocuments'
import { OfficialSourcesStrip } from '@/components/common/OfficialSourcesStrip'
import { ColdEmailAndLorCard } from '@/components/documents/ColdEmailAndLorCard'
import { GroundedAskCard } from '@/components/documents/GroundedAskCard'
import { SopReviewerCard } from '@/components/documents/SopReviewerCard'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import { EmptyState } from '@/components/ui/empty-state'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import { formatDateTime } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { ApplicationSummary } from '@/types/application'
import type {
  GeneratedDocType,
  GeneratedDocumentRecord,
  RagCitation,
} from '@/types/generatedDocument'

const APPLICATION_PAGE_SIZE = 20
const DOCUMENT_PAGE_SIZE = 10
const EXTRA_NOTES_LIMIT = 1000
const CONTENT_LIMIT = 20000

const DOC_TYPE_OPTIONS: { value: GeneratedDocType; label: string }[] = [
  { value: 'SOP', label: 'Statement of Purpose' },
  { value: 'COVER_LETTER', label: 'Cover Letter' },
  { value: 'MOTIVATION_LETTER', label: 'Motivation Letter' },
  { value: 'OTHER', label: 'Other document' },
]

const DOC_TYPE_LABELS: Record<GeneratedDocType, string> = {
  SOP: 'Statement of Purpose',
  COVER_LETTER: 'Cover Letter',
  MOTIVATION_LETTER: 'Motivation Letter',
  OTHER: 'Other document',
}

function statusTone(status: GeneratedDocumentRecord['status']) {
  return status === 'FINAL' ? 'success' : 'neutral'
}

function statusLabel(status: GeneratedDocumentRecord['status']) {
  return status === 'FINAL' ? 'Final' : 'Draft'
}

export function DocumentGeneratorPage() {
  const [applications, setApplications] = useState<ApplicationSummary[]>([])
  const [applicationsLoading, setApplicationsLoading] = useState(true)
  const [applicationsError, setApplicationsError] = useState<string | null>(null)
  const [applicationsReload, setApplicationsReload] = useState(0)

  const [documents, setDocuments] = useState<GeneratedDocumentRecord[]>([])
  const [documentsTotal, setDocumentsTotal] = useState(0)
  const [documentsPage, setDocumentsPage] = useState(0)
  const [documentsLoading, setDocumentsLoading] = useState(true)
  const [documentsError, setDocumentsError] = useState<string | null>(null)
  const [documentsReload, setDocumentsReload] = useState(0)
  const [typeFilter, setTypeFilter] = useState<GeneratedDocType | ''>('')

  const [docType, setDocType] = useState<GeneratedDocType>('SOP')
  const [applicationId, setApplicationId] = useState('')
  const [extraNotes, setExtraNotes] = useState('')
  const [generating, setGenerating] = useState(false)
  const [generateError, setGenerateError] = useState<string | null>(null)

  const [selected, setSelected] = useState<GeneratedDocumentRecord | null>(null)
  const [draftContent, setDraftContent] = useState('')
  const [streamCitations, setStreamCitations] = useState<RagCitation[]>([])
  const [streamingText, setStreamingText] = useState('')
  const [saving, setSaving] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)
  const [actionMessage, setActionMessage] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    setApplicationsLoading(true)
    setApplicationsError(null)

    listApplications(0, APPLICATION_PAGE_SIZE)
      .then((page) => {
        if (active) {
          setApplications(page.content)
        }
      })
      .catch((error: unknown) => {
        if (active) {
          setApplicationsError(
            getApiErrorMessage(error, 'Unable to load your applications.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setApplicationsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [applicationsReload])

  useEffect(() => {
    let active = true
    setDocumentsLoading(true)
    setDocumentsError(null)

    listGeneratedDocuments({
      docType: typeFilter,
      page: documentsPage,
      size: DOCUMENT_PAGE_SIZE,
    })
      .then((page) => {
        if (active) {
          setDocuments(page.content)
          setDocumentsTotal(page.totalItems)
        }
      })
      .catch((error: unknown) => {
        if (active) {
          setDocumentsError(
            getApiErrorMessage(
              error,
              'Unable to load your saved documents.',
            ),
          )
        }
      })
      .finally(() => {
        if (active) {
          setDocumentsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [documentsReload, typeFilter, documentsPage])

  function replaceDocument(updated: GeneratedDocumentRecord) {
    setSelected(updated)
    setDocuments((current) =>
      current.map((item) => (item.id === updated.id ? updated : item)),
    )
  }

  function handleSelectDocument(document: GeneratedDocumentRecord) {
    setSelected(document)
    setDraftContent(document.content)
    setActionError(null)
    setActionMessage(null)
    setGenerateError(null)
  }

  async function handleGenerate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setGenerating(true)
    setGenerateError(null)
    setActionError(null)
    setActionMessage(null)
    setStreamCitations([])
    setStreamingText('')

    const payload = {
      docType,
      applicationId: applicationId || null,
      extraNotes: extraNotes.trim() ? extraNotes.trim() : null,
    }

    let streamedSaved: GeneratedDocumentRecord | null = null
    let streamedChunks = ''

    try {
      await streamGenerateDocument(payload, {
        onCitations: (citations) => setStreamCitations(citations),
        onDelta: (chunk) => {
          streamedChunks += chunk
          setStreamingText(streamedChunks)
        },
        onSaved: (savedDoc) => {
          streamedSaved = savedDoc
          setSelected(savedDoc)
          setDraftContent(savedDoc.content)
          setStreamingText('')
          setDocumentsPage(0)
          setDocumentsReload((key) => key + 1)
          setActionMessage(
            `Streamed & saved version ${savedDoc.version} of ${DOC_TYPE_LABELS[savedDoc.docType]}.`,
          )
        },
      })

      if (!streamedSaved && !streamedChunks.trim()) {
        // Fallback cleanly to standard JSON generation if stream yielded nothing.
        const generated = await generateDocument(payload)
        setSelected(generated)
        setDraftContent(generated.content)
        setDocumentsPage(0)
        setDocumentsReload((key) => key + 1)
        setActionMessage(
          `Generated version ${generated.version} of ${DOC_TYPE_LABELS[generated.docType]}.`,
        )
      }
    } catch (error: unknown) {
      if (!streamedChunks.trim()) {
        // Transparently fall back to non-streaming endpoint if proxy/SSE fails.
        try {
          const generated = await generateDocument(payload)
          setSelected(generated)
          setDraftContent(generated.content)
          setDocumentsPage(0)
          setDocumentsReload((key) => key + 1)
          setActionMessage(
            `Generated version ${generated.version} of ${DOC_TYPE_LABELS[generated.docType]}.`,
          )
        } catch (fallbackError: unknown) {
          setGenerateError(
            getApiErrorMessage(
              fallbackError,
              'Unable to generate the document. Please try again.',
            ),
          )
        }
      } else {
        setGenerateError(
          error instanceof Error
            ? error.message
            : 'Unable to finish streaming the document.',
        )
      }
    } finally {
      setGenerating(false)
      setStreamingText('')
    }
  }

  async function handleSaveContent() {
    if (!selected) {
      return
    }
    if (!draftContent.trim()) {
      setActionError('Write some content before saving.')
      return
    }
    setSaving(true)
    setActionError(null)
    setActionMessage(null)
    try {
      const updated = await updateGeneratedDocument(selected.id, {
        content: draftContent,
      })
      replaceDocument(updated)
      setDraftContent(updated.content)
      setActionMessage('Changes saved.')
    } catch (error: unknown) {
      setActionError(
        getApiErrorMessage(error, 'Unable to save your changes.'),
      )
    } finally {
      setSaving(false)
    }
  }

  async function handleMarkFinal() {
    if (!selected) {
      return
    }
    setSaving(true)
    setActionError(null)
    setActionMessage(null)
    try {
      const updated = await updateGeneratedDocument(selected.id, {
        status: 'FINAL',
      })
      replaceDocument(updated)
      setActionMessage(`Version ${updated.version} marked final.`)
    } catch (error: unknown) {
      setActionError(
        getApiErrorMessage(error, 'Unable to mark the document final.'),
      )
    } finally {
      setSaving(false)
    }
  }

  const selectedApplication =
    applications.find((application) => application.id === applicationId) ??
    null
  const totalDocumentPages = Math.max(
    1,
    Math.ceil(documentsTotal / DOCUMENT_PAGE_SIZE),
  )

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[700px] space-y-2">
          <p className="caption-3 text-brand-600">AI document generator</p>
          <h1 className="heading-4 text-balance">
            Draft your statement of purpose and cover letters
          </h1>
          <p className="body-3 text-muted-foreground">
            Passage reads your profile and chosen application, asks the AI
            service for a draft, and keeps every version so you can edit and
            mark one final.
          </p>
        </header>

        <OfficialSourcesStrip label="Drafts and reviews follow official country essay conventions and never invent credentials." />

        <div className="grid gap-6 lg:grid-cols-[1fr_1.2fr] lg:items-start">
          <Card>
            <CardHeader>
              <div className="flex items-start gap-3">
                <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
                  <MagicWandIcon
                    weight="duotone"
                    className="size-6"
                    aria-hidden
                  />
                </span>
                <div className="space-y-1">
                  <CardTitle>Generate a draft</CardTitle>
                  <CardDescription>
                    Pick a document type and optionally tailor it to one of
                    your applications.
                  </CardDescription>
                </div>
              </div>
            </CardHeader>
            <CardContent>
              <form onSubmit={handleGenerate} className="space-y-6">
                <div className="space-y-2">
                  <Label htmlFor="doc-type">Document type</Label>
                  <Select
                    id="doc-type"
                    value={docType}
                    onChange={(event) =>
                      setDocType(event.target.value as GeneratedDocType)
                    }
                    disabled={generating}
                  >
                    {DOC_TYPE_OPTIONS.map((option) => (
                      <option key={option.value} value={option.value}>
                        {option.label}
                      </option>
                    ))}
                  </Select>
                </div>

                <div className="space-y-2">
                  <Label htmlFor="application">Application (optional)</Label>
                  {applicationsLoading ? (
                    <Skeleton className="h-10 w-full rounded-lg" />
                  ) : null}
                  {!applicationsLoading && applicationsError ? (
                    <div className="space-y-3">
                      <Alert variant="destructive">{applicationsError}</Alert>
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        onClick={() =>
                          setApplicationsReload((key) => key + 1)
                        }
                      >
                        Try again
                      </Button>
                    </div>
                  ) : null}
                  {!applicationsLoading &&
                  !applicationsError &&
                  applications.length === 0 ? (
                    <EmptyState
                      icon={<GraduationCapIcon />}
                      title="No applications yet"
                      description="You can still generate from your profile, or create an application to tailor the draft to a specific programme."
                      action={
                        <Button asChild variant="outline" size="sm">
                          <Link to="/universities">Browse universities</Link>
                        </Button>
                      }
                    />
                  ) : null}
                  {!applicationsLoading &&
                  !applicationsError &&
                  applications.length > 0 ? (
                    <Select
                      id="application"
                      value={applicationId}
                      onChange={(event) =>
                        setApplicationId(event.target.value)
                      }
                      disabled={generating}
                    >
                      <option value="">No application (profile only)</option>
                      {applications.map((application) => (
                        <option key={application.id} value={application.id}>
                          {application.universityName} —{' '}
                          {application.programName}
                        </option>
                      ))}
                    </Select>
                  ) : null}
                  {selectedApplication ? (
                    <p className="caption-5 text-muted-foreground">
                      {selectedApplication.universityName} ·{' '}
                      {selectedApplication.programName} ·{' '}
                      {selectedApplication.targetIntake}
                    </p>
                  ) : null}
                </div>

                <div className="space-y-2">
                  <Label htmlFor="extra-notes">Extra notes (optional)</Label>
                  <Textarea
                    id="extra-notes"
                    value={extraNotes}
                    onChange={(event) => setExtraNotes(event.target.value)}
                    maxLength={EXTRA_NOTES_LIMIT}
                    rows={4}
                    disabled={generating}
                    placeholder="Anything the draft should mention, such as a goal or a specific experience."
                  />
                  <p className="caption-5 text-muted-foreground tabular-nums">
                    {extraNotes.length}/{EXTRA_NOTES_LIMIT} characters
                  </p>
                </div>

                {generateError ? (
                  <Alert variant="destructive">{generateError}</Alert>
                ) : null}

                <div className="flex justify-end border-t border-border/70 pt-5">
                  <Button type="submit" disabled={generating}>
                    {generating ? (
                      <ArrowClockwiseIcon
                        weight="bold"
                        className="size-4 animate-spin"
                        aria-hidden
                      />
                    ) : (
                      <MagicWandIcon className="size-4" aria-hidden />
                    )}
                    {generating ? 'Generating…' : 'Generate draft'}
                  </Button>
                </div>
              </form>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div className="flex items-start gap-3">
                  <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
                    <FileTextIcon
                      weight="duotone"
                      className="size-6"
                      aria-hidden
                    />
                  </span>
                  <div className="space-y-1">
                    <CardTitle>Preview and edit</CardTitle>
                    {selected ? (
                      <CardDescription>
                        {DOC_TYPE_LABELS[selected.docType]}
                        {selected.universityName
                          ? ` · ${selected.universityName}`
                          : ''}
                        {selected.programName
                          ? ` · ${selected.programName}`
                          : ''}{' '}
                        · Generated {formatDateTime(selected.generatedAt)}
                      </CardDescription>
                    ) : (
                      <CardDescription>
                        Select a saved version or generate a new draft.
                      </CardDescription>
                    )}
                  </div>
                </div>
                {selected ? (
                  <div className="flex flex-wrap items-center gap-2">
                    <Badge tone={statusTone(selected.status)}>
                      {statusLabel(selected.status)}
                    </Badge>
                    <Badge tone="brand">Version {selected.version}</Badge>
                  </div>
                ) : null}
              </div>
            </CardHeader>
            <CardContent className="space-y-4">
              {actionMessage ? (
                <Alert variant="success">{actionMessage}</Alert>
              ) : null}
              {actionError ? (
                <Alert variant="destructive">{actionError}</Alert>
              ) : null}

              {streamCitations.length > 0 ? (
                <div className="bg-sand-50/70 border-border/70 flex flex-wrap items-center gap-1.5 rounded-lg border px-3 py-2">
                  <span className="caption-4 text-muted-foreground mr-1 font-semibold">
                    RAG sources:
                  </span>
                  {streamCitations.map((cit, idx) => (
                    <a
                      key={cit.id}
                      href={cit.url}
                      target="_blank"
                      rel="noreferrer"
                      className="bg-card hover:border-brand-300 border-border/80 text-brand-700 inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-medium transition-colors"
                    >
                      [{idx + 1}] {cit.country}
                    </a>
                  ))}
                </div>
              ) : null}

              {generating && streamingText ? (
                <div className="space-y-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="brand">Streaming live…</Badge>
                    <span className="caption-4 text-muted-foreground">
                      Draft appears token by token and auto-saves when complete.
                    </span>
                  </div>
                  <Textarea
                    readOnly
                    value={`${streamingText}▍`}
                    rows={18}
                    aria-label="Streaming document draft"
                    className="min-h-96 font-normal"
                  />
                </div>
              ) : selected ? (
                <>
                  <div className="space-y-2">
                    <Label htmlFor="preview-content">Document content</Label>
                    <Textarea
                      id="preview-content"
                      value={draftContent}
                      onChange={(event) => setDraftContent(event.target.value)}
                      maxLength={CONTENT_LIMIT}
                      rows={18}
                      disabled={saving}
                      className="min-h-96"
                    />
                    <p className="caption-5 text-muted-foreground tabular-nums">
                      {draftContent.length}/{CONTENT_LIMIT} characters
                    </p>
                  </div>
                  <div className="flex flex-wrap justify-end gap-2 border-t border-border/70 pt-5">
                    <Button
                      type="button"
                      variant="outline"
                      onClick={handleSaveContent}
                      disabled={saving || !draftContent.trim()}
                    >
                      {saving ? (
                        <ArrowClockwiseIcon
                          weight="bold"
                          className="size-4 animate-spin"
                          aria-hidden
                        />
                      ) : (
                        <FloppyDiskIcon className="size-4" aria-hidden />
                      )}
                      Save changes
                    </Button>
                    <Button
                      type="button"
                      onClick={handleMarkFinal}
                      disabled={saving || selected.status === 'FINAL'}
                    >
                      {saving ? (
                        <ArrowClockwiseIcon
                          weight="bold"
                          className="size-4 animate-spin"
                          aria-hidden
                        />
                      ) : (
                        <SealCheckIcon className="size-4" aria-hidden />
                      )}
                      {selected.status === 'FINAL' ? 'Final' : 'Mark final'}
                    </Button>
                  </div>
                </>
              ) : (
                <EmptyState
                  icon={<FileTextIcon />}
                  title="No draft open"
                  description="Generate a new document or pick a saved version from the list to edit it here."
                />
              )}
            </CardContent>
          </Card>
        </div>

        <GroundedAskCard defaultCountry={null} />

        <SopReviewerCard
          docType={selected?.docType ?? docType}
          applicationId={selected?.applicationId ?? (applicationId || undefined)}
          activeDraftContent={selected ? draftContent : undefined}
          activeUniversityName={selected?.universityName ?? null}
          activeProgramName={selected?.programName ?? null}
        />

        <ColdEmailAndLorCard
          defaultUniversity={selected?.universityName ?? selectedApplication?.universityName ?? null}
          defaultProgram={selected?.programName ?? selectedApplication?.programName ?? null}
          defaultIntake={selectedApplication?.targetIntake ?? null}
        />

        <section
          aria-labelledby="saved-documents-heading"
          className="space-y-4"
        >
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <h2 id="saved-documents-heading" className="heading-6">
                Saved documents
              </h2>
              <p className="caption-2 text-muted-foreground mt-1">
                Every generation is a new version. Select one to load it into
                the preview.
              </p>
            </div>
            <div className="w-full max-w-56 space-y-1">
              <Label htmlFor="doc-type-filter">Filter by type</Label>
              <Select
                id="doc-type-filter"
                value={typeFilter}
                onChange={(event) => {
                  setTypeFilter(event.target.value as GeneratedDocType | '')
                  setDocumentsPage(0)
                }}
              >
                <option value="">All types</option>
                {DOC_TYPE_OPTIONS.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </Select>
            </div>
          </div>

          {documentsError ? (
            <div className="space-y-3">
              <Alert variant="destructive">{documentsError}</Alert>
              <Button
                variant="outline"
                onClick={() => setDocumentsReload((key) => key + 1)}
              >
                Try again
              </Button>
            </div>
          ) : null}

          {!documentsError && documentsLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-20 rounded-xl" />
              <Skeleton className="h-20 rounded-xl" />
            </div>
          ) : null}

          {!documentsError &&
          !documentsLoading &&
          documents.length === 0 ? (
            <EmptyState
              icon={<FileTextIcon />}
              title="No generated documents yet"
              description={
                typeFilter
                  ? 'No saved drafts of this type. Generate one above or change the filter.'
                  : 'Generate your first draft above. Each generation is saved here with its version.'
              }
            />
          ) : null}

          {!documentsError &&
          !documentsLoading &&
          documents.length > 0 ? (
            <>
              <ul className="bg-card divide-y divide-border/70 overflow-hidden rounded-xl border border-border/80">
                {documents.map((document) => {
                  const active = selected?.id === document.id
                  return (
                    <li key={document.id}>
                      <button
                        type="button"
                        aria-pressed={active}
                        onClick={() => handleSelectDocument(document)}
                        className={cn(
                          'flex w-full flex-col gap-2 px-5 py-4 text-left transition-colors duration-300 ease-brand outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-inset sm:flex-row sm:items-center sm:justify-between',
                          active
                            ? 'bg-brand-50'
                            : 'hover:bg-sand-50',
                        )}
                      >
                        <span className="min-w-0">
                          <span className="flex flex-wrap items-center gap-2">
                            <span className="title-3">
                              {DOC_TYPE_LABELS[document.docType]}
                            </span>
                            <span className="caption-4 text-muted-foreground">
                              Version {document.version}
                            </span>
                          </span>
                          <span className="caption-2 text-muted-foreground mt-1 block truncate">
                            {document.universityName
                              ? `${document.universityName}${
                                  document.programName
                                    ? ` · ${document.programName}`
                                    : ''
                                }`
                              : 'Profile-based draft'}{' '}
                            · {formatDateTime(document.generatedAt)}
                          </span>
                        </span>
                        <Badge tone={statusTone(document.status)}>
                          {statusLabel(document.status)}
                        </Badge>
                      </button>
                    </li>
                  )
                })}
              </ul>

              {documentsTotal > DOCUMENT_PAGE_SIZE ? (
                <div className="flex items-center justify-between gap-3">
                  <p className="caption-4 text-muted-foreground tabular-nums">
                    Page {documentsPage + 1} of {totalDocumentPages}
                  </p>
                  <div className="flex gap-2">
                    <Button
                      variant="outline"
                      size="sm"
                      disabled={documentsPage === 0}
                      onClick={() =>
                        setDocumentsPage((page) => Math.max(0, page - 1))
                      }
                    >
                      Previous
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      disabled={documentsPage + 1 >= totalDocumentPages}
                      onClick={() => setDocumentsPage((page) => page + 1)}
                    >
                      Next
                    </Button>
                  </div>
                </div>
              ) : null}
            </>
          ) : null}
        </section>
      </section>
    </main>
  )
}
