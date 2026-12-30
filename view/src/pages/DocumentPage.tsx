import { FolderOpenIcon, ShieldCheckIcon } from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'

import {
  deleteDocument,
  downloadDocument,
  listDocuments,
  registerLocalDocument,
  updateDocument,
  validateDocument,
} from '@/api/documents'
import { getApiErrorMessage } from '@/api/errors'
import { DocumentList } from '@/components/documents/DocumentList'
import { DocumentUploadCard } from '@/components/documents/DocumentUploadCard'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState } from '@/components/ui/empty-state'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import {
  DOCUMENT_TYPE_OPTIONS,
  documentTypeLabel,
} from '@/lib/document-options'
import type { PageResponse } from '@/types/search'
import type {
  DocumentRecord,
  DocumentType,
  RegisterLocalDocumentInput,
  UpdateDocumentInput,
} from '@/types/document'

const PAGE_SIZE = 12

export function DocumentPage() {
  const [filterType, setFilterType] = useState<DocumentType | ''>('')
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<DocumentRecord> | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  const [isSubmitting, setIsSubmitting] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)
  const [busyId, setBusyId] = useState<string | null>(null)

  const [editTarget, setEditTarget] = useState<DocumentRecord | null>(null)
  const [editName, setEditName] = useState('')
  const [editType, setEditType] = useState<DocumentType>('OTHER')
  const [editExpiry, setEditExpiry] = useState('')
  const [editLink, setEditLink] = useState('')
  const [editError, setEditError] = useState<string | null>(null)
  const [isSaving, setIsSaving] = useState(false)

  const [deleteTarget, setDeleteTarget] = useState<DocumentRecord | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)

  useEffect(() => {
    let active = true
    setIsLoading(true)
    setError(null)

    listDocuments({ type: filterType, page, size: PAGE_SIZE })
      .then((result) => {
        if (active) {
          setData(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load your documents.'),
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
  }, [filterType, page, reloadKey])

  async function handleRegisterLocal(input: RegisterLocalDocumentInput) {
    setIsSubmitting(true)
    setActionError(null)
    try {
      await registerLocalDocument(input)
      setPage(0)
      setReloadKey((key) => key + 1)
    } finally {
      setIsSubmitting(false)
    }
  }

  async function handleDownload(document: DocumentRecord) {
    setBusyId(document.id)
    setActionError(null)
    try {
      const blob = await downloadDocument(document.id)
      const url = URL.createObjectURL(blob)
      const link = window.document.createElement('a')
      link.href = url
      link.download = document.fileName
      window.document.body.appendChild(link)
      link.click()
      link.remove()
      URL.revokeObjectURL(url)
    } catch (downloadError: unknown) {
      setActionError(
        getApiErrorMessage(downloadError, 'Unable to download the document.'),
      )
    } finally {
      setBusyId(null)
    }
  }

  function openEdit(document: DocumentRecord) {
    setEditTarget(document)
    setEditName(document.fileName)
    setEditType(document.type)
    setEditExpiry(document.expiryDate ?? '')
    setEditLink(document.externalLink ?? '')
    setEditError(null)
  }

  async function submitEdit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!editTarget) {
      return
    }

    const fileName = editName.trim()
    if (!fileName) {
      setEditError('A document name is required.')
      return
    }

    const trimmedLink = editLink.trim()
    if (trimmedLink && !trimmedLink.startsWith('https://')) {
      setEditError('Personal cloud links must start with https://.')
      return
    }

    const input: UpdateDocumentInput = {
      fileName,
      type: editType,
      externalLink: trimmedLink,
    }
    if (editExpiry) {
      input.expiryDate = editExpiry
    }

    setIsSaving(true)
    setEditError(null)
    try {
      const updated = await updateDocument(editTarget.id, input)
      if (updated.localOnly) {
        await validateDocument(updated.id)
      }
      setEditTarget(null)
      setReloadKey((key) => key + 1)
    } catch (saveError: unknown) {
      setEditError(
        getApiErrorMessage(saveError, 'Unable to update the document.'),
      )
    } finally {
      setIsSaving(false)
    }
  }

  async function confirmDelete() {
    if (!deleteTarget) {
      return
    }
    const id = deleteTarget.id
    setIsDeleting(true)
    setActionError(null)
    try {
      await deleteDocument(id)
      setDeleteTarget(null)
      if (data && data.content.length === 1 && page > 0) {
        setPage((current) => current - 1)
      } else {
        setReloadKey((key) => key + 1)
      }
    } catch (deleteError: unknown) {
      setDeleteTarget(null)
      setActionError(
        getApiErrorMessage(deleteError, 'Unable to delete the document.'),
      )
    } finally {
      setIsDeleting(false)
    }
  }

  function changeFilter(value: DocumentType | '') {
    setFilterType(value)
    setPage(0)
  }

  const documents = data?.content ?? []

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-4xl space-y-8 px-4 py-10 sm:px-6">
        <header className="space-y-3">
          <Badge tone="success">
            <ShieldCheckIcon weight="fill" className="size-3.5" />
            Zero-Upload Privacy Mode
          </Badge>
          <h1 className="heading-3 text-balance">
            Verify documents privately on your own device
          </h1>
          <p className="body-3 text-muted-foreground max-w-2xl">
            Your passports, NIDs, photos, and bank statements never touch our servers.
            Run local format and size checks in your browser, track expiry dates for your
            Readiness Score, and optionally link to your own Google Drive or OneDrive folder.
          </p>
        </header>

        <DocumentUploadCard
          onRegisterLocal={handleRegisterLocal}
          isSubmitting={isSubmitting}
        />

        {actionError ? (
          <Alert variant="destructive">{actionError}</Alert>
        ) : null}

        <div className="flex flex-wrap items-end justify-between gap-3">
          <div className="w-full space-y-1.5 sm:w-64">
            <Label htmlFor="document-filter">Filter by type</Label>
            <Select
              id="document-filter"
              value={filterType}
              onChange={(event) =>
                changeFilter(event.target.value as DocumentType | '')
              }
            >
              <option value="">All types</option>
              {DOCUMENT_TYPE_OPTIONS.map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </Select>
          </div>
          {data ? (
            <p className="caption-2 text-muted-foreground">
              {data.totalItems}{' '}
              {data.totalItems === 1 ? 'document tracked' : 'documents tracked'}
              {filterType ? ` · ${documentTypeLabel(filterType)}` : ''}
            </p>
          ) : null}
        </div>

        {error ? (
          <div className="space-y-3">
            <Alert variant="destructive">{error}</Alert>
            <Button
              variant="outline"
              onClick={() => setReloadKey((key) => key + 1)}
            >
              Try again
            </Button>
          </div>
        ) : null}

        {!error && isLoading ? (
          <div className="space-y-2">
            {Array.from({ length: 4 }).map((_, index) => (
              <Card key={index}>
                <CardContent className="flex items-center gap-3 pt-6">
                  <Skeleton className="size-10 rounded-lg" />
                  <div className="flex-1 space-y-2">
                    <Skeleton className="h-4 w-48" />
                    <Skeleton className="h-3 w-64" />
                  </div>
                  <Skeleton className="h-6 w-24 rounded-full" />
                </CardContent>
              </Card>
            ))}
          </div>
        ) : null}

        {!error && !isLoading && documents.length === 0 ? (
          <EmptyState
            icon={<FolderOpenIcon weight="duotone" />}
            title={filterType ? 'No documents of this type' : 'No documents tracked yet'}
            description={
              filterType
                ? 'Try another document type or check a new document above.'
                : 'Inspect your first file locally above (zero bytes uploaded) or add a checklist record with an optional Google Drive link.'
            }
            action={
              filterType ? (
                <Button variant="outline" onClick={() => changeFilter('')}>
                  Show all types
                </Button>
              ) : undefined
            }
          />
        ) : null}

        {!error && !isLoading && documents.length > 0 ? (
          <>
            <DocumentList
              documents={documents}
              busyId={busyId}
              onDownload={handleDownload}
              onEdit={openEdit}
              onDelete={setDeleteTarget}
            />

            {data && data.totalPages > 1 ? (
              <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border/70 pt-4">
                <p className="caption-2 text-muted-foreground">
                  Showing {data.page * data.size + 1}–
                  {Math.min((data.page + 1) * data.size, data.totalItems)} of{' '}
                  {data.totalItems}
                </p>
                <div className="flex items-center gap-2">
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={data.first}
                    onClick={() => setPage((current) => current - 1)}
                  >
                    Previous
                  </Button>
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={data.last}
                    onClick={() => setPage((current) => current + 1)}
                  >
                    Next
                  </Button>
                </div>
              </div>
            ) : null}
          </>
        ) : null}
      </section>

      {editTarget ? (
        <Dialog
          title="Edit document record"
          eyebrow={editTarget.fileName}
          description="Update the label, document type, expiry date, or personal cloud link."
          onClose={() => setEditTarget(null)}
          footer={
            <>
              <Button
                type="button"
                variant="outline"
                onClick={() => setEditTarget(null)}
              >
                Cancel
              </Button>
              <Button type="submit" form="edit-document-form" disabled={isSaving}>
                {isSaving ? 'Saving…' : 'Save changes'}
              </Button>
            </>
          }
        >
          <form id="edit-document-form" className="space-y-4" onSubmit={submitEdit}>
            <div className="space-y-1.5">
              <Label htmlFor="edit-document-name">Document label</Label>
              <Input
                id="edit-document-name"
                value={editName}
                onChange={(event) => setEditName(event.target.value)}
              />
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="edit-document-type">Document type</Label>
                <Select
                  id="edit-document-type"
                  value={editType}
                  onChange={(event) =>
                    setEditType(event.target.value as DocumentType)
                  }
                >
                  {DOCUMENT_TYPE_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </Select>
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="edit-document-expiry">Expiry date</Label>
                <Input
                  id="edit-document-expiry"
                  type="date"
                  value={editExpiry}
                  onChange={(event) => setEditExpiry(event.target.value)}
                />
              </div>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="edit-document-link">
                Personal Google Drive / OneDrive link (optional)
              </Label>
              <Input
                id="edit-document-link"
                type="url"
                value={editLink}
                onChange={(event) => setEditLink(event.target.value)}
                placeholder="https://drive.google.com/file/d/..."
              />
            </div>

            {editError ? <Alert variant="destructive">{editError}</Alert> : null}
          </form>
        </Dialog>
      ) : null}

      {deleteTarget ? (
        <Dialog
          title="Remove document record"
          eyebrow={deleteTarget.fileName}
          description="Removes this record from your PassageAI checklist. Your local file on your device is not touched."
          onClose={() => setDeleteTarget(null)}
          footer={
            <>
              <Button
                type="button"
                variant="outline"
                onClick={() => setDeleteTarget(null)}
              >
                Cancel
              </Button>
              <Button
                type="button"
                variant="destructive"
                disabled={isDeleting}
                onClick={confirmDelete}
              >
                {isDeleting ? 'Removing…' : 'Remove record'}
              </Button>
            </>
          }
        >
          <p className="body-3 text-muted-foreground">
            Are you sure you want to remove{' '}
            <span className="text-foreground font-semibold">
              {deleteTarget.fileName}
            </span>{' '}
            from your checklist?
          </p>
        </Dialog>
      ) : null}
    </main>
  )
}
