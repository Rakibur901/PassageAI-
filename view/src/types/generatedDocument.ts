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

export type ReviewMode = 'ESSAY' | 'CV'

export interface ReviewDocumentInput {
  docType: GeneratedDocType
  content: string
  reviewMode?: ReviewMode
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

export interface ColdEmailInput {
  professorName: string
  universityName: string
  programName?: string | null
  researchTopic: string
  paperOrLab?: string | null
  applicantName?: string | null
  applicantSummary: string
  intendedIntake?: string | null
  country?: string | null
}

export interface ColdEmailResult {
  subject: string
  body: string
}

export interface RagCitation {
  id: string
  country: string
  title: string
  authority: string
  url: string
  snippet: string
  score: number
  method: string
}

export interface RagQueryResult {
  answer: string
  citations: RagCitation[]
  retrievalMethod: string
}
