import type { VisaRiskAssessment } from '@/types/visaRisk'

import { api } from './client'

export async function getLatestVisaRisk(
  applicationId: string,
): Promise<VisaRiskAssessment> {
  const { data } = await api.get<VisaRiskAssessment>(
    `/applications/${applicationId}/visa-risk`,
  )
  return data
}

export async function runVisaRiskAssessment(
  applicationId: string,
): Promise<VisaRiskAssessment> {
  const { data } = await api.post<VisaRiskAssessment>(
    `/applications/${applicationId}/visa-risk`,
  )
  return data
}
