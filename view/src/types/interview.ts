export type InterviewStatus = 'IN_PROGRESS' | 'COMPLETED'

export type Speaker = 'INTERVIEWER' | 'APPLICANT'

/** One turn in a mock visa interview transcript (F15). */
export interface InterviewMessageRecord {
  id: string
  sequence: number
  speaker: Speaker
  content: string
  feedback: string | null
  createdAt: string
}

/**
 * A mock visa interview session (F15). The backend owns ordering, status,
 * score and feedback; the page only renders them.
 */
export interface InterviewSession {
  id: string
  applicationId: string
  universityName: string
  programName: string
  targetIntake: string
  status: InterviewStatus
  startedAt: string
  endedAt: string | null
  overallScore: number | null
  feedback: string | null
  messages: InterviewMessageRecord[]
}

/** List row for one of an application's interview sessions (F15). */
export interface InterviewSessionSummary {
  id: string
  applicationId: string
  status: InterviewStatus
  startedAt: string
  endedAt: string | null
  overallScore: number | null
}
