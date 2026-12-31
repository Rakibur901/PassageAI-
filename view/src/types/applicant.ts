export type DegreeLevel =
  | 'HIGH_SCHOOL'
  | 'DIPLOMA'
  | 'BACHELOR'
  | 'MASTER'
  | 'PHD'

export type LanguageTestType =
  | 'IELTS'
  | 'TOEFL'
  | 'PTE'
  | 'DUOLINGO'
  | 'OTHER'

export type StandardizedTestType = 'SAT' | 'GRE' | 'GMAT' | 'ACT'

export interface Education {
  id: string
  institution: string
  degreeLevel: DegreeLevel
  fieldOfStudy: string
  country: string | null
  startDate: string
  endDate: string | null
  gpa: number | null
  gradingScale: number | null
}

export interface WorkExperience {
  id: string
  employer: string
  jobTitle: string
  startDate: string
  endDate: string | null
  current: boolean
  description: string | null
}

export interface LanguageTest {
  id: string
  testType: LanguageTestType
  overallScore: number
  testDate: string
  expiryDate: string | null
}

export interface StandardizedTest {
  id: string
  testType: StandardizedTestType
  totalScore: number
  verbalScore: number | null
  quantScore: number | null
  writingScore: number | null
  testDate: string
  expiryDate: string | null
}

export interface ApplicantProfile {
  id: string
  email: string
  fullName: string
  dateOfBirth: string | null
  nationality: string | null
  countryOfResidence: string | null
  phone: string | null
  targetCountry: string | null
  targetDegreeLevel: DegreeLevel | null
  targetField: string | null
  intendedIntake: string | null
  yearlyBudget: number | null
  budgetCurrency: string | null
  completionPercent: number
  complete: boolean
  educations: Education[]
  workExperiences: WorkExperience[]
  languageTests: LanguageTest[]
  standardizedTests?: StandardizedTest[]
  createdAt: string
  updatedAt: string
}

export interface UpdateProfilePayload {
  fullName: string
  dateOfBirth: string | null
  nationality: string | null
  countryOfResidence: string | null
  phone: string | null
  targetCountry: string | null
  targetDegreeLevel: DegreeLevel | null
  targetField: string | null
  intendedIntake: string | null
  yearlyBudget: number | null
  budgetCurrency: string | null
}

export interface EducationPayload {
  institution: string
  degreeLevel: DegreeLevel
  fieldOfStudy: string
  country: string | null
  startDate: string
  endDate: string | null
  gpa: number | null
  gradingScale: number | null
}

export interface WorkExperiencePayload {
  employer: string
  jobTitle: string
  startDate: string
  endDate: string | null
  current: boolean
  description: string | null
}

export interface LanguageTestPayload {
  testType: LanguageTestType
  overallScore: number
  testDate: string
  expiryDate: string | null
}

export interface StandardizedTestPayload {
  testType: StandardizedTestType
  totalScore: number
  verbalScore: number | null
  quantScore: number | null
  writingScore: number | null
  testDate: string
  expiryDate: string | null
}
