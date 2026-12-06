import { api } from './client'
import type { DegreeLevel } from '@/types/applicant'
import type { PageResponse } from '@/types/search'
import type {
  UniversityDetail,
  UniversityFilters,
  UniversitySummary,
} from '@/types/university'

export interface UniversityQuery {
  q?: string
  country?: string
  city?: string
  program?: string
  degreeLevel?: DegreeLevel | ''
  maxTuition?: number
  currency?: string
  page: number
  size: number
}

export async function searchUniversities(
  query: UniversityQuery,
): Promise<PageResponse<UniversitySummary>> {
  const { data } = await api.get<PageResponse<UniversitySummary>>('/universities', {
    params: {
      page: query.page,
      size: query.size,
      ...(query.q ? { q: query.q } : {}),
      ...(query.country ? { country: query.country } : {}),
      ...(query.city ? { city: query.city } : {}),
      ...(query.program ? { program: query.program } : {}),
      ...(query.degreeLevel ? { degreeLevel: query.degreeLevel } : {}),
      ...(query.maxTuition !== undefined
        ? { maxTuition: query.maxTuition }
        : {}),
      ...(query.currency ? { currency: query.currency } : {}),
    },
  })
  return data
}

export async function getUniversity(id: string): Promise<UniversityDetail> {
  const { data } = await api.get<UniversityDetail>(`/universities/${id}`)
  return data
}

export async function compareUniversities(
  ids: string[],
): Promise<UniversityDetail[]> {
  const { data } = await api.get<UniversityDetail[]>('/universities/compare', {
    params: { ids: ids.join(',') },
  })
  return data
}

export async function getUniversityFilters(): Promise<UniversityFilters> {
  const { data } = await api.get<UniversityFilters>('/universities/filters')
  return data
}

export async function getUniversityShortlist(): Promise<UniversitySummary[]> {
  const { data } = await api.get<UniversitySummary[]>(
    '/applicants/me/shortlist/universities',
  )
  return data
}

export async function addUniversityToShortlist(id: string): Promise<void> {
  await api.post(`/applicants/me/shortlist/universities/${id}`)
}

export async function removeUniversityFromShortlist(id: string): Promise<void> {
  await api.delete(`/applicants/me/shortlist/universities/${id}`)
}
