import type { ReadinessReport } from '@/types/readiness'

import { api } from './client'

export async function getReadiness(): Promise<ReadinessReport> {
  const { data } = await api.get<ReadinessReport>('/applicants/me/readiness')
  return data
}
