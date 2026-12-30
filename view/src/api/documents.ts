import type { PageResponse } from '@/types/search'
import type {
  DocumentCheck,
  DocumentRecord,
  DocumentType,
  RegisterLocalDocumentInput,
  UpdateDocumentInput,
  UploadDocumentInput,
} from '@/types/document'

import { api } from './client'

export interface DocumentQuery {
  type?: DocumentType | ''
  page: number
  size: number
}

export async function listDocuments(
  query: DocumentQuery,
): Promise<PageResponse<DocumentRecord>> {
  const { data } = await api.get<PageResponse<DocumentRecord>>('/documents', {
    params: {
      page: query.page,
      size: query.size,
      ...(query.type ? { type: query.type } : {}),
    },
  })
  return data
}

/** Zero-upload privacy registration: sends only verified metadata, never raw files. */
export async function registerLocalDocument(
  input: RegisterLocalDocumentInput,
): Promise<DocumentRecord> {
  const { data } = await api.post<DocumentRecord>('/documents/local', input)
  return data
}

export async function uploadDocument(
  input: UploadDocumentInput,
): Promise<DocumentRecord> {
  const form = new FormData()
  form.append('file', input.file)
  form.append('type', input.type)
  if (input.expiryDate) {
    form.append('expiryDate', input.expiryDate)
  }

  const { data } = await api.post<DocumentRecord>('/documents', form)
  return data
}

export async function downloadDocument(id: string): Promise<Blob> {
  const { data } = await api.get<Blob>(`/documents/${id}/download`, {
    responseType: 'blob',
  })
  return data
}

export async function updateDocument(
  id: string,
  input: UpdateDocumentInput,
): Promise<DocumentRecord> {
  const { data } = await api.patch<DocumentRecord>(`/documents/${id}`, input)
  return data
}

export async function deleteDocument(id: string): Promise<void> {
  await api.delete(`/documents/${id}`)
}

/** Runs the backend rules for one document and returns the stored result. */
export async function validateDocument(id: string): Promise<DocumentRecord> {
  const { data } = await api.post<DocumentRecord>(`/documents/${id}/validate`)
  return data
}

/** The F10 checklist for one application; calculated by the backend. */
export async function getDocumentCheck(
  applicationId: string,
): Promise<DocumentCheck> {
  const { data } = await api.get<DocumentCheck>(
    `/applications/${applicationId}/document-check`,
  )
  return data
}
