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

export interface ReviewDocumentInput {
  docType: GeneratedDocType
  content: string
  applicationId?: string | null
  targetUniversity?: string | null
  targetProgram?: string | null
}

export interface DocumentReviewResult {
  overallScore: number
  clarityScore: number
  structureScore: number
  fitScore: number
  wordCount: number
  summary: string
  strengths: string[]
  improvements: string[]
}
