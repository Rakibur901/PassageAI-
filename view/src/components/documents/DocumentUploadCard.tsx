import {
  CheckCircleIcon,
  FileMagnifyingGlassIcon,
  LinkSimpleIcon,
  LockKeyIcon,
  ShieldCheckIcon,
  WarningCircleIcon,
} from '@phosphor-icons/react'
import { useRef, useState, type FormEvent } from 'react'

import { getApiErrorMessage } from '@/api/errors'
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
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import {
  ACCEPTED_UPLOAD_TYPES,
  DOCUMENT_TYPE_OPTIONS,
} from '@/lib/document-options'
import { formatFileSize } from '@/lib/format'
import {
  inspectFileLocally,
  type LocalPreflightResult,
} from '@/lib/local-document-check'
import { cn } from '@/lib/utils'
import type {
  DocumentType,
  RegisterLocalDocumentInput,
} from '@/types/document'

type CheckMode = 'inspect' | 'manual'

interface DocumentUploadCardProps {
  onRegisterLocal: (input: RegisterLocalDocumentInput) => Promise<void>
  isSubmitting: boolean
}

export function DocumentUploadCard({
  onRegisterLocal,
  isSubmitting,
}: DocumentUploadCardProps) {
  const fileInputRef = useRef<HTMLInputElement>(null)
  const [mode, setMode] = useState<CheckMode>('inspect')
  const [preflight, setPreflight] = useState<LocalPreflightResult | null>(null)
  const [isInspecting, setIsInspecting] = useState(false)

  const [manualName, setManualName] = useState('')
  const [type, setType] = useState<DocumentType>('PASSPORT')
  const [expiryDate, setExpiryDate] = useState('')
  const [externalLink, setExternalLink] = useState('')
  const [error, setError] = useState<string | null>(null)

  function reset() {
    setPreflight(null)
    setManualName('')
    setExpiryDate('')
    setExternalLink('')
    setError(null)
    if (fileInputRef.current) {
      fileInputRef.current.value = ''
    }
  }

  async function handleFileSelect(selected: File | null) {
    setError(null)
    setPreflight(null)
    if (!selected) {
      return
    }
    setIsInspecting(true)
    try {
      const result = await inspectFileLocally(selected)
      setPreflight(result)
    } catch (inspectError) {
      setError(
        inspectError instanceof Error
          ? inspectError.message
          : 'Unable to inspect this file locally.',
      )
    } finally {
      setIsInspecting(false)
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)

    const trimmedLink = externalLink.trim()
    if (trimmedLink && !trimmedLink.startsWith('https://')) {
      setError('Personal cloud links must start with https:// (e.g. Google Drive or OneDrive).')
      return
    }

    let payload: RegisterLocalDocumentInput
    if (mode === 'inspect') {
      if (!preflight) {
        setError('Pick a file to run the local pre-flight check first (it will never be uploaded).')
        return
      }
      payload = {
        type,
        fileName: preflight.fileName,
        contentType: preflight.contentType,
        sizeBytes: preflight.sizeBytes,
        expiryDate: expiryDate || undefined,
        fileSha256: preflight.sha256 ?? undefined,
        externalLink: trimmedLink || undefined,
      }
    } else {
      const cleanName = manualName.trim()
      if (!cleanName) {
        setError('Enter a label for this document (for example, Passport bio page.pdf).')
        return
      }
      payload = {
        type,
        fileName: cleanName,
        contentType: 'application/pdf',
        sizeBytes: 1024,
        expiryDate: expiryDate || undefined,
        externalLink: trimmedLink || undefined,
      }
    }

    try {
      await onRegisterLocal(payload)
      reset()
    } catch (submitError: unknown) {
      setError(
        getApiErrorMessage(submitError, 'Unable to save this document record.'),
      )
    }
  }

  return (
    <Card>
      <CardHeader>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1">
            <CardTitle className="flex items-center gap-2">
              <ShieldCheckIcon weight="duotone" className="text-success size-5" />
              Zero-Upload Pre-Flight Checker
            </CardTitle>
            <CardDescription>
              Check your passport, NID, photo, or bank statement locally in your browser.
              Zero file bytes ever leave your device—only checklist status and expiry dates
              are saved.
            </CardDescription>
          </div>
          <Badge tone="success">
            <LockKeyIcon weight="fill" className="size-3" />
            0 bytes uploaded
          </Badge>
        </div>

        {/* Mode switch */}
        <div
          role="tablist"
          aria-label="Document registration mode"
          className="bg-muted mt-3 inline-flex w-fit rounded-xl p-1"
        >
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'inspect'}
            onClick={() => {
              setMode('inspect')
              setError(null)
            }}
            className={cn(
              'inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-all',
              mode === 'inspect'
                ? 'bg-card text-foreground shadow-xs'
                : 'text-muted-foreground hover:text-foreground',
            )}
          >
            <FileMagnifyingGlassIcon weight="duotone" className="size-4" />
            Inspect file locally
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'manual'}
            onClick={() => {
              setMode('manual')
              setError(null)
            }}
            className={cn(
              'inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-all',
              mode === 'manual'
                ? 'bg-card text-foreground shadow-xs'
                : 'text-muted-foreground hover:text-foreground',
            )}
          >
            <LinkSimpleIcon weight="duotone" className="size-4" />
            Track by checklist / Drive link
          </button>
        </div>
      </CardHeader>

      <CardContent>
        <form className="space-y-4" onSubmit={handleSubmit}>
          {mode === 'inspect' ? (
            <div className="space-y-2">
              <Label htmlFor="document-file">
                Select file on your device (stays private on this device)
              </Label>
              <Input
                id="document-file"
                ref={fileInputRef}
                type="file"
                accept={ACCEPTED_UPLOAD_TYPES}
                onChange={(event) => {
                  void handleFileSelect(event.target.files?.[0] ?? null)
                }}
              />

              {isInspecting ? (
                <p className="caption-2 text-muted-foreground">
                  Running local format, resolution, and SHA-256 checks in your browser…
                </p>
              ) : null}

              {preflight ? (
                <div className="bg-success-soft/60 border-success/30 space-y-2 rounded-xl border p-3.5 text-xs">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-success inline-flex items-center gap-1.5 font-semibold">
                      <CheckCircleIcon weight="fill" className="size-4" />
                      Local pre-flight check passed (file stays on your device)
                    </span>
                    <span className="text-muted-foreground tabular-nums">
                      {formatFileSize(preflight.sizeBytes)}
                      {preflight.dimensions
                        ? ` · ${preflight.dimensions.width}×${preflight.dimensions.height}px`
                        : ''}
                    </span>
                  </div>
                  <p className="text-muted-foreground break-all">
                    <span className="text-foreground font-medium">
                      {preflight.fileName}
                    </span>
                    {preflight.sha256
                      ? ` · SHA-256: ${preflight.sha256.slice(0, 16)}…`
                      : ''}
                  </p>
                  {preflight.warnings.map((warning) => (
                    <p
                      key={warning}
                      className="text-amber-700 dark:text-amber-400 flex items-start gap-1.5"
                    >
                      <WarningCircleIcon weight="fill" className="mt-0.5 size-3.5 shrink-0" />
                      {warning}
                    </p>
                  ))}
                </div>
              ) : null}
            </div>
          ) : (
            <div className="space-y-1.5">
              <Label htmlFor="manual-document-name">Document label</Label>
              <Input
                id="manual-document-name"
                value={manualName}
                onChange={(event) => setManualName(event.target.value)}
                placeholder="e.g. Passport bio page, Official BSc Transcript, IELTS TRF"
              />
            </div>
          )}

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-1.5">
              <Label htmlFor="document-type">Document type</Label>
              <Select
                id="document-type"
                value={type}
                onChange={(event) =>
                  setType(event.target.value as DocumentType)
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
              <Label htmlFor="document-expiry">Expiry date (recommended for IDs/tests)</Label>
              <Input
                id="document-expiry"
                type="date"
                value={expiryDate}
                onChange={(event) => setExpiryDate(event.target.value)}
              />
            </div>
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="document-link">
              Your private Google Drive / OneDrive / iCloud link (optional)
            </Label>
            <Input
              id="document-link"
              type="url"
              value={externalLink}
              onChange={(event) => setExternalLink(event.target.value)}
              placeholder="https://drive.google.com/file/d/..."
            />
            <p className="caption-5 text-muted-foreground">
              Keep your actual file in your own cloud folder and store only a private bookmark here.
            </p>
          </div>

          {error ? <Alert variant="destructive">{error}</Alert> : null}

          <Button type="submit" disabled={isSubmitting || isInspecting}>
            <ShieldCheckIcon className="size-4" aria-hidden />
            {isSubmitting ? 'Saving record…' : 'Save to checklist (0 bytes uploaded)'}
          </Button>
        </form>
      </CardContent>
    </Card>
  )
}
