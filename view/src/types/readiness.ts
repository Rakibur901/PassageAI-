/** Applicant readiness summary (F2), calculated by the backend. */
export interface ReadinessReport {
  /** Whole number from 0 to 100. */
  score: number
  /** Actionable steps, already phrased for the applicant by the backend. */
  missingItems: string[]
  /** Points earned in each of the four blocks. */
  breakdown: {
    profile: number
    documents: number
    language: number
    funds: number
  }
}
