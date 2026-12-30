export type ReminderChannel = 'IN_APP' | 'EMAIL'

export type ReminderStatus = 'PENDING' | 'SENT' | 'DISMISSED'

export interface ReminderRecord {
  id: string
  taskId: string | null
  /** Set when the reminder was created by an appointment (F17). */
  appointmentId: string | null
  taskTitle: string | null
  message: string
  /** ISO instant at which the reminder becomes due. */
  remindAt: string
  channel: ReminderChannel
  status: ReminderStatus
  sentAt: string | null
  createdAt: string
}

export interface DigestPreference {
  enabled: boolean
  lastSentAt: string | null
  emailConfigured: boolean
}

export interface DigestSendResult {
  taskCount: number
  scholarshipCount: number
  sentAt: string
  emailConfigured: boolean
  message: string
}
