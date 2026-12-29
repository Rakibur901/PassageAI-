import type {
  ApplicationStatus,
  Priority,
  TaskCategory,
  TaskStatus,
} from '@/types/application'

type BadgeTone = 'brand' | 'neutral' | 'success' | 'warning'

const APPLICATION_STATUS_LABELS: Record<ApplicationStatus, string> = {
  DRAFT: 'Draft',
  IN_PROGRESS: 'In progress',
  SUBMITTED: 'Submitted',
  OFFER_RECEIVED: 'Offer received',
  VISA_APPLIED: 'Visa applied',
  VISA_APPROVED: 'Visa approved',
  COMPLETED: 'Completed',
  REJECTED: 'Rejected',
}

export function applicationStatusLabel(status: ApplicationStatus): string {
  return APPLICATION_STATUS_LABELS[status]
}

const APPLICATION_STATUS_ACTIONS: Record<ApplicationStatus, string> = {
  DRAFT: 'Move to draft',
  IN_PROGRESS: 'Mark in progress',
  SUBMITTED: 'Mark as submitted',
  OFFER_RECEIVED: 'Record an offer',
  VISA_APPLIED: 'Mark visa as applied',
  VISA_APPROVED: 'Mark visa as approved',
  COMPLETED: 'Mark as completed',
  REJECTED: 'Record a rejection',
}

export function applicationStatusAction(status: ApplicationStatus): string {
  return APPLICATION_STATUS_ACTIONS[status]
}

const APPLICATION_STATUS_TONES: Record<ApplicationStatus, BadgeTone> = {
  DRAFT: 'neutral',
  IN_PROGRESS: 'brand',
  SUBMITTED: 'brand',
  OFFER_RECEIVED: 'success',
  VISA_APPLIED: 'brand',
  VISA_APPROVED: 'success',
  COMPLETED: 'success',
  REJECTED: 'warning',
}

export function applicationStatusTone(status: ApplicationStatus): BadgeTone {
  return APPLICATION_STATUS_TONES[status]
}

const TASK_CATEGORY_LABELS: Record<TaskCategory, string> = {
  APPLICATION: 'Application',
  DOCUMENT: 'Document',
  FINANCIAL: 'Financial',
  VISA: 'Visa',
  DEPARTURE: 'Departure',
  ARRIVAL: 'Arrival',
  OTHER: 'Other',
}

export function taskCategoryLabel(category: TaskCategory): string {
  return TASK_CATEGORY_LABELS[category]
}

const PRIORITY_LABELS: Record<Priority, string> = {
  LOW: 'Low priority',
  MEDIUM: 'Medium priority',
  HIGH: 'High priority',
}

export function priorityLabel(priority: Priority): string {
  return PRIORITY_LABELS[priority]
}

const PRIORITY_TONES: Record<Priority, BadgeTone> = {
  LOW: 'neutral',
  MEDIUM: 'brand',
  HIGH: 'warning',
}

export function priorityTone(priority: Priority): BadgeTone {
  return PRIORITY_TONES[priority]
}

const TASK_STATUS_LABELS: Record<TaskStatus, string> = {
  TODO: 'To do',
  IN_PROGRESS: 'In progress',
  DONE: 'Done',
  OVERDUE: 'Overdue',
}

export function taskStatusLabel(status: TaskStatus): string {
  return TASK_STATUS_LABELS[status]
}

const TASK_STATUS_TONES: Record<TaskStatus, BadgeTone> = {
  TODO: 'neutral',
  IN_PROGRESS: 'brand',
  DONE: 'success',
  OVERDUE: 'warning',
}

export function taskStatusTone(status: TaskStatus): BadgeTone {
  return TASK_STATUS_TONES[status]
}
