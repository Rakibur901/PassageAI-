import type {
  InterviewSession,
  InterviewSessionSummary,
} from '@/types/interview'
import type { PageResponse } from '@/types/search'

import { api } from './client'

export async function listInterviewSessions(
  applicationId: string,
  page = 0,
  size = 10,
): Promise<PageResponse<InterviewSessionSummary>> {
  const { data } = await api.get<PageResponse<InterviewSessionSummary>>(
    `/applications/${applicationId}/interviews`,
    { params: { page, size } },
  )
  return data
}

export async function startInterview(
  applicationId: string,
): Promise<InterviewSession> {
  const { data } = await api.post<InterviewSession>(
    `/applications/${applicationId}/interviews`,
  )
  return data
}

export async function getInterviewSession(
  interviewId: string,
): Promise<InterviewSession> {
  const { data } = await api.get<InterviewSession>(
    `/interviews/${interviewId}`,
  )
  return data
}

export async function answerInterview(
  interviewId: string,
  content: string,
): Promise<InterviewSession> {
  const { data } = await api.post<InterviewSession>(
    `/interviews/${interviewId}/answer`,
    { content },
  )
  return data
}

export async function finishInterview(
  interviewId: string,
): Promise<InterviewSession> {
  const { data } = await api.post<InterviewSession>(
    `/interviews/${interviewId}/finish`,
  )
  return data
}
