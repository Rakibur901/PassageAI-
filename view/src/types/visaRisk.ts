export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH'

/** One triggered factor of a saved visa risk assessment. */
export interface RiskFactorRecord {
  category: string
  description: string
  severity: RiskLevel
}

/**
 * Saved visa risk assessment (F14). The score, level, factors and
 * recommendations are calculated and stored by the backend.
 */
export interface VisaRiskAssessment {
  id: string
  applicationId: string
  universityName: string
  programName: string
  riskScore: number
  riskLevel: RiskLevel
  riskFactors: RiskFactorRecord[]
  recommendations: string
  assessedAt: string
}
