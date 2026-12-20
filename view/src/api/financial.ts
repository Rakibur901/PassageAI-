import type {
  FinancialPlan,
  ProofOfFundsAssessment,
  SaveFinancialPlanInput,
} from '@/types/financial'

import { api } from './client'

export async function getFinancialPlan(
  applicationId: string,
): Promise<FinancialPlan> {
  const { data } = await api.get<FinancialPlan>(
    `/applications/${applicationId}/financial-plan`,
  )
  return data
}

export async function saveFinancialPlan(
  applicationId: string,
  input: SaveFinancialPlanInput,
): Promise<FinancialPlan> {
  const { data } = await api.put<FinancialPlan>(
    `/applications/${applicationId}/financial-plan`,
    input,
  )
  return data
}

export async function getProofOfFundsAssessment(
  applicationId: string,
): Promise<ProofOfFundsAssessment> {
  const { data } = await api.get<ProofOfFundsAssessment>(
    `/applications/${applicationId}/financial-plan/assessment`,
  )
  return data
}
