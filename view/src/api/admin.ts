import { api } from './client'
import type {
  AdminStats,
  PageResponse,
  ReferenceRecord,
  UsageStats,
} from '@/types/reference'

export type AdminResource =
  | 'universities'
  | 'programs'
  | 'scholarships'
  | 'occupations'
  | 'hospitals'
  | 'departments'
  | 'visa-requirements'

export async function listReference<T = ReferenceRecord>(
  resource: AdminResource,
  page: number,
  size: number,
  q?: string,
): Promise<PageResponse<T>> {
  const { data } = await api.get<PageResponse<T>>(`/admin/${resource}`, {
    params: { page, size, ...(q ? { q } : {}) },
  })
  return data
}

export async function createReference<T = ReferenceRecord>(
  resource: AdminResource,
  payload: Record<string, unknown>,
): Promise<T> {
  const { data } = await api.post<T>(`/admin/${resource}`, payload)
  return data
}

export async function updateReference<T = ReferenceRecord>(
  resource: AdminResource,
  id: string,
  payload: Record<string, unknown>,
): Promise<T> {
  const { data } = await api.put<T>(`/admin/${resource}/${id}`, payload)
  return data
}

export async function deleteReference(
  resource: AdminResource,
  id: string,
): Promise<void> {
  await api.delete(`/admin/${resource}/${id}`)
}

export async function getAdminStats(): Promise<AdminStats> {
  const { data } = await api.get<AdminStats>('/admin/stats')
  return data
}

export async function getUsageStats(): Promise<UsageStats> {
  const { data } = await api.get<UsageStats>('/admin/usage')
  return data
}
