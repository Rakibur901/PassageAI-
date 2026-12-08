import type { PageResponse } from '@/types/search'
import type {
  ApplicationDetail,
  ApplicationSummary,
  CreateApplicationInput,
  TimelineRecord,
} from '@/types/application'

import { api } from './client'

export async function createApplication(
  input: CreateApplicationInput,
): Promise<ApplicationDetail> {
  const { data } = await api.post<ApplicationDetail>('/applications', input)
  return data
}

export async function listApplications(
  page: number,
  size: number,
): Promise<PageResponse<ApplicationSummary>> {
  const { data } = await api.get<PageResponse<ApplicationSummary>>(
    '/applications',
    { params: { page, size } },
  )
  return data
}

export async function getApplication(
  id: string,
): Promise<ApplicationDetail> {
  const { data } = await api.get<ApplicationDetail>(`/applications/${id}`)
  return data
}

export async function getTimeline(id: string): Promise<TimelineRecord> {
  const { data } = await api.get<TimelineRecord>(
    `/applications/${id}/timeline`,
  )
  return data
}

export async function regenerateTimeline(
  id: string,
): Promise<TimelineRecord> {
  const { data } = await api.post<TimelineRecord>(
    `/applications/${id}/timeline`,
  )
  return data
}
