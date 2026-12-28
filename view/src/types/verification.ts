import type { ReferenceDataType } from '@/types/dataSource'

export type VerificationStatus = 'PENDING' | 'VERIFIED' | 'OUTDATED'

export interface Verification {
  targetType: ReferenceDataType
  targetId: string
  label: string
  status: VerificationStatus
  /** Email of the admin, or null when nobody checked it or the job expired it. */
  verifiedBy: string | null
  verifiedAt: string | null
  notes: string | null
  /** Null for data an admin typed in. */
  sourceName: string | null
  sourceUrl: string | null
  sourceLastRetrievedAt: string | null
}
