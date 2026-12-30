import type { PageResponse } from '@/types/search'
import type {
  DigestPreference,
  DigestSendResult,
  ReminderRecord,
  ReminderStatus,
} from '@/types/reminder'

import { api } from './client'

export async function listReminders(
  page = 0,
  size = 20,
  status?: ReminderStatus,
): Promise<PageResponse<ReminderRecord>> {
  const { data } = await api.get<PageResponse<ReminderRecord>>('/reminders', {
    params: status ? { page, size, status } : { page, size },
  })
  return data
}

export async function dismissReminder(id: string): Promise<void> {
  await api.patch(`/reminders/${id}/dismiss`)
}

export async function getDigestPreference(): Promise<DigestPreference> {
  const { data } = await api.get<DigestPreference>('/reminders/digest')
  return data
}

export async function updateDigestPreference(
  enabled: boolean,
): Promise<DigestPreference> {
  const { data } = await api.put<DigestPreference>('/reminders/digest', {
    enabled,
  })
  return data
}

export async function sendDigestNow(): Promise<DigestSendResult> {
  const { data } = await api.post<DigestSendResult>(
    '/reminders/digest/send-now',
  )
  return data
}
