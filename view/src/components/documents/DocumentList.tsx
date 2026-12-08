import {
  DownloadSimpleIcon,
  FileIcon,
  FileImageIcon,
  FilePdfIcon,
  PencilSimpleIcon,
  TrashIcon,
} from '@phosphor-icons/react'
import type { ReactNode } from 'react'

import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { VALIDATION_STATUS_META, documentTypeLabel } from '@/lib/document-options'
import { formatDate, formatFileSize } from '@/lib/format'
import type { DocumentRecord } from '@/types/document'

function documentIcon(contentType: string): ReactNode {
  if (contentType === 'application/pdf') {
    return <FilePdfIcon className="size-5" aria-hidden />
  }
  if (contentType.startsWith('image/')) {
    return <FileImageIcon className="size-5" aria-hidden />
  }
  return <FileIcon className="size-5" aria-hidden />
}

interface DocumentListProps {
  documents: DocumentRecord[]
  busyId: string | null
  onDownload: (document: DocumentRecord) => void
  onEdit: (document: DocumentRecord) => void
  onDelete: (document: DocumentRecord) => void
}

export function DocumentList({
  documents,
  busyId,
  onDownload,
  onEdit,
  onDelete,
}: DocumentListProps) {
  return (
    <ul className="space-y-2">
      {documents.map((document) => {
        const validation = VALIDATION_STATUS_META[document.validationStatus]
        return (
          <li
            key={document.id}
            className="bg-card flex flex-wrap items-start gap-3 rounded-xl border border-border/80 p-4 sm:flex-nowrap sm:items-center"
          >
            <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
              {documentIcon(document.contentType)}
            </span>

            <div className="min-w-0 flex-1 space-y-1">
              <p className="title-3 truncate">{document.fileName}</p>
              <p className="caption-2 text-muted-foreground">
                {documentTypeLabel(document.type)} ·{' '}
                {formatFileSize(document.sizeBytes)} · uploaded{' '}
                {formatDate(document.createdAt.slice(0, 10))}
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              {document.expiryDate ? (
                <Badge tone={document.expired ? 'warning' : 'neutral'}>
                  {document.expired ? 'Expired' : 'Expires'}{' '}
                  {formatDate(document.expiryDate)}
                </Badge>
              ) : null}
              <Badge tone={validation.tone}>{validation.label}</Badge>
            </div>

            <div className="flex items-center gap-1">
              <Button
                type="button"
                variant="ghost"
                size="icon-sm"
                aria-label={`Download ${document.fileName}`}
                disabled={busyId === document.id}
                onClick={() => onDownload(document)}
              >
                <DownloadSimpleIcon className="size-4" />
              </Button>
              <Button
                type="button"
                variant="ghost"
                size="icon-sm"
                aria-label={`Edit ${document.fileName}`}
                onClick={() => onEdit(document)}
              >
                <PencilSimpleIcon className="size-4" />
              </Button>
              <Button
                type="button"
                variant="ghost"
                size="icon-sm"
                aria-label={`Delete ${document.fileName}`}
                className="text-destructive hover:text-destructive"
                onClick={() => onDelete(document)}
              >
                <TrashIcon className="size-4" />
              </Button>
            </div>
          </li>
        )
      })}
    </ul>
  )
}
