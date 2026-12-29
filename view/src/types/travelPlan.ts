import type { TaskRecord } from '@/types/application'
import type { RequiredDocumentStatus } from '@/types/document'

export interface TravelPlan {
  applicationId: string
  universityName: string
  city: string
  country: string
  /** ISO calendar date, or null before the plan is created. */
  departureDate: string | null
  arrivalDate: string | null
  progressPercent: number
  taskCount: number
  completedTaskCount: number
  /** Ordered by due date, then title. */
  tasks: TaskRecord[]
  /** Filled for the departure plan only. */
  documentsToCarry: RequiredDocumentStatus[]
}
