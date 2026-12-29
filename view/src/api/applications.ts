import type { PageResponse } from '@/types/search'
import type {
  ApplicationDetail,
  ApplicationProgress,
  ApplicationStatus,
  ApplicationSummary,
  CreateApplicationInput,
  TaskRecord,
  TaskStatus,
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

export type EditableTaskStatus = Exclude<TaskStatus, 'OVERDUE'>

export async function updateTaskStatus(
  taskId: string,
  status: EditableTaskStatus,
): Promise<TaskRecord> {
  const { data } = await api.patch<TaskRecord>(`/tasks/${taskId}/status`, {
    status,
  })
  return data
}

export async function getApplicationProgress(
  id: string,
): Promise<ApplicationProgress> {
  const { data } = await api.get<ApplicationProgress>(
    `/applications/${id}/progress`,
  )
  return data
}

export async function updateApplicationStatus(
  id: string,
  status: ApplicationStatus,
): Promise<ApplicationProgress> {
  const { data } = await api.patch<ApplicationProgress>(
    `/applications/${id}/status`,
    { status },
  )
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
