import { api } from './client'
import type { DegreeLevel } from '@/types/applicant'
import type {
  DemandLevel,
  Occupation,
  OccupationFilters,
} from '@/types/occupation'
import type { PageResponse } from '@/types/search'

export interface OccupationQuery {
  q?: string
  skill?: string
  country?: string
  qualification?: DegreeLevel | ''
  demandLevel?: DemandLevel | ''
  page: number
  size: number
}

export async function searchOccupations(
  query: OccupationQuery,
): Promise<PageResponse<Occupation>> {
  const { data } = await api.get<PageResponse<Occupation>>('/occupations', {
    params: {
      page: query.page,
      size: query.size,
      ...(query.q ? { q: query.q } : {}),
      ...(query.skill ? { skill: query.skill } : {}),
      ...(query.country ? { country: query.country } : {}),
      ...(query.qualification ? { qualification: query.qualification } : {}),
      ...(query.demandLevel ? { demandLevel: query.demandLevel } : {}),
    },
  })
  return data
}

export async function getOccupation(id: string): Promise<Occupation> {
  const { data } = await api.get<Occupation>(`/occupations/${id}`)
  return data
}

export async function compareOccupations(
  ids: string[],
): Promise<Occupation[]> {
  const { data } = await api.get<Occupation[]>('/occupations/compare', {
    params: { ids: ids.join(',') },
  })
  return data
}

export async function getOccupationFilters(): Promise<OccupationFilters> {
  const { data } = await api.get<OccupationFilters>('/occupations/filters')
  return data
}
