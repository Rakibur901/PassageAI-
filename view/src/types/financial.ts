/**
 * An application's relocation cost plan (F12). Totals and funding totals are
 * always calculated by the backend. `saved` is false for the draft returned
 * before the applicant saves their first plan.
 */
export interface FinancialPlan {
  id: string | null
  applicationId: string
  universityName: string
  programName: string
  currency: string
  durationYears: number
  tuitionPerYear: number
  accommodation: number
  transportation: number
  livingCost: number
  insurance: number
  visaFees: number
  otherCosts: number
  availableFunds: number
  scholarshipAmount: number
  totalEstimatedCost: number
  fundingGap: number
  saved: boolean
  createdAt: string | null
  updatedAt: string | null
}

export interface SaveFinancialPlanInput {
  currency: string
  durationYears: number
  tuitionPerYear: number
  accommodation: number
  transportation: number
  livingCost: number
  insurance: number
  visaFees: number
  otherCosts: number
  availableFunds: number
  scholarshipAmount: number
}

/**
 * Proof of funds result for one application (F13). All amounts, gaps and the
 * pass/fail verdict come from the backend. `meetsVisaMinimum` and the visa
 * minimum amounts are null when no comparable visa minimum is on file.
 */
export interface ProofOfFundsAssessment {
  applicationId: string
  universityName: string
  programName: string
  country: string | null
  currency: string
  durationYears: number
  planSaved: boolean
  totalEstimatedCost: number
  availableFunds: number
  scholarshipAmount: number
  totalFunding: number
  fundingGap: number
  visaRequirementFound: boolean
  visaType: string | null
  visaCurrency: string | null
  visaMinimumPerYear: number | null
  visaMinimumTotal: number | null
  visaFundingGap: number | null
  meetsVisaMinimum: boolean | null
  passed: boolean
  summary: string
}
