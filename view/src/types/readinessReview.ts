export type ReviewVerdict = 'READY' | 'READY_WITH_WARNINGS' | 'NOT_READY'

export type ReviewOutcome = 'PASS' | 'WARNING' | 'BLOCKER'

export type ReviewArea =
  | 'PROFILE'
  | 'LANGUAGE'
  | 'DOCUMENTS'
  | 'FUNDS'
  | 'VISA_RISK'
  | 'TASKS'

export interface ReviewItem {
  area: ReviewArea
  outcome: ReviewOutcome
  detail: string
}

export interface ReadinessReview {
  applicationId: string
  universityName: string
  programName: string
  verdict: ReviewVerdict
  summary: string
  readinessScore: number
  blockerCount: number
  warningCount: number
  items: ReviewItem[]
}
