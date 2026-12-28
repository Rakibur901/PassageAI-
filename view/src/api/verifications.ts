import type { ReferenceDataType } from '@/types/dataSource'
import type { PageResponse } from '@/types/search'
import type { Verification, VerificationStatus } from '@/types/verification'

import { api } from './client'

export async function listVerifications(
  type: ReferenceDataType,
  page: number,
  size: number,
  q?: string,
): Promise<PageResponse<Verification>> {
  const { data } = await api.get<PageResponse<Verification>>(
    '/admin/verifications',
    { params: { type, page, size, ...(q ? { q } : {}) } },
  )
  return data
}

export async function saveVerification(
  type: ReferenceDataType,
  targetId: string,
  status: Exclude<VerificationStatus, 'PENDING'>,
  notes: string | null,
): Promise<Verification> {
  const { data } = await api.patch<Verification>(
    `/admin/verifications/${type}/${targetId}`,
    { status, notes },
  )
  return data
}
