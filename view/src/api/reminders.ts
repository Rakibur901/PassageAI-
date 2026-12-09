import type { PageResponse } from '@/types/search'
import type { ReminderRecord, ReminderStatus } from '@/types/reminder'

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
