import type {
  AppointmentStatus,
  AppointmentType,
} from '@/types/appointment'

type BadgeTone = 'brand' | 'neutral' | 'success' | 'warning'

const APPOINTMENT_TYPE_LABELS: Record<AppointmentType, string> = {
  EMBASSY: 'Embassy interview',
  BIOMETRICS: 'Biometrics',
  LANGUAGE_TEST: 'Language test',
  MEDICAL: 'Medical examination',
  UNIVERSITY_INTERVIEW: 'University interview',
  OTHER: 'Other',
}

export function appointmentTypeLabel(type: AppointmentType): string {
  return APPOINTMENT_TYPE_LABELS[type]
}

export const APPOINTMENT_TYPE_OPTIONS: { value: AppointmentType; label: string }[] =
  (Object.keys(APPOINTMENT_TYPE_LABELS) as AppointmentType[]).map((value) => ({
    value,
    label: APPOINTMENT_TYPE_LABELS[value],
  }))

const APPOINTMENT_STATUS_LABELS: Record<AppointmentStatus, string> = {
  SCHEDULED: 'Scheduled',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
}

export function appointmentStatusLabel(status: AppointmentStatus): string {
  return APPOINTMENT_STATUS_LABELS[status]
}

const APPOINTMENT_STATUS_TONES: Record<AppointmentStatus, BadgeTone> = {
  SCHEDULED: 'brand',
  COMPLETED: 'success',
  CANCELLED: 'neutral',
}

export function appointmentStatusTone(
  status: AppointmentStatus,
): BadgeTone {
  return APPOINTMENT_STATUS_TONES[status]
}
