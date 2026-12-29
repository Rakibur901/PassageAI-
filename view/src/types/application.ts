export type ApplicationStatus =
  | 'DRAFT'
  | 'IN_PROGRESS'
  | 'SUBMITTED'
  | 'OFFER_RECEIVED'
  | 'VISA_APPLIED'
  | 'VISA_APPROVED'
  | 'COMPLETED'
  | 'REJECTED'

export type TaskCategory =
  | 'APPLICATION'
  | 'DOCUMENT'
  | 'FINANCIAL'
  | 'VISA'
  | 'DEPARTURE'
  | 'ARRIVAL'
  | 'OTHER'

export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'DONE' | 'OVERDUE'

export type Priority = 'LOW' | 'MEDIUM' | 'HIGH'

export interface TaskRecord {
  id: string
  category: TaskCategory
  title: string
  description: string | null
  /** ISO calendar date, `yyyy-mm-dd`. */
  dueDate: string
  priority: Priority
  status: TaskStatus
  /** Computed by the backend; true when the due date passed and it is unfinished. */
  overdue: boolean
  completedAt: string | null
}

export interface TimelineRecord {
  id: string
  applicationId: string
  startDate: string
  targetDate: string
  generatedAt: string
  /** Ordered by due date, then title. */
  tasks: TaskRecord[]
  nextTask: TaskRecord | null
}

export interface ApplicationSummary {
  id: string
  universityId: string
  universityName: string
  programId: string
  programName: string
  targetIntake: string
  status: ApplicationStatus
  progressPercent: number
  taskCount: number
  completedTaskCount: number
  targetDate: string | null
  nextTaskTitle: string | null
  nextTaskDueDate: string | null
  submittedAt: string | null
  createdAt: string
  updatedAt: string
}

export interface ApplicationDetail {
  id: string
  universityId: string
  universityName: string
  programId: string
  programName: string
  targetIntake: string
  status: ApplicationStatus
  progressPercent: number
  taskCount: number
  completedTaskCount: number
  submittedAt: string | null
  createdAt: string
  updatedAt: string
  timeline: TimelineRecord | null
}

export interface ApplicationProgress {
  applicationId: string
  status: ApplicationStatus
  /** Steps the applicant can record next; empty when the application is closed. */
  nextStatuses: ApplicationStatus[]
  submittedAt: string | null
  progressPercent: number
  taskCount: number
  completedTaskCount: number
  inProgressTaskCount: number
  overdueTaskCount: number
  nextTask: TaskRecord | null
  tasks: TaskRecord[]
}

export interface CreateApplicationInput {
  universityId: string
  programId: string
  targetIntake: string
}
