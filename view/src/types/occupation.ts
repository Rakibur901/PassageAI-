import type { DegreeLevel } from './applicant'
import type { DemandLevel } from './reference'

export type { DemandLevel }

export interface Occupation {
  id: string
  title: string
  code: string | null
  description: string | null
  requiredSkills: string[]
  minQualification: DegreeLevel
  demandLevel: DemandLevel
  averageSalary: number | null
  currency: string | null
  country: string
  createdAt: string
  updatedAt: string
}

export interface OccupationFilters {
  skills: string[]
  countries: string[]
}
