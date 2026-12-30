import {
  ArrowSquareOutIcon,
  DownloadSimpleIcon,
  FileIcon,
  FileImageIcon,
  FilePdfIcon,
  LockKeyIcon,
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
    <ul className="space-y-2.5">
      {documents.map((document) => {
        const validation = VALIDATION_STATUS_META[document.validationStatus]
        return (
          <li
            key={document.id}
            className="bg-card flex flex-wrap items-start gap-3 rounded-2xl border border-border/80 p-4 sm:flex-nowrap sm:items-center"
          >
            <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-xl">
              {documentIcon(document.contentType)}
            </span>

            <div className="min-w-0 flex-1 space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <p className="title-3 truncate">{document.fileName}</p>
                {document.localOnly ? (
                  <Badge tone="success">
                    <LockKeyIcon weight="fill" className="size-3" />
                    On your device
                  </Badge>
                ) : null}
              </div>
              <p className="caption-2 text-muted-foreground">
                {documentTypeLabel(document.type)} ·{' '}
                {formatFileSize(document.sizeBytes)} · checked{' '}
                {formatDate(document.createdAt.slice(0, 10))}
                {document.fileSha256
                  ? ` · SHA-256 ${document.fileSha256.slice(0, 10)}…`
                  : ''}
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
              {document.externalLink ? (
                <Button
                  type="button"
                  variant="ghost"
                  size="icon-sm"
                  asChild
                  aria-label={`Open personal link for ${document.fileName}`}
                  title="Open your private Drive / cloud link"
                >
                  <a
                    href={document.externalLink}
                    target="_blank"
                    rel="noopener noreferrer"
                  >
                    <ArrowSquareOutIcon className="size-4" />
                  </a>
                </Button>
              ) : null}

              {!document.localOnly ? (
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
              ) : null}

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
