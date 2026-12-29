import type { ReadinessReview } from '@/types/readinessReview'

import { api } from './client'

export async function getReadinessReview(
  applicationId: string,
): Promise<ReadinessReview> {
  const { data } = await api.get<ReadinessReview>(
    `/applications/${applicationId}/readiness-review`,
  )
  return data
}
