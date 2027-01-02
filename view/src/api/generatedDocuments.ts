import type {
  ColdEmailInput,
  ColdEmailResult,
  DocumentReviewResult,
  GenerateDocumentInput,
  GeneratedDocType,
  GeneratedDocumentRecord,
  RagCitation,
  RagQueryResult,
  ReviewDocumentInput,
  UpdateGeneratedDocumentInput,
} from '@/types/generatedDocument'
import type { PageResponse } from '@/types/search'

import { api, TOKEN_STORAGE_KEY } from './client'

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

export async function askGroundedKnowledge(
  question: string,
  country?: string | null,
): Promise<RagQueryResult> {
  const { data } = await api.post<RagQueryResult>('/ai/ask', {
    question,
    country: country || null,
    topK: 3,
  })
  return data
}

export interface StreamGenerateCallbacks {
  onCitations?: (citations: RagCitation[]) => void
  onDelta?: (chunk: string) => void
  onSaved?: (document: GeneratedDocumentRecord) => void
  signal?: AbortSignal
}

/**
 * Streams a document draft token-by-token via Server-Sent Events (SSE) using
 * native fetch + ReadableStream so text appears immediately as the AI writes.
 */
export async function streamGenerateDocument(
  input: GenerateDocumentInput,
  callbacks: StreamGenerateCallbacks,
): Promise<void> {
  const baseUrl = (api.defaults.baseURL ?? '/api').replace(/\/$/, '')
  const token = (() => {
    try {
      return localStorage.getItem(TOKEN_STORAGE_KEY)
    } catch {
      return null
    }
  })()

  const response = await fetch(`${baseUrl}/generated-documents/stream`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify(input),
    signal: callbacks.signal,
  })

  if (!response.ok || !response.body) {
    throw new Error(`Streaming request failed (${response.status}).`)
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  const handleFrame = (rawFrame: string) => {
    let eventName = 'message'
    const dataLines: string[] = []
    for (const rawLine of rawFrame.split(/\r?\n/)) {
      if (rawLine.startsWith('event:')) {
        eventName = rawLine.slice(6).trim()
      } else if (rawLine.startsWith('data:')) {
        dataLines.push(rawLine.slice(5).trim())
      }
    }
    if (dataLines.length === 0) return
    const payloadRaw = dataLines.join('\n')
    try {
      const parsed = JSON.parse(payloadRaw) as unknown
      if (eventName === 'citations' && Array.isArray(parsed)) {
        callbacks.onCitations?.(parsed as RagCitation[])
      } else if (
        eventName === 'delta' &&
        parsed &&
        typeof parsed === 'object' &&
        'text' in parsed &&
        typeof (parsed as { text: unknown }).text === 'string'
      ) {
        callbacks.onDelta?.((parsed as { text: string }).text)
      } else if (eventName === 'saved' && parsed && typeof parsed === 'object') {
        callbacks.onSaved?.(parsed as GeneratedDocumentRecord)
      } else if (
        eventName === 'error' &&
        parsed &&
        typeof parsed === 'object' &&
        'detail' in parsed
      ) {
        throw new Error(String((parsed as { detail: unknown }).detail))
      }
    } catch (err) {
      if (eventName === 'error' && err instanceof Error) {
        throw err
      }
    }
  }

  while (true) {
    const { value, done } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    const parts = buffer.split(/\r?\n\r?\n/)
    buffer = parts.pop() ?? ''
    for (const part of parts) {
      if (part.trim()) {
        handleFrame(part)
      }
    }
  }
  if (buffer.trim()) {
    handleFrame(buffer)
  }
}
