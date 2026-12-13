import type {
  DocumentCheckStatus,
  DocumentType,
  ValidationStatus,
} from '@/types/document'

export const DOCUMENT_TYPE_OPTIONS: ReadonlyArray<{
  value: DocumentType
  label: string
}> = [
  { value: 'PASSPORT', label: 'Passport' },
  { value: 'TRANSCRIPT', label: 'Transcript' },
  { value: 'CV', label: 'CV / résumé' },
  { value: 'SOP', label: 'Statement of purpose' },
  { value: 'RECOMMENDATION_LETTER', label: 'Recommendation letter' },
  { value: 'BANK_STATEMENT', label: 'Bank statement' },
  { value: 'LANGUAGE_CERTIFICATE', label: 'Language certificate' },
  { value: 'VISA_FORM', label: 'Visa form' },
  { value: 'PHOTO', label: 'Photo' },
  { value: 'OTHER', label: 'Other' },
]

export function documentTypeLabel(value: DocumentType): string {
  return (
    DOCUMENT_TYPE_OPTIONS.find((option) => option.value === value)?.label ??
    value
  )
}

export const ACCEPTED_UPLOAD_TYPES =
  '.pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png'

export const MAX_DOCUMENT_BYTES = 10 * 1024 * 1024

export const VALIDATION_STATUS_META: Record<
  ValidationStatus,
  { label: string; tone: 'brand' | 'neutral' | 'success' | 'warning' }
> = {
  NOT_VALIDATED: { label: 'Not checked yet', tone: 'neutral' },
  VALID: { label: 'Valid', tone: 'success' },
  INVALID: { label: 'Invalid', tone: 'warning' },
  NEEDS_REVIEW: { label: 'Needs review', tone: 'warning' },
}

/** Overall application result shown on the F10 page. */
export const DOCUMENT_CHECK_STATUS_META: Record<
  DocumentCheckStatus,
  { label: string; tone: 'brand' | 'neutral' | 'success' | 'warning' }
> = {
  COMPLETE: { label: 'All documents ready', tone: 'success' },
  NEEDS_ATTENTION: { label: 'Needs attention', tone: 'warning' },
  MISSING_DOCUMENTS: { label: 'Missing documents', tone: 'warning' },
  NO_REQUIREMENTS: { label: 'No requirement on file', tone: 'neutral' },
}
