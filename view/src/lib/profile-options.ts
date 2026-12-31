import type {
  DegreeLevel,
  LanguageTestType,
  StandardizedTestType,
} from '@/types/applicant'

export const DEGREE_LEVEL_OPTIONS: ReadonlyArray<{
  value: DegreeLevel
  label: string
}> = [
  { value: 'HIGH_SCHOOL', label: 'High school' },
  { value: 'DIPLOMA', label: 'Diploma' },
  { value: 'BACHELOR', label: "Bachelor's" },
  { value: 'MASTER', label: "Master's" },
  { value: 'PHD', label: 'PhD' },
]

export const LANGUAGE_TEST_OPTIONS: ReadonlyArray<{
  value: LanguageTestType
  label: string
}> = [
  { value: 'IELTS', label: 'IELTS' },
  { value: 'TOEFL', label: 'TOEFL' },
  { value: 'PTE', label: 'PTE' },
  { value: 'DUOLINGO', label: 'Duolingo' },
  { value: 'OTHER', label: 'Other' },
]

export function degreeLevelLabel(value: DegreeLevel): string {
  return (
    DEGREE_LEVEL_OPTIONS.find((option) => option.value === value)?.label ??
    value
  )
}

export function languageTestLabel(value: LanguageTestType): string {
  return (
    LANGUAGE_TEST_OPTIONS.find((option) => option.value === value)?.label ??
    value
  )
}

export type FundingType = 'FULL' | 'PARTIAL' | 'STIPEND'

export const FUNDING_TYPE_OPTIONS: ReadonlyArray<{
  value: FundingType
  label: string
}> = [
  { value: 'FULL', label: 'Full funding' },
  { value: 'PARTIAL', label: 'Partial funding' },
  { value: 'STIPEND', label: 'Stipend' },
]

export function fundingTypeLabel(value: FundingType): string {
  return (
    FUNDING_TYPE_OPTIONS.find((option) => option.value === value)?.label ??
    value
  )
}

export const STANDARDIZED_TEST_OPTIONS: ReadonlyArray<{
  value: StandardizedTestType
  label: string
  rangeHint: string
}> = [
  { value: 'SAT', label: 'SAT (400–1600)', rangeHint: 'R&W 200–800 + Math 200–800' },
  { value: 'GRE', label: 'GRE (260–340)', rangeHint: 'Verbal 130–170 + Quant 130–170 + AW 0–6' },
  { value: 'GMAT', label: 'GMAT Focus (205–805)', rangeHint: 'Valid for 5 years' },
  { value: 'ACT', label: 'ACT (1–36)', rangeHint: 'Composite score · valid for 5 years' },
]

export function standardizedTestLabel(value: StandardizedTestType): string {
  if (value === 'GMAT') {
    return 'GMAT Focus'
  }
  return value
}
