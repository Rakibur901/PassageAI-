import {
  ChatCircleTextIcon,
  CheckCircleIcon,
  CircleNotchIcon,
  ClockIcon,
  LightbulbIcon,
  MicrophoneIcon,
  MicrophoneSlashIcon,
  PaperPlaneTiltIcon,
  SpeakerHighIcon,
  SpeakerSlashIcon,
  StopIcon,
} from '@phosphor-icons/react'
import {
  useEffect,
  useRef,
  useState,
  type FormEvent,
  type RefObject,
} from 'react'
import { Link } from 'react-router-dom'

import { listApplications } from '@/api/applications'
import { getApiErrorMessage } from '@/api/errors'
import {
  answerInterview,
  finishInterview,
  getInterviewSession,
  listInterviewSessions,
  startInterview,
} from '@/api/interview'
import { OfficialSourcesStrip } from '@/components/common/OfficialSourcesStrip'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import { EmptyState } from '@/components/ui/empty-state'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import {
  isSpeechSynthesisSupported,
  speakText,
  stopSpeaking,
  useSpeechInput,
} from '@/hooks/useSpeech'
import { formatDateTime } from '@/lib/format'
import { analyzeSpeechAnswer, formatDuration } from '@/lib/speech-analytics'
import { cn } from '@/lib/utils'
import type { ApplicationSummary } from '@/types/application'
import type {
  InterviewSession,
  InterviewSessionSummary,
} from '@/types/interview'

const APPLICATION_PAGE_SIZE = 20
const SESSION_PAGE_SIZE = 10
const ANSWER_MAX_LENGTH = 2000

function statusLabel(status: InterviewSession['status']): string {
  return status === 'COMPLETED' ? 'Completed' : 'In progress'
}

function SessionHistory({
  sessions,
  activeSessionId,
  onOpen,
}: {
  sessions: InterviewSessionSummary[]
  activeSessionId: string | null
  onOpen: (id: string) => void
}) {
  return (
    <Card>
      <CardHeader className="gap-2">
        <div className="flex items-start gap-3">
          <span className="bg-brand-50 text-brand-600 flex size-9 shrink-0 items-center justify-center rounded-lg">
            <ClockIcon weight="duotone" className="size-5" aria-hidden />
          </span>
          <div className="space-y-1">
            <CardTitle>Past sessions</CardTitle>
            <CardDescription>
              Reopen any interview to review its transcript, score and feedback.
            </CardDescription>
          </div>
        </div>
      </CardHeader>
      <CardContent>
        <ul className="grid gap-2 sm:grid-cols-2">
          {sessions.map((item) => {
            const active = item.id === activeSessionId
            return (
              <li key={item.id}>
                <button
                  type="button"
                  aria-pressed={active}
                  onClick={() => onOpen(item.id)}
                  className={cn(
                    'flex w-full flex-wrap items-center justify-between gap-2 rounded-lg border px-3 py-2 text-left transition-colors duration-300 ease-brand outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
                    active
                      ? 'border-brand-300 bg-brand-50'
                      : 'border-border/80 bg-card hover:border-brand-200 hover:bg-brand-50/40',
                  )}
                >
                  <span className="caption-4 text-muted-foreground tabular-nums">
                    {formatDateTime(item.startedAt)}
                  </span>
                  <span className="flex items-center gap-2">
                    {item.overallScore !== null ? (
                      <span className="caption-3 tabular-nums">
                        {item.overallScore}/100
                      </span>
                    ) : null}
                    <Badge
                      tone={
                        item.status === 'COMPLETED' ? 'success' : 'brand'
                      }
                    >
                      {statusLabel(item.status)}
                    </Badge>
                  </span>
                </button>
              </li>
            )
          })}
        </ul>
      </CardContent>
    </Card>
  )
}

function InterviewTranscript({
  session,
  listRef,
  ttsSupported,
  speakingId,
  onToggleSpeak,
}: {
  session: InterviewSession
  listRef: RefObject<HTMLOListElement | null>
  ttsSupported: boolean
  speakingId: string | null
  onToggleSpeak: (id: string, text: string) => void
}) {
  if (session.messages.length === 0) {
    return (
      <p className="body-5 text-muted-foreground">
        No messages in this interview yet.
      </p>
    )
  }

  return (
    <ol
      ref={listRef}
      aria-label="Interview transcript"
      className="border-border/70 bg-sand-50/60 max-h-[28rem] space-y-3 overflow-y-auto rounded-lg border p-4"
    >
      {session.messages.map((message) => {
        const applicant = message.speaker === 'APPLICANT'
        const isSpeaking = speakingId === message.id
        return (
          <li
            key={message.id}
            className={cn('flex', applicant ? 'justify-end' : 'justify-start')}
          >
            <div
              className={cn(
                'max-w-[85%] rounded-lg border px-4 py-3',
                applicant
                  ? 'border-brand-200 bg-brand-50'
                  : 'border-border/80 bg-card',
              )}
            >
              <div className="flex items-center justify-between gap-3">
                <p className="caption-3 text-brand-600">
                  {applicant ? 'You' : 'Visa officer'}
                </p>
                {!applicant && ttsSupported ? (
                  <button
                    type="button"
                    aria-label={isSpeaking ? 'Stop speaking' : 'Read question aloud'}
                    onClick={() => onToggleSpeak(message.id, message.content)}
                    className="text-muted-foreground hover:text-brand-600 inline-flex items-center gap-1 rounded-md px-1.5 py-0.5 text-[11px] font-medium transition-colors"
                  >
                    {isSpeaking ? (
                      <>
                        <StopIcon weight="fill" className="size-3" />
                        Stop
                      </>
                    ) : (
                      <>
                        <SpeakerHighIcon weight="duotone" className="size-3.5" />
                        Listen
                      </>
                    )}
                  </button>
                ) : null}
              </div>
              <p className="body-6 mt-1 break-words whitespace-pre-wrap">
                {message.content}
              </p>
            </div>
          </li>
        )
      })}
    </ol>
  )
}

function SessionCard({
  session,
  answer,
  onAnswerChange,
  onSubmit,
  onFinish,
  answering,
  finishing,
  actionError,
  transcriptRef,
}: {
  session: InterviewSession
  answer: string
  onAnswerChange: (value: string) => void
  onSubmit: (event: FormEvent<HTMLFormElement>) => void
  onFinish: () => void
  answering: boolean
  finishing: boolean
  actionError: string | null
  transcriptRef: RefObject<HTMLOListElement | null>
}) {
  const completed = session.status === 'COMPLETED'
  const ttsSupported = isSpeechSynthesisSupported()
  const [autoSpeak, setAutoSpeak] = useState(false)
  const [speakingId, setSpeakingId] = useState<string | null>(null)
  const [dictationSeconds, setDictationSeconds] = useState(0)
  const lastSpokenRef = useRef<string | null>(null)

  const speech = useSpeechInput((spokenText) => {
    onAnswerChange(
      answer.trim()
        ? `${answer.trim()} ${spokenText}`.slice(0, ANSWER_MAX_LENGTH)
        : spokenText.slice(0, ANSWER_MAX_LENGTH),
    )
  })

  // Track active microphone speaking duration for live WPM analytics.
  useEffect(() => {
    if (!speech.listening) {
      return
    }
    const timer = window.setInterval(() => {
      setDictationSeconds((prev) => prev + 1)
    }, 1000)
    return () => window.clearInterval(timer)
  }, [speech.listening])

  // Reset elapsed dictation timer when answer box is cleared.
  useEffect(() => {
    if (!answer.trim() && !speech.listening) {
      setDictationSeconds(0)
    }
  }, [answer, speech.listening])

  const liveMetrics = analyzeSpeechAnswer(answer, dictationSeconds)
  const applicantJoined = session.messages
    .filter((m) => m.speaker === 'APPLICANT')
    .map((m) => m.content)
    .join(' ')
  const sessionSpeechStats = completed ? analyzeSpeechAnswer(applicantJoined, 0) : null

  useEffect(() => {
    return () => {
      stopSpeaking()
    }
  }, [session.id])

  useEffect(() => {
    if (!autoSpeak || !ttsSupported || completed) {
      return
    }
    const latestOfficer = [...session.messages]
      .reverse()
      .find((m) => m.speaker === 'INTERVIEWER')
    if (latestOfficer && latestOfficer.id !== lastSpokenRef.current) {
      lastSpokenRef.current = latestOfficer.id
      setSpeakingId(latestOfficer.id)
      speakText(latestOfficer.content, () => setSpeakingId(null))
    }
  }, [autoSpeak, ttsSupported, completed, session.messages])

  function toggleSpeak(id: string, text: string) {
    if (speakingId === id) {
      stopSpeaking()
      setSpeakingId(null)
      return
    }
    setSpeakingId(id)
    speakText(text, () => setSpeakingId(null))
  }

  function handleFormSubmit(event: FormEvent<HTMLFormElement>) {
    speech.stop()
    stopSpeaking()
    setSpeakingId(null)
    onSubmit(event)
  }

  return (
    <Card>
      <CardHeader className="gap-4">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="flex items-start gap-3">
            <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
              <ChatCircleTextIcon
                weight="duotone"
                className="size-6"
                aria-hidden
              />
            </span>
            <div className="space-y-1">
              <CardTitle>
                {completed ? 'Interview feedback' : 'Mock visa interview'}
              </CardTitle>
              <CardDescription>
                Started {formatDateTime(session.startedAt)}
                {session.endedAt
                  ? ` · Ended ${formatDateTime(session.endedAt)}`
                  : ''}
              </CardDescription>
            </div>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {ttsSupported && !completed ? (
              <Button
                type="button"
                variant="ghost"
                size="sm"
                aria-pressed={autoSpeak}
                onClick={() => {
                  const next = !autoSpeak
                  setAutoSpeak(next)
                  if (!next) {
                    stopSpeaking()
                    setSpeakingId(null)
                  }
                }}
              >
                {autoSpeak ? (
                  <SpeakerHighIcon weight="fill" className="text-brand-600 size-4" />
                ) : (
                  <SpeakerSlashIcon className="size-4" />
                )}
                {autoSpeak ? 'Voice on' : 'Voice off'}
              </Button>
            ) : null}
            <Badge tone={completed ? 'success' : 'brand'} size="md">
              {statusLabel(session.status)}
            </Badge>
            {!completed ? (
              <Button
                variant="outline"
                size="sm"
                onClick={onFinish}
                disabled={finishing || answering}
              >
                {finishing ? (
                  <CircleNotchIcon
                    className="size-4 animate-spin"
                    aria-hidden
                  />
                ) : (
                  <CheckCircleIcon
                    weight="fill"
                    className="size-4"
                    aria-hidden
                  />
                )}
                {finishing ? 'Finishing…' : 'Finish interview'}
              </Button>
            ) : null}
          </div>
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        {actionError ? <Alert variant="destructive">{actionError}</Alert> : null}

        {completed && session.overallScore !== null ? (
          <div className="border-success/30 bg-success-soft rounded-xl border p-4">
            <div className="flex items-start gap-3">
              <span className="text-success flex size-9 shrink-0 items-center justify-center rounded-lg bg-card">
                <LightbulbIcon
                  weight="duotone"
                  className="size-5"
                  aria-hidden
                />
              </span>
              <div className="min-w-0 space-y-2">
                <div className="flex items-end gap-2">
                  <p className="heading-3 tabular-nums">
                    {session.overallScore}
                  </p>
                  <p className="body-2 pb-1">out of 100</p>
                </div>
                {session.feedback ? (
                  <p className="body-5 whitespace-pre-wrap">
                    {session.feedback}
                  </p>
                ) : null}
                {sessionSpeechStats && sessionSpeechStats.wordCount > 0 ? (
                  <div className="flex flex-wrap items-center gap-2 pt-1">
                    <Badge tone="neutral">
                      {sessionSpeechStats.wordCount} total words
                    </Badge>
                    <Badge
                      tone={sessionSpeechStats.fillerCount === 0 ? 'success' : 'warning'}
                    >
                      {sessionSpeechStats.fillerCount} filler{' '}
                      {sessionSpeechStats.fillerCount === 1 ? 'word' : 'words'}
                      {sessionSpeechStats.topFillers.length > 0
                        ? ` (${sessionSpeechStats.topFillers.map((f) => `${f.word}×${f.count}`).join(', ')})`
                        : ''}
                    </Badge>
                  </div>
                ) : null}
              </div>
            </div>
          </div>
        ) : null}

        <InterviewTranscript
          session={session}
          listRef={transcriptRef}
          ttsSupported={ttsSupported}
          speakingId={speakingId}
          onToggleSpeak={toggleSpeak}
        />

        {speech.error ? <Alert variant="destructive">{speech.error}</Alert> : null}

        {!completed && (answer.trim() || speech.listening) ? (
          <div
            aria-live="polite"
            className="bg-sand-50/80 border-border/70 flex flex-wrap items-center gap-2 rounded-lg border px-3 py-2 text-xs"
          >
            <Badge tone={liveMetrics.lengthTone}>
              {liveMetrics.wordCount} {liveMetrics.wordCount === 1 ? 'word' : 'words'}
            </Badge>
            {dictationSeconds > 0 ? (
              <Badge tone="neutral">
                {formatDuration(dictationSeconds)} spoken
              </Badge>
            ) : null}
            {liveMetrics.wpm !== null && liveMetrics.paceLabel ? (
              <Badge tone={liveMetrics.paceTone}>
                {liveMetrics.wpm} WPM · {liveMetrics.paceLabel}
              </Badge>
            ) : null}
            <Badge tone={liveMetrics.fillerCount === 0 ? 'success' : 'warning'}>
              {liveMetrics.fillerCount === 0
                ? '0 filler words'
                : `${liveMetrics.fillerCount} filler (${liveMetrics.topFillers.map((f) => f.word).join(', ')})`}
            </Badge>
            <span className="text-muted-foreground">{liveMetrics.lengthHint}</span>
          </div>
        ) : null}

        <form className="space-y-2" onSubmit={handleFormSubmit}>
          <Textarea
            aria-label="Your answer"
            value={answer}
            onChange={(event) => onAnswerChange(event.target.value)}
            maxLength={ANSWER_MAX_LENGTH}
            rows={3}
            disabled={completed || answering}
            placeholder={
              completed
                ? 'This interview is completed.'
                : speech.listening
                  ? 'Listening… speak your answer naturally.'
                  : 'Type or click Speak to dictate your answer to the visa officer…'
            }
          />
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2">
              {!completed && speech.supported ? (
                <Button
                  type="button"
                  size="sm"
                  variant={speech.listening ? 'destructive' : 'outline'}
                  disabled={answering}
                  onClick={speech.toggle}
                >
                  {speech.listening ? (
                    <>
                      <MicrophoneSlashIcon weight="fill" className="size-4 animate-pulse" />
                      Stop speaking
                    </>
                  ) : (
                    <>
                      <MicrophoneIcon weight="duotone" className="size-4" />
                      Speak answer
                    </>
                  )}
                </Button>
              ) : null}
              <p className="caption-4 text-muted-foreground">
                {completed
                  ? 'This interview is complete. Start a new interview to practise again.'
                  : `${answer.length}/${ANSWER_MAX_LENGTH} characters`}
              </p>
            </div>
            <Button
              type="submit"
              disabled={completed || answering || !answer.trim()}
            >
              {answering ? (
                <CircleNotchIcon className="size-4 animate-spin" aria-hidden />
              ) : (
                <PaperPlaneTiltIcon
                  weight="fill"
                  className="size-4"
                  aria-hidden
                />
              )}
              {answering ? 'Sending…' : 'Send answer'}
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  )
}

export function InterviewPage() {
  const [applications, setApplications] = useState<ApplicationSummary[]>([])
  const [listLoading, setListLoading] = useState(true)
  const [listError, setListError] = useState<string | null>(null)
  const [listReload, setListReload] = useState(0)

  const [selectedId, setSelectedId] = useState<string | null>(null)

  const [sessions, setSessions] = useState<InterviewSessionSummary[]>([])
  const [sessionsLoading, setSessionsLoading] = useState(false)
  const [sessionsError, setSessionsError] = useState<string | null>(null)
  const [sessionsReload, setSessionsReload] = useState(0)

  const [activeSessionId, setActiveSessionId] = useState<string | null>(null)
  const [session, setSession] = useState<InterviewSession | null>(null)
  const [sessionLoading, setSessionLoading] = useState(false)
  const [sessionError, setSessionError] = useState<string | null>(null)
  const [sessionReload, setSessionReload] = useState(0)

  const [starting, setStarting] = useState(false)
  const [answering, setAnswering] = useState(false)
  const [finishing, setFinishing] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)
  const [answer, setAnswer] = useState('')

  const transcriptRef = useRef<HTMLOListElement>(null)
  const currentSession =
    session && session.id === activeSessionId ? session : null

  const selectedApplication =
    applications.find((application) => application.id === selectedId) ?? null
  const busy = starting || answering || finishing

  useEffect(() => {
    let active = true
    setListLoading(true)
    setListError(null)

    listApplications(0, APPLICATION_PAGE_SIZE)
      .then((page) => {
        if (!active) {
          return
        }
        setApplications(page.content)
        setSelectedId((current) =>
          current &&
          page.content.some((application) => application.id === current)
            ? current
            : (page.content[0]?.id ?? null),
        )
      })
      .catch((loadError: unknown) => {
        if (active) {
          setListError(
            getApiErrorMessage(loadError, 'Unable to load your applications.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setListLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [listReload])

  useEffect(() => {
    if (!selectedId) {
      setSessions([])
      setSessionsLoading(false)
      setSessionsError(null)
      setActiveSessionId(null)
      setSession(null)
      return
    }

    let active = true
    setSessionsLoading(true)
    setSessionsError(null)
    setSessions([])
    setActiveSessionId(null)
    setSession(null)
    setSessionError(null)
    setActionError(null)
    setAnswer('')

    listInterviewSessions(selectedId, 0, SESSION_PAGE_SIZE)
      .then((page) => {
        if (!active) {
          return
        }
        setSessions(page.content)
        setActiveSessionId(page.content[0]?.id ?? null)
      })
      .catch((loadError: unknown) => {
        if (active) {
          setSessionsError(
            getApiErrorMessage(
              loadError,
              'Unable to load interview sessions.',
            ),
          )
        }
      })
      .finally(() => {
        if (active) {
          setSessionsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [selectedId, sessionsReload])

  useEffect(() => {
    if (!activeSessionId) {
      setSessionLoading(false)
      setSessionError(null)
      return
    }

    let active = true
    setSessionLoading(true)
    setSessionError(null)

    getInterviewSession(activeSessionId)
      .then((data) => {
        if (active) {
          setSession(data)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setSessionError(
            getApiErrorMessage(
              loadError,
              'Unable to load the interview session.',
            ),
          )
        }
      })
      .finally(() => {
        if (active) {
          setSessionLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [activeSessionId, sessionReload])

  useEffect(() => {
    const node = transcriptRef.current
    if (node) {
      node.scrollTop = node.scrollHeight
    }
  }, [currentSession?.messages.length, activeSessionId])

  function applySessionSummary(updated: InterviewSession) {
    setSessions((current) =>
      current.map((item) =>
        item.id === updated.id
          ? {
              ...item,
              status: updated.status,
              startedAt: updated.startedAt,
              endedAt: updated.endedAt,
              overallScore: updated.overallScore,
            }
          : item,
      ),
    )
  }

  async function handleStart() {
    if (!selectedId || busy) {
      return
    }
    setStarting(true)
    setActionError(null)
    try {
      const created = await startInterview(selectedId)
      const summary: InterviewSessionSummary = {
        id: created.id,
        applicationId: created.applicationId,
        status: created.status,
        startedAt: created.startedAt,
        endedAt: created.endedAt,
        overallScore: created.overallScore,
      }
      setSessions((current) => [
        summary,
        ...current.filter((item) => item.id !== created.id),
      ])
      setSession(created)
      setActiveSessionId(created.id)
      setAnswer('')
    } catch (error: unknown) {
      setActionError(
        getApiErrorMessage(
          error,
          'Unable to start the interview. Please try again.',
        ),
      )
    } finally {
      setStarting(false)
    }
  }

  function handleOpenSession(interviewId: string) {
    if (interviewId === activeSessionId || busy) {
      return
    }
    setActionError(null)
    setAnswer('')
    setSessionError(null)
    setActiveSessionId(interviewId)
  }

  async function handleAnswer(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const content = answer.trim()
    if (
      !activeSessionId ||
      !currentSession ||
      currentSession.status === 'COMPLETED' ||
      answering ||
      !content
    ) {
      return
    }
    setAnswering(true)
    setActionError(null)
    try {
      const updated = await answerInterview(activeSessionId, content)
      setSession(updated)
      applySessionSummary(updated)
      setAnswer('')
    } catch (error: unknown) {
      setActionError(
        getApiErrorMessage(
          error,
          'Unable to send your answer. Please try again.',
        ),
      )
    } finally {
      setAnswering(false)
    }
  }

  async function handleFinish() {
    if (
      !activeSessionId ||
      !currentSession ||
      currentSession.status === 'COMPLETED' ||
      finishing
    ) {
      return
    }
    setFinishing(true)
    setActionError(null)
    try {
      const updated = await finishInterview(activeSessionId)
      setSession(updated)
      applySessionSummary(updated)
    } catch (error: unknown) {
      setActionError(
        getApiErrorMessage(
          error,
          'Unable to finish the interview. Please try again.',
        ),
      )
    } finally {
      setFinishing(false)
    }
  }

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[700px] space-y-2">
          <p className="caption-3 text-brand-600">Mock interview</p>
          <h1 className="heading-4 text-balance">
            Practise your visa interview with AI questions
          </h1>
          <p className="body-3 text-muted-foreground">
            Answer realistic visa officer questions for one application. Your
            answers and the feedback are saved, so you can revisit every
            session before the real interview.
          </p>
        </header>

        <OfficialSourcesStrip />

        {listError ? (
          <div className="space-y-3">
            <Alert variant="destructive">{listError}</Alert>
            <Button
              variant="outline"
              onClick={() => setListReload((key) => key + 1)}
            >
              Try again
            </Button>
          </div>
        ) : null}

        {!listError && listLoading ? (
          <div className="grid gap-6 lg:grid-cols-[320px_1fr]">
            <Skeleton className="h-64 rounded-xl" />
            <Skeleton className="h-96 rounded-xl" />
          </div>
        ) : null}

        {!listError && !listLoading && applications.length === 0 ? (
          <EmptyState
            icon={<ChatCircleTextIcon />}
            title="No applications yet"
            description="A mock interview is tied to one application. Create an application from a university program first."
            action={
              <Button asChild variant="outline">
                <Link to="/universities">Browse universities</Link>
              </Button>
            }
          />
        ) : null}

        {!listError && !listLoading && applications.length > 0 ? (
          <div className="grid gap-6 lg:grid-cols-[320px_1fr] lg:items-start">
            <div className="space-y-2">
              <p className="caption-4 text-muted-foreground">
                {applications.length}{' '}
                {applications.length === 1 ? 'application' : 'applications'}
              </p>
              <ul className="space-y-2">
                {applications.map((application) => {
                  const active = application.id === selectedId
                  return (
                    <li key={application.id}>
                      <button
                        type="button"
                        aria-pressed={active}
                        disabled={busy || sessionsLoading}
                        onClick={() => setSelectedId(application.id)}
                        className={cn(
                          'w-full rounded-xl border p-4 text-left transition-colors duration-300 ease-brand outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-60',
                          active
                            ? 'border-brand-300 bg-brand-50'
                            : 'border-border/80 bg-card hover:border-brand-200 hover:bg-brand-50/40',
                        )}
                      >
                        <p className="title-3 truncate">
                          {application.universityName}
                        </p>
                        <p className="caption-2 text-muted-foreground truncate">
                          {application.programName}
                        </p>
                        <p className="caption-4 text-muted-foreground mt-1">
                          {application.targetIntake}
                        </p>
                      </button>
                    </li>
                  )
                })}
              </ul>
            </div>

            <div className="space-y-4">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h2 className="title-1">
                    {selectedApplication?.universityName ?? 'Mock interview'}
                  </h2>
                  <p className="caption-2 text-muted-foreground">
                    {selectedApplication
                      ? `${selectedApplication.programName} · ${selectedApplication.targetIntake}`
                      : 'Choose an application to practise its visa interview.'}
                  </p>
                </div>
                <Button
                  onClick={handleStart}
                  disabled={starting || sessionsLoading || !selectedId}
                >
                  {starting ? (
                    <CircleNotchIcon
                      className="size-4 animate-spin"
                      aria-hidden
                    />
                  ) : (
                    <MicrophoneIcon
                      weight="fill"
                      className="size-4"
                      aria-hidden
                    />
                  )}
                  {starting ? 'Starting…' : 'Start interview'}
                </Button>
              </div>

              {actionError && !currentSession ? (
                <Alert variant="destructive">{actionError}</Alert>
              ) : null}

              {sessionsError ? (
                <div className="space-y-3">
                  <Alert variant="destructive">{sessionsError}</Alert>
                  <Button
                    variant="outline"
                    onClick={() => setSessionsReload((key) => key + 1)}
                  >
                    Try again
                  </Button>
                </div>
              ) : null}

              {!sessionsError && sessionsLoading ? (
                <div className="space-y-4">
                  <Skeleton className="h-36 rounded-xl" />
                  <Skeleton className="h-96 rounded-xl" />
                </div>
              ) : null}

              {!sessionsError && !sessionsLoading && sessions.length === 0 ? (
                <EmptyState
                  icon={<ChatCircleTextIcon />}
                  title="No interviews yet"
                  description="Start a mock interview for this application. The visa officer asks the first question, then follows up on each answer."
                />
              ) : null}

              {!sessionsError && !sessionsLoading && sessions.length > 0 ? (
                <>
                  <SessionHistory
                    sessions={sessions}
                    activeSessionId={activeSessionId}
                    onOpen={handleOpenSession}
                  />

                  {sessionError ? (
                    <div className="space-y-3">
                      <Alert variant="destructive">{sessionError}</Alert>
                      <Button
                        variant="outline"
                        onClick={() => setSessionReload((key) => key + 1)}
                      >
                        Try again
                      </Button>
                    </div>
                  ) : null}

                  {!sessionError && sessionLoading && !currentSession ? (
                    <div className="space-y-4">
                      <Skeleton className="h-24 rounded-xl" />
                      <Skeleton className="h-80 rounded-xl" />
                    </div>
                  ) : null}

                  {!sessionError && currentSession ? (
                    <SessionCard
                      session={currentSession}
                      answer={answer}
                      onAnswerChange={setAnswer}
                      onSubmit={handleAnswer}
                      onFinish={handleFinish}
                      answering={answering}
                      finishing={finishing}
                      actionError={actionError}
                      transcriptRef={transcriptRef}
                    />
                  ) : null}
                </>
              ) : null}
            </div>
          </div>
        ) : null}
      </section>
    </main>
  )
}
