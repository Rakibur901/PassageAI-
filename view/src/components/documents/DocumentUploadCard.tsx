import { UploadSimpleIcon } from '@phosphor-icons/react'
import { useRef, useState, type FormEvent } from 'react'

import { getApiErrorMessage } from '@/api/errors'
import { Alert } from '@/components/ui/alert'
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
  MAX_DOCUMENT_BYTES,
} from '@/lib/document-options'
import { formatFileSize } from '@/lib/format'
import type { DocumentType, UploadDocumentInput } from '@/types/document'

const ALLOWED_CONTENT_TYPES = new Set([
  'application/pdf',
  'image/jpeg',
  'image/png',
])

function looksAllowed(file: File): boolean {
  if (ALLOWED_CONTENT_TYPES.has(file.type)) {
    return true
  }
  // Some browsers leave the MIME type empty; fall back to the extension.
  return /\.(pdf|jpe?g|png)$/i.test(file.name)
}

interface DocumentUploadCardProps {
  onUpload: (input: UploadDocumentInput) => Promise<void>
  isUploading: boolean
}

export function DocumentUploadCard({
  onUpload,
  isUploading,
}: DocumentUploadCardProps) {
  const fileInputRef = useRef<HTMLInputElement>(null)
  const [file, setFile] = useState<File | null>(null)
  const [type, setType] = useState<DocumentType>('PASSPORT')
  const [expiryDate, setExpiryDate] = useState('')
  const [error, setError] = useState<string | null>(null)

  function reset() {
    setFile(null)
    setExpiryDate('')
    setError(null)
    if (fileInputRef.current) {
      fileInputRef.current.value = ''
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)

    if (!file) {
      setError('Choose a file to upload.')
      return
    }
    if (file.size === 0) {
      setError('The selected file is empty.')
      return
    }
    if (file.size > MAX_DOCUMENT_BYTES) {
      setError('The file must be 10 MB or smaller.')
      return
    }
    if (!looksAllowed(file)) {
      setError('Only PDF, JPEG and PNG files are allowed.')
      return
    }

    try {
      await onUpload({
        file,
        type,
        expiryDate: expiryDate || undefined,
      })
      reset()
    } catch (uploadError: unknown) {
      setError(getApiErrorMessage(uploadError, 'Unable to upload the document.'))
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Upload a document</CardTitle>
        <CardDescription>
          PDF, JPEG or PNG up to 10 MB. Files are private to your account.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form className="space-y-4" onSubmit={handleSubmit}>
          <div className="space-y-1.5">
            <Label htmlFor="document-file">File</Label>
            <Input
              id="document-file"
              ref={fileInputRef}
              type="file"
              accept={ACCEPTED_UPLOAD_TYPES}
              onChange={(event) => {
                setError(null)
                setFile(event.target.files?.[0] ?? null)
              }}
            />
            {file ? (
              <p className="caption-3 text-muted-foreground">
                {file.name} · {formatFileSize(file.size)}
              </p>
            ) : null}
          </div>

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
              <Label htmlFor="document-expiry">Expiry date (optional)</Label>
              <Input
                id="document-expiry"
                type="date"
                value={expiryDate}
                onChange={(event) => setExpiryDate(event.target.value)}
              />
            </div>
          </div>

          {error ? <Alert variant="destructive">{error}</Alert> : null}

          <Button type="submit" disabled={isUploading}>
            <UploadSimpleIcon className="size-4" aria-hidden />
            {isUploading ? 'Uploading…' : 'Upload document'}
          </Button>
        </form>
      </CardContent>
    </Card>
  )
}
