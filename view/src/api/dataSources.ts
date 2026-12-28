import type {
  CollectedUpdate,
  CollectionResult,
  ReferenceSource,
  ReferenceSourceInput,
} from '@/types/dataSource'
import type { PageResponse } from '@/types/search'

import { api } from './client'

export async function listSources(
  page: number,
  size: number,
): Promise<PageResponse<ReferenceSource>> {
  const { data } = await api.get<PageResponse<ReferenceSource>>(
    '/admin/sources',
    { params: { page, size } },
  )
  return data
}

export async function createSource(
  input: ReferenceSourceInput,
): Promise<ReferenceSource> {
  const { data } = await api.post<ReferenceSource>('/admin/sources', input)
  return data
}

export async function updateSource(
  id: string,
  input: ReferenceSourceInput,
): Promise<ReferenceSource> {
  const { data } = await api.put<ReferenceSource>(`/admin/sources/${id}`, input)
  return data
}

export async function deleteSource(id: string): Promise<void> {
  await api.delete(`/admin/sources/${id}`)
}

export async function collectSource(id: string): Promise<CollectionResult> {
  const { data } = await api.post<CollectionResult>(
    `/admin/sources/${id}/collect`,
  )
  return data
}

export async function listCollectedUpdates(
  page: number,
  size: number,
): Promise<PageResponse<CollectedUpdate>> {
  const { data } = await api.get<PageResponse<CollectedUpdate>>(
    '/admin/collected-updates',
    { params: { page, size } },
  )
  return data
}

export async function reviewCollectedUpdate(
  id: string,
  approved: boolean,
): Promise<void> {
  await api.patch(`/admin/collected-updates/${id}`, { approved })
}
