export type AppointmentType =
  | 'EMBASSY'
  | 'BIOMETRICS'
  | 'LANGUAGE_TEST'
  | 'MEDICAL'
  | 'UNIVERSITY_INTERVIEW'
  | 'OTHER'

/** `COMPLETED` and `CANCELLED` are terminal; the backend rejects further changes. */
export type AppointmentStatus = 'SCHEDULED' | 'COMPLETED' | 'CANCELLED'

export interface AppointmentRecord {
  id: string
  applicationId: string
  universityName: string
  programName: string
  type: AppointmentType
  title: string
  location: string | null
  /** ISO instant, formatted in the browser's local time for display. */
  scheduledAt: string
  status: AppointmentStatus
  notes: string | null
  /** When the in-app reminder fires; calculated by the backend. */
  reminderAt: string
  createdAt: string
  updatedAt: string
}

export interface CreateAppointmentInput {
  type: AppointmentType
  title?: string
  location?: string
  scheduledAt: string
  notes?: string
}

/** Every field is optional: only the ones sent are applied. */
export interface UpdateAppointmentInput {
  type?: AppointmentType
  title?: string
  location?: string
  scheduledAt?: string
  notes?: string
}
