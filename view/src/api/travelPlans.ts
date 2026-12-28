import type { TravelPlan } from '@/types/travelPlan'

import { api } from './client'

export async function getDeparturePlan(
  applicationId: string,
): Promise<TravelPlan> {
  const { data } = await api.get<TravelPlan>(
    `/applications/${applicationId}/departure-plan`,
  )
  return data
}

/** Creates the plan, or moves its tasks when the date changed. */
export async function saveDeparturePlan(
  applicationId: string,
  date: string,
): Promise<TravelPlan> {
  const { data } = await api.post<TravelPlan>(
    `/applications/${applicationId}/departure-plan`,
    { date },
  )
  return data
}

export async function getArrivalPlan(
  applicationId: string,
): Promise<TravelPlan> {
  const { data } = await api.get<TravelPlan>(
    `/applications/${applicationId}/arrival-plan`,
  )
  return data
}

/** Creates the plan, or moves its tasks when the date changed. */
export async function saveArrivalPlan(
  applicationId: string,
  date: string,
): Promise<TravelPlan> {
  const { data } = await api.post<TravelPlan>(
    `/applications/${applicationId}/arrival-plan`,
    { date },
  )
  return data
}
