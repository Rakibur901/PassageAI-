export type ReferenceDataType =
  | 'UNIVERSITY'
  | 'SCHOLARSHIP'
  | 'OCCUPATION'
  | 'HOSPITAL'
  | 'VISA_REQUIREMENT'

export type SourceStatus = 'ACTIVE' | 'PAUSED' | 'FAILED'

export interface ReferenceSource {
  id: string
  name: string
  url: string
  dataType: ReferenceDataType
  refreshIntervalDays: number
  status: SourceStatus
  lastRetrievedAt: string | null
  lastError: string | null
  pendingUpdateCount: number
}

export interface ReferenceSourceInput {
  name: string
  url: string
  dataType: ReferenceDataType
  refreshIntervalDays: number
  paused: boolean
}

export interface CollectionResult {
  received: number
  waitingForReview: number
  unchanged: number
  previouslyRejected: number
  invalid: number
}

export interface FieldChange {
  field: string
  current: string | null
  proposed: string | null
}

export interface CollectedUpdate {
  id: string
  sourceName: string
  dataType: ReferenceDataType
  label: string
  newRecord: boolean
  changes: FieldChange[]
  collectedAt: string
}
