import {
  ArrowClockwiseIcon,
  CalendarBlankIcon,
  CalendarPlusIcon,
  ListChecksIcon,
  PlusIcon,
} from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'

import {
  createApplication,
  getApplication,
  listApplications,
  regenerateTimeline,
} from '@/api/applications'
import { getApiErrorMessage } from '@/api/errors'
import { getUniversity, searchUniversities } from '@/api/universities'
import { TimelineTaskList } from '@/components/applications/TimelineTaskList'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader } from '@/components/ui/card'
import { EmptyState } from '@/components/ui/empty-state'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Progress } from '@/components/ui/progress'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import {
  applicationStatusLabel,
  applicationStatusTone,
} from '@/lib/application-options'
import { formatDate } from '@/lib/format'
import { exportTasksToIcs } from '@/lib/ics'
import { degreeLevelLabel } from '@/lib/profile-options'
import { cn } from '@/lib/utils'
import type {
  ApplicationDetail,
  ApplicationSummary,
} from '@/types/application'
import type { UniversityProgram, UniversitySummary } from '@/types/university'

const APPLICATION_PAGE_SIZE = 20
const UNIVERSITY_OPTION_LIMIT = 50

export function TimelinePage() {
  const [applications, setApplications] = useState<ApplicationSummary[]>([])
  const [listLoading, setListLoading] = useState(true)
  const [listError, setListError] = useState<string | null>(null)
  const [listReload, setListReload] = useState(0)

  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [detail, setDetail] = useState<ApplicationDetail | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState<string | null>(null)
  const [detailReload, setDetailReload] = useState(0)

  const [universities, setUniversities] = useState<UniversitySummary[]>([])
  const [universitiesLoading, setUniversitiesLoading] = useState(true)
  const [universitiesError, setUniversitiesError] = useState<string | null>(null)
  const [universitiesReload, setUniversitiesReload] = useState(0)

  const [universityId, setUniversityId] = useState('')
  const [programs, setPrograms] = useState<UniversityProgram[]>([])
  const [programsLoading, setProgramsLoading] = useState(false)
  const [programsError, setProgramsError] = useState<string | null>(null)
  const [programId, setProgramId] = useState('')
  const [targetIntake, setTargetIntake] = useState('')
  const [formError, setFormError] = useState<string | null>(null)
  const [isCreating, setIsCreating] = useState(false)

  const [actionError, setActionError] = useState<string | null>(null)
  const [isRegenerating, setIsRegenerating] = useState(false)

  useEffect(() => {
    let active = true
    setUniversitiesLoading(true)
    setUniversitiesError(null)

    searchUniversities({ page: 0, size: UNIVERSITY_OPTION_LIMIT })
      .then((page) => {
        if (active) {
          setUniversities(page.content)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setUniversitiesError(
            getApiErrorMessage(loadError, 'Unable to load universities.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setUniversitiesLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [universitiesReload])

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
        setSelectedId((current) => {
          if (page.content.length === 0) {
            return null
          }
          if (current && page.content.some((item) => item.id === current)) {
            return current
          }
          return page.content[0].id
        })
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
    if (!universityId) {
      setPrograms([])
      setProgramsError(null)
      setProgramsLoading(false)
      return
    }

    let active = true
    setProgramsLoading(true)
    setProgramsError(null)

    getUniversity(universityId)
      .then((university) => {
        if (active) {
          setPrograms(university.programs)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setProgramsError(
            getApiErrorMessage(loadError, 'Unable to load programmes.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setProgramsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [universityId])

  useEffect(() => {
    if (!selectedId) {
      setDetail(null)
      setDetailLoading(false)
      setDetailError(null)
      return
    }

    let active = true
    setDetailLoading(true)
    setDetailError(null)

    getApplication(selectedId)
      .then((application) => {
        if (active) {
          setDetail(application)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setDetailError(
            getApiErrorMessage(loadError, 'Unable to load the timeline.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setDetailLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [selectedId, detailReload])

  function changeUniversity(value: string) {
    setUniversityId(value)
    setProgramId('')
    setTargetIntake('')
    setFormError(null)
  }

  function changeProgram(value: string) {
    setProgramId(value)
    const program = programs.find((item) => item.id === value)
    setTargetIntake(program?.intake ?? '')
    setFormError(null)
  }

  async function handleCreate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!universityId || !programId) {
      setFormError('Choose a university and a programme first.')
      return
    }
    const intake = targetIntake.trim()
    if (!intake) {
      setFormError('Add the intake you are applying for, for example Fall 2027.')
      return
    }

    setIsCreating(true)
    setFormError(null)
    setActionError(null)
    try {
      const created = await createApplication({
        universityId,
        programId,
        targetIntake: intake,
      })
      setProgramId('')
      setTargetIntake('')
      setSelectedId(created.id)
      setDetail(created)
      setListReload((key) => key + 1)
    } catch (createError: unknown) {
      setFormError(
        getApiErrorMessage(createError, 'Unable to create the application.'),
      )
    } finally {
      setIsCreating(false)
    }
  }

  async function handleRegenerate() {
    if (!detail) {
      return
    }
    setIsRegenerating(true)
    setActionError(null)
    try {
      const timeline = await regenerateTimeline(detail.id)
      setDetail((current) => (current ? { ...current, timeline } : current))
      setListReload((key) => key + 1)
    } catch (regenerateError: unknown) {
      setActionError(
        getApiErrorMessage(regenerateError, 'Unable to regenerate the timeline.'),
      )
    } finally {
      setIsRegenerating(false)
    }
  }

  const selectedSummary =
    applications.find((application) => application.id === selectedId) ?? null

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Timeline</p>
          <h1 className="heading-4 text-balance">Plan every step to your offer</h1>
          <p className="body-3 text-muted-foreground">
            Create an application and Passage builds a checklist from the
            programme deadline — documents, tests, forms and the submission
            itself, ordered by due date.
          </p>
        </header>

        <Card>
          <CardHeader>
            <h2 className="title-2">Start a new application</h2>
            <p className="caption-2 text-muted-foreground">
              Pick a university and one of its programmes. The intake is filled
              in from the programme when it is known.
            </p>
          </CardHeader>
          <CardContent>
            {universitiesError ? (
              <div className="space-y-3">
                <Alert variant="destructive">{universitiesError}</Alert>
                <Button
                  variant="outline"
                  onClick={() => setUniversitiesReload((key) => key + 1)}
                >
                  Try again
                </Button>
              </div>
            ) : (
              <form className="space-y-4" onSubmit={handleCreate}>
                <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4 lg:items-end">
                  <div className="space-y-1.5">
                    <Label htmlFor="application-university">University</Label>
                    <Select
                      id="application-university"
                      value={universityId}
                      disabled={universitiesLoading}
                      onChange={(event) => changeUniversity(event.target.value)}
                    >
                      <option value="">
                        {universitiesLoading
                          ? 'Loading universities…'
                          : 'Choose a university'}
                      </option>
                      {universities.map((university) => (
                        <option key={university.id} value={university.id}>
                          {university.name}
                        </option>
                      ))}
                    </Select>
                  </div>

                  <div className="space-y-1.5">
                    <Label htmlFor="application-program">Programme</Label>
                    <Select
                      id="application-program"
                      value={programId}
                      disabled={!universityId || programsLoading}
                      onChange={(event) => changeProgram(event.target.value)}
                    >
                      <option value="">
                        {!universityId
                          ? 'Choose a university first'
                          : programsLoading
                            ? 'Loading programmes…'
                            : programs.length === 0
                              ? 'No programmes listed'
                              : 'Choose a programme'}
                      </option>
                      {programs.map((program) => (
                        <option key={program.id} value={program.id}>
                          {program.name} · {degreeLevelLabel(program.degreeLevel)}
                        </option>
                      ))}
                    </Select>
                  </div>

                  <div className="space-y-1.5">
                    <Label htmlFor="application-intake">Target intake</Label>
                    <Input
                      id="application-intake"
                      value={targetIntake}
                      placeholder="e.g. Fall 2027"
                      maxLength={40}
                      onChange={(event) => setTargetIntake(event.target.value)}
                    />
                  </div>

                  <Button type="submit" disabled={isCreating}>
                    <PlusIcon className="size-4" aria-hidden />
                    {isCreating ? 'Creating…' : 'Create application'}
                  </Button>
                </div>

                {programsError ? (
                  <Alert variant="destructive">{programsError}</Alert>
                ) : null}
                {formError ? (
                  <Alert variant="destructive">{formError}</Alert>
                ) : null}
              </form>
            )}
          </CardContent>
        </Card>

        {actionError ? <Alert variant="destructive">{actionError}</Alert> : null}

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
            <div className="space-y-2">
              {Array.from({ length: 3 }).map((_, index) => (
                <Skeleton key={index} className="h-24 rounded-xl" />
              ))}
            </div>
            <Skeleton className="h-64 rounded-xl" />
          </div>
        ) : null}

        {!listError && !listLoading && applications.length === 0 ? (
          <EmptyState
            icon={<ListChecksIcon />}
            title="No applications yet"
            description="Create your first application above. The timeline appears here as soon as it is saved."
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
                        onClick={() => setSelectedId(application.id)}
                        className={cn(
                          'w-full rounded-xl border p-4 text-left transition-colors duration-300 ease-brand outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
                          active
                            ? 'border-brand-300 bg-brand-50'
                            : 'border-border/80 bg-card hover:border-brand-200 hover:bg-brand-50/40',
                        )}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div className="min-w-0 space-y-1">
                            <p className="title-3 truncate">
                              {application.universityName}
                            </p>
                            <p className="caption-2 text-muted-foreground truncate">
                              {application.programName}
                            </p>
                          </div>
                          <Badge tone={applicationStatusTone(application.status)}>
                            {applicationStatusLabel(application.status)}
                          </Badge>
                        </div>

                        <div className="mt-3 space-y-1.5">
                          <Progress value={application.progressPercent} />
                          <p className="caption-2 text-muted-foreground">
                            {application.targetIntake} ·{' '}
                            {application.completedTaskCount} of{' '}
                            {application.taskCount} tasks done
                          </p>
                        </div>
                      </button>
                    </li>
                  )
                })}
              </ul>
            </div>

            <div className="space-y-4">
              {detailError ? (
                <div className="space-y-3">
                  <Alert variant="destructive">{detailError}</Alert>
                  <Button
                    variant="outline"
                    onClick={() => setDetailReload((key) => key + 1)}
                  >
                    Try again
                  </Button>
                </div>
              ) : null}

              {!detailError && detailLoading ? (
                <Skeleton className="h-64 rounded-xl" />
              ) : null}

              {!detailError && !detailLoading && detail ? (
                <Card>
                  <CardHeader>
                    <div className="flex flex-wrap items-start justify-between gap-3">
                      <div className="space-y-1">
                        <h2 className="title-1">{detail.universityName}</h2>
                        <p className="caption-2 text-muted-foreground">
                          {detail.programName} · {detail.targetIntake}
                        </p>
                      </div>
                      <Badge tone={applicationStatusTone(detail.status)}>
                        {applicationStatusLabel(detail.status)}
                      </Badge>
                    </div>
                  </CardHeader>

                  <CardContent className="space-y-5">
                    <div className="space-y-2">
                      <div className="flex items-center justify-between gap-3">
                        <p className="caption-2 text-muted-foreground">
                          {detail.completedTaskCount} of {detail.taskCount} tasks
                          complete
                        </p>
                        <p className="title-4">{detail.progressPercent}%</p>
                      </div>
                      <Progress value={detail.progressPercent} />
                      {detail.timeline ? (
                        <p className="caption-2 text-muted-foreground">
                          Plan runs{' '}
                          {formatDate(detail.timeline.startDate)} –{' '}
                          {formatDate(detail.timeline.targetDate)}
                        </p>
                      ) : null}
                    </div>

                    {detail.timeline?.nextTask ? (
                      <div className="bg-sand-50 rounded-lg border border-border/70 p-4">
                        <p className="caption-3 text-brand-600">Next up</p>
                        <p className="title-3 mt-1">
                          {detail.timeline.nextTask.title}
                        </p>
                        <p className="caption-2 text-muted-foreground">
                          Due {formatDate(detail.timeline.nextTask.dueDate)}
                        </p>
                      </div>
                    ) : null}

                    <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border/70 pt-4">
                      <p className="title-3">
                        {detail.timeline?.tasks.length ?? 0} tasks
                      </p>
                      <div className="flex flex-wrap items-center gap-2">
                        {detail.timeline &&
                        detail.timeline.tasks.some((t) => t.status !== 'DONE') ? (
                          <Button
                            type="button"
                            variant="outline"
                            size="sm"
                            onClick={() =>
                              exportTasksToIcs(
                                `${detail.universityName} - ${detail.programName}`,
                                detail.timeline!.tasks,
                              )
                            }
                          >
                            <CalendarPlusIcon className="size-4" aria-hidden />
                            Export .ics
                          </Button>
                        ) : null}
                        <Button
                          variant="outline"
                          size="sm"
                          disabled={isRegenerating}
                          onClick={handleRegenerate}
                        >
                          <ArrowClockwiseIcon className="size-4" aria-hidden />
                          {isRegenerating ? 'Regenerating…' : 'Regenerate timeline'}
                        </Button>
                      </div>
                    </div>

                    {detail.timeline && detail.timeline.tasks.length > 0 ? (
                      <TimelineTaskList tasks={detail.timeline.tasks} />
                    ) : (
                      <EmptyState
                        icon={<CalendarBlankIcon />}
                        title="No tasks yet"
                        description="Generate the timeline to build the checklist from the programme deadline."
                        action={
                          <Button
                            variant="outline"
                            disabled={isRegenerating}
                            onClick={handleRegenerate}
                          >
                            Generate timeline
                          </Button>
                        }
                      />
                    )}
                  </CardContent>
                </Card>
              ) : null}

              {!detailError && !detailLoading && !detail && selectedSummary ? (
                <EmptyState
                  icon={<CalendarBlankIcon />}
                  title="Select an application"
                  description="Choose an application on the left to see its timeline."
                />
              ) : null}
            </div>
          </div>
        ) : null}
      </section>
    </main>
  )
}
