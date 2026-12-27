export type GeneratedDocType =
  | 'SOP'
  | 'COVER_LETTER'
  | 'MOTIVATION_LETTER'
  | 'OTHER'

export type GenerationStatus = 'DRAFT' | 'FINAL'

export interface GeneratedDocumentRecord {
  id: string
  applicationId: string | null
  universityName: string | null
  programName: string | null
  docType: GeneratedDocType
  content: string
  version: number
  status: GenerationStatus
  generatedAt: string
  createdAt: string
  updatedAt: string
}

export interface GenerateDocumentInput {
  docType: GeneratedDocType
  applicationId?: string | null
  extraNotes?: string | null
}

export interface UpdateGeneratedDocumentInput {
  content?: string
  status?: GenerationStatus
}
