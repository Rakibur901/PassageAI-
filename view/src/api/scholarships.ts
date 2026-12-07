import type { DegreeLevel } from '@/types/applicant'
import type { PageResponse } from '@/types/search'
import type {
  Scholarship,
  ScholarshipFilters,
} from '@/types/scholarship'
import type { FundingType } from '@/lib/profile-options'

import { api } from './client'

export interface ScholarshipQuery {
  q?: string
  country?: string
  fundingType?: FundingType | ''
  degreeLevel?: DegreeLevel | ''
  deadlineBefore?: string
  openOnly?: boolean
  page: number
  size: number
}

export async function searchScholarships(
  query: ScholarshipQuery,
): Promise<PageResponse<Scholarship>> {
  const { data } = await api.get<PageResponse<Scholarship>>('/scholarships', {
    params: {
      page: query.page,
      size: query.size,
      openOnly: query.openOnly ?? false,
      ...(query.q ? { q: query.q } : {}),
      ...(query.country ? { country: query.country } : {}),
      ...(query.fundingType ? { fundingType: query.fundingType } : {}),
      ...(query.degreeLevel ? { degreeLevel: query.degreeLevel } : {}),
      ...(query.deadlineBefore ? { deadlineBefore: query.deadlineBefore } : {}),
    },
  })
  return data
}

export async function getScholarship(id: string): Promise<Scholarship> {
  const { data } = await api.get<Scholarship>(`/scholarships/${id}`)
  return data
}

export async function getScholarshipFilters(): Promise<ScholarshipFilters> {
  const { data } = await api.get<ScholarshipFilters>('/scholarships/filters')
  return data
}

export async function compareScholarships(
  ids: string[],
): Promise<Scholarship[]> {
  const { data } = await api.get<Scholarship[]>('/scholarships/compare', {
    params: { ids: ids.join(',') },
  })
  return data
}

export async function getScholarshipShortlist(): Promise<Scholarship[]> {
  const { data } = await api.get<Scholarship[]>(
    '/applicants/me/shortlist/scholarships',
  )
  return data
}

export async function addScholarshipToShortlist(id: string): Promise<void> {
  await api.post(`/applicants/me/shortlist/scholarships/${id}`)
}

export async function removeScholarshipFromShortlist(id: string): Promise<void> {
  await api.delete(`/applicants/me/shortlist/scholarships/${id}`)
}
