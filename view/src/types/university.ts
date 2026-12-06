import type { DegreeLevel } from './applicant'

export interface UniversitySummary {
  id: string
  name: string
  country: string
  city: string
  website: string | null
  ranking: number | null
  description: string | null
  active: boolean
  programCount: number
  minTuitionPerYear: number | null
  tuitionCurrency: string | null
  createdAt: string
  updatedAt: string
}

export interface UniversityProgram {
  id: string
  name: string
  degreeLevel: DegreeLevel
  field: string
  durationMonths: number
  tuitionPerYear: number
  currency: string
  minGpa: number | null
  minLanguageScore: number | null
  intake: string | null
  applicationDeadline: string | null
  /** null means the profile lacks the GPA or score needed to decide. */
  eligible: boolean | null
  eligibilityGaps: string[]
}

export interface UniversityDetail {
  id: string
  name: string
  country: string
  city: string
  website: string | null
  ranking: number | null
  description: string | null
  active: boolean
  programs: UniversityProgram[]
  programCount: number
  minTuitionPerYear: number | null
  tuitionCurrency: string | null
  createdAt: string
  updatedAt: string
}

export interface UniversityFilters {
  countries: string[]
  cities: string[]
  programFields: string[]
}
