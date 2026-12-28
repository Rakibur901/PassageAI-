import type { ReferenceDataType, SourceStatus } from '@/types/dataSource'
import type { VerificationStatus } from '@/types/verification'

const DATA_TYPE_LABELS: Record<ReferenceDataType, string> = {
  UNIVERSITY: 'University',
  SCHOLARSHIP: 'Scholarship',
  OCCUPATION: 'Occupation',
  HOSPITAL: 'Hospital',
  VISA_REQUIREMENT: 'Visa requirement',
}

export const REFERENCE_DATA_TYPES = Object.keys(
  DATA_TYPE_LABELS,
) as ReferenceDataType[]

export function dataTypeLabel(type: ReferenceDataType): string {
  return DATA_TYPE_LABELS[type]
}

export const SOURCE_STATUSES: Record<
  SourceStatus,
  { label: string; tone: 'success' | 'neutral' | 'warning' }
> = {
  ACTIVE: { label: 'Active', tone: 'success' },
  PAUSED: { label: 'Paused', tone: 'neutral' },
  FAILED: { label: 'Last run failed', tone: 'warning' },
}

export const VERIFICATION_STATUSES: Record<
  VerificationStatus,
  { label: string; tone: 'success' | 'neutral' | 'warning' }
> = {
  PENDING: { label: 'Not checked', tone: 'neutral' },
  VERIFIED: { label: 'Verified', tone: 'success' },
  OUTDATED: { label: 'Outdated', tone: 'warning' },
}

/** `minFundsPerYear` → `Min funds per year`. */
export function fieldLabel(field: string): string {
  const words = field.replace(/([A-Z])/g, ' $1').toLowerCase()
  return words.charAt(0).toUpperCase() + words.slice(1)
}
