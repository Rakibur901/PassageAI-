import type {
  ColdEmailInput,
  ColdEmailResult,
  DocumentReviewResult,
  GenerateDocumentInput,
  GeneratedDocType,
  GeneratedDocumentRecord,
  ReviewDocumentInput,
  UpdateGeneratedDocumentInput,
} from '@/types/generatedDocument'
import type { PageResponse } from '@/types/search'

import { api } from './client'

export interface GeneratedDocumentQuery {
  docType?: GeneratedDocType | ''
  applicationId?: string | ''
  page: number
  size: number
}

export async function generateDocument(
  input: GenerateDocumentInput,
): Promise<GeneratedDocumentRecord> {
  const { data } = await api.post<GeneratedDocumentRecord>(
    '/generated-documents',
    input,
  )
  return data
}

export async function listGeneratedDocuments(
  query: GeneratedDocumentQuery,
): Promise<PageResponse<GeneratedDocumentRecord>> {
  const { data } = await api.get<PageResponse<GeneratedDocumentRecord>>(
    '/generated-documents',
    {
      params: {
        page: query.page,
        size: query.size,
        ...(query.docType ? { docType: query.docType } : {}),
        ...(query.applicationId ? { applicationId: query.applicationId } : {}),
      },
    },
  )
  return data
}

export async function getGeneratedDocument(
  id: string,
): Promise<GeneratedDocumentRecord> {
  const { data } = await api.get<GeneratedDocumentRecord>(
    `/generated-documents/${id}`,
  )
  return data
}

export async function updateGeneratedDocument(
  id: string,
  input: UpdateGeneratedDocumentInput,
): Promise<GeneratedDocumentRecord> {
  const { data } = await api.patch<GeneratedDocumentRecord>(
    `/generated-documents/${id}`,
    input,
  )
  return data
}

export async function reviewDocumentDraft(
  input: ReviewDocumentInput,
): Promise<DocumentReviewResult> {
  const { data } = await api.post<DocumentReviewResult>(
    '/generated-documents/review',
    input,
  )
  return data
}

export async function generateColdEmail(
  input: ColdEmailInput,
): Promise<ColdEmailResult> {
  const { data } = await api.post<ColdEmailResult>(
    '/generated-documents/cold-email',
    input,
  )
  return data
}
