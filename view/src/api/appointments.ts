import type { PageResponse } from '@/types/search'
import type {
  AppointmentRecord,
  AppointmentStatus,
  CreateAppointmentInput,
  UpdateAppointmentInput,
} from '@/types/appointment'

import { api } from './client'

export async function scheduleAppointment(
  applicationId: string,
  input: CreateAppointmentInput,
): Promise<AppointmentRecord> {
  const { data } = await api.post<AppointmentRecord>(
    `/applications/${applicationId}/appointments`,
    input,
  )
  return data
}

export async function listAppointments(
  applicationId: string,
  page: number,
  size: number,
): Promise<PageResponse<AppointmentRecord>> {
  const { data } = await api.get<PageResponse<AppointmentRecord>>(
    `/applications/${applicationId}/appointments`,
    { params: { page, size } },
  )
  return data
}

export async function updateAppointment(
  id: string,
  input: UpdateAppointmentInput,
): Promise<AppointmentRecord> {
  const { data } = await api.patch<AppointmentRecord>(
    `/appointments/${id}`,
    input,
  )
  return data
}

export async function updateAppointmentStatus(
  id: string,
  status: Extract<AppointmentStatus, 'COMPLETED' | 'CANCELLED'>,
): Promise<AppointmentRecord> {
  const { data } = await api.patch<AppointmentRecord>(
    `/appointments/${id}/status`,
    { status },
  )
  return data
}
