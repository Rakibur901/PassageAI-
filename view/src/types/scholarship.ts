import type { DegreeLevel } from './applicant'
import type { FundingType } from '@/lib/profile-options'

export interface Scholarship {
  id: string
  name: string
  provider: string
  country: string
  universityId: string | null
  universityName: string | null
  fundingType: FundingType
  amount: number
  currency: string
  degreeLevel: DegreeLevel
  eligibility: string | null
  deadline: string
  link: string | null
  /** Computed by the backend from today's date. */
  open: boolean
  closingSoon: boolean
  daysUntilDeadline: number
  createdAt: string
  updatedAt: string
}

export interface ScholarshipFilters {
  countries: string[]
  providers: string[]
}
