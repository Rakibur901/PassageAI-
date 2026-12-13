import { ArrowClockwiseIcon } from '@phosphor-icons/react'

import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { VALIDATION_STATUS_META, documentTypeLabel } from '@/lib/document-options'
import { formatDate, formatFileSize } from '@/lib/format'
import type { DocumentRecord } from '@/types/document'

interface DocumentValidationListProps {
  documents: DocumentRecord[]
  busyId: string | null
  onValidate: (document: DocumentRecord) => void
}

/**
 * The applicant's documents with their stored validation result and a button
 * to run the backend rules again (F10).
 */
export function DocumentValidationList({
  documents,
  busyId,
  onValidate,
}: DocumentValidationListProps) {
  return (
    <ul className="space-y-2">
      {documents.map((document) => {
        const meta = VALIDATION_STATUS_META[document.validationStatus]
        const busy = busyId === document.id
        return (
          <li
            key={document.id}
            className="bg-card flex flex-wrap items-start gap-3 rounded-xl border border-border/80 p-4 sm:flex-nowrap"
          >
            <div className="min-w-0 flex-1 space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <p className="title-3 truncate">{document.fileName}</p>
                <Badge tone={meta.tone}>{meta.label}</Badge>
                {document.expiryDate ? (
                  <Badge tone={document.expired ? 'warning' : 'neutral'}>
                    {document.expired ? 'Expired' : 'Expires'}{' '}
                    {formatDate(document.expiryDate)}
                  </Badge>
                ) : null}
              </div>
              <p className="caption-2 text-muted-foreground">
                {documentTypeLabel(document.type)} ·{' '}
                {formatFileSize(document.sizeBytes)} · uploaded{' '}
                {formatDate(document.createdAt.slice(0, 10))}
              </p>
              {document.validationNotes ? (
                <p className="caption-2 text-foreground/80">
                  {document.validationNotes}
                </p>
              ) : (
                <p className="caption-2 text-muted-foreground">
                  Not checked yet. Validation applies the type, size, file and
                  expiry rules.
                </p>
              )}
            </div>

            <Button
              type="button"
              variant="outline"
              size="sm"
              className="shrink-0"
              disabled={busy}
              onClick={() => onValidate(document)}
            >
              <ArrowClockwiseIcon
                className={busy ? 'size-4 animate-spin' : 'size-4'}
                aria-hidden
              />
              {busy ? 'Checking…' : 'Check'}
            </Button>
          </li>
        )
      })}
    </ul>
  )
}
