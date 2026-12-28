import type { ApplicationStatus } from '@/types/application'
import type { VerificationStatus } from '@/types/verification'
import type { DegreeLevel } from './applicant'

export type { DegreeLevel }

export type FundingType = 'FULL' | 'PARTIAL' | 'STIPEND'

export type DemandLevel = 'LOW' | 'MEDIUM' | 'HIGH'

export type DocumentType =
  | 'PASSPORT'
  | 'TRANSCRIPT'
  | 'CV'
  | 'SOP'
  | 'RECOMMENDATION_LETTER'
  | 'BANK_STATEMENT'
  | 'LANGUAGE_CERTIFICATE'
  | 'VISA_FORM'
  | 'PHOTO'
  | 'OTHER'

export interface University {
  id: string
  name: string
  country: string
  city: string
  website: string | null
  ranking: number | null
  description: string | null
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface Program {
  id: string
  universityId: string
  universityName: string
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
  createdAt: string
  updatedAt: string
}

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
  createdAt: string
  updatedAt: string
}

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

export interface Hospital {
  id: string
  name: string
  country: string
  city: string
  address: string | null
  website: string | null
  createdAt: string
  updatedAt: string
}

export interface Department {
  id: string
  hospitalId: string
  hospitalName: string
  name: string
  description: string | null
  services: string | null
  createdAt: string
  updatedAt: string
}

export interface VisaRequirement {
  id: string
  country: string
  visaType: string
  minFundsPerYear: number | null
  currency: string | null
  requiredDocuments: DocumentType[]
  processingTimeDays: number | null
  interviewRequired: boolean
  notes: string | null
  createdAt: string
  updatedAt: string
}

export type { PageResponse } from './search'

export interface AdminStats {
  universities: number
  programs: number
  scholarships: number
  occupations: number
  hospitals: number
  departments: number
  visaRequirements: number
}

/** Platform usage counts (F22). Every status is present, including zeros. */
export interface UsageStats {
  totalUsers: number
  activeUsers: number
  activeWindowDays: number
  totalApplications: number
  applicationsByStatus: Record<ApplicationStatus, number>
  documentsUploaded: number
  referenceRecordsByVerification: Record<VerificationStatus, number>
}

/** The admin table is config-driven, so rows are read by column key. */
export type ReferenceRecord = Record<string, unknown>
