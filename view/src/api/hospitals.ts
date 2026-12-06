import { api } from './client'
import type { PageResponse } from '@/types/search'
import type {
  Department,
  HospitalDetail,
  HospitalFilters,
  HospitalSummary,
} from '@/types/hospital'

export interface HospitalQuery {
  q?: string
  country?: string
  city?: string
  department?: string
  service?: string
  page: number
  size: number
}

export async function searchHospitals(
  query: HospitalQuery,
): Promise<PageResponse<HospitalSummary>> {
  const { data } = await api.get<PageResponse<HospitalSummary>>('/hospitals', {
    params: {
      page: query.page,
      size: query.size,
      ...(query.q ? { q: query.q } : {}),
      ...(query.country ? { country: query.country } : {}),
      ...(query.city ? { city: query.city } : {}),
      ...(query.department ? { department: query.department } : {}),
      ...(query.service ? { service: query.service } : {}),
    },
  })
  return data
}

export async function getHospital(id: string): Promise<HospitalDetail> {
  const { data } = await api.get<HospitalDetail>(`/hospitals/${id}`)
  return data
}

export async function getHospitalFilters(): Promise<HospitalFilters> {
  const { data } = await api.get<HospitalFilters>('/hospitals/filters')
  return data
}

export async function compareDepartments(ids: string[]): Promise<Department[]> {
  const { data } = await api.get<Department[]>('/departments/compare', {
    params: { ids: ids.join(',') },
  })
  return data
}
