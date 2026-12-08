export type DocumentType =
  | 'PASSPORT'
  | 'TRANSCRIPT'
  | 'CV'
  | 'SOP'
  | 'RECOMMENDATION_LETTER'
  | 'BANK_STATEMENT'
  | 'LANGUAGE_CERTIFICATE'
  | 'VISA_FORM'
  | 'PHOTO'
  | 'OTHER'

export type ValidationStatus =
  | 'NOT_VALIDATED'
  | 'VALID'
  | 'INVALID'
  | 'NEEDS_REVIEW'

export interface DocumentRecord {
  id: string
  type: DocumentType
  fileName: string
  contentType: string
  sizeBytes: number
  expiryDate: string | null
  /** Computed by the backend from today's date. */
  expired: boolean
  validationStatus: ValidationStatus
  validationNotes: string | null
  createdAt: string
  updatedAt: string
}

export interface UploadDocumentInput {
  file: File
  type: DocumentType
  expiryDate?: string
}

export interface UpdateDocumentInput {
  fileName?: string
  type?: DocumentType
  expiryDate?: string
}
