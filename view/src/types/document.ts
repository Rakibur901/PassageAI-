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

/** Overall answer of the backend document check (F10). */
export type DocumentCheckStatus =
  | 'COMPLETE'
  | 'NEEDS_ATTENTION'
  | 'MISSING_DOCUMENTS'
  | 'NO_REQUIREMENTS'

/** One required document type for an application. */
export interface RequiredDocumentStatus {
  type: DocumentType
  satisfied: boolean
  documentId: string | null
  fileName: string | null
  note: string
}

export interface DocumentCheck {
  applicationId: string
  universityName: string
  programName: string
  country: string | null
  visaType: string | null
  status: DocumentCheckStatus
  summary: string
  requiredCount: number
  satisfiedCount: number
  missingCount: number
  invalidDocumentCount: number
  unvalidatedDocumentCount: number
  requirements: RequiredDocumentStatus[]
  documents: DocumentRecord[]
}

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
  /** True when checked locally in the browser with zero bytes uploaded. */
  localOnly: boolean
  fileSha256: string | null
  externalLink: string | null
  createdAt: string
  updatedAt: string
}

export interface RegisterLocalDocumentInput {
  type: DocumentType
  fileName: string
  contentType: string
  sizeBytes: number
  expiryDate?: string
  fileSha256?: string
  externalLink?: string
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
  externalLink?: string
}
