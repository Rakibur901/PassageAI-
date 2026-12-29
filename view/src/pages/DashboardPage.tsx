import {
  AirplaneLandingIcon,
  AirplaneTakeoffIcon,
  ArrowRightIcon,
  BellIcon,
  BriefcaseIcon,
  CalculatorIcon,
  CalendarCheckIcon,
  ChartLineUpIcon,
  ChatCircleTextIcon,
  CheckCircleIcon,
  CurrencyCircleDollarIcon,
  FilesIcon,
  GaugeIcon,
  GraduationCapIcon,
  HospitalIcon,
  ListChecksIcon,
  MagicWandIcon,
  PiggyBankIcon,
  SealCheckIcon,
  ShieldCheckIcon,
  ShieldWarningIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { getMyProfile } from '@/api/applicants'
import { listApplications } from '@/api/applications'
import { listDocuments } from '@/api/documents'
import { getApiErrorMessage, isNotFoundError } from '@/api/errors'
import { listReminders } from '@/api/reminders'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { EmptyState } from '@/components/ui/empty-state'
import { Progress } from '@/components/ui/progress'
import { Skeleton } from '@/components/ui/skeleton'
import { useAuth } from '@/hooks/useAuth'
import {
  applicationStatusLabel,
  applicationStatusTone,
} from '@/lib/application-options'
import { formatDate } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { ApplicantProfile } from '@/types/applicant'
import type { ApplicationSummary } from '@/types/application'
import type { DocumentRecord } from '@/types/document'
import type { ReminderRecord } from '@/types/reminder'
import type { PageResponse } from '@/types/search'

const RECENT_APPLICATION_COUNT = 3

const tools = [
  {
    to: '/documents',
    icon: FilesIcon,
    title: 'Documents',
    description: 'Upload, download and edit the files each application needs.',
  },
  {
    to: '/document-check',
    icon: CheckCircleIcon,
    title: 'Document check',
    description: 'See which required documents are still missing or invalid.',
  },
  {
    to: '/document-generator',
    icon: MagicWandIcon,
    title: 'Document generator',
    description:
      'Generate an SOP or cover letter from your profile and keep every version.',
  },
  {
    to: '/timeline',
    icon: ChartLineUpIcon,
    title: 'Timeline',
    description: 'Every deadline and task, in the order you will meet them.',
  },
  {
    to: '/financial-plan',
    icon: CalculatorIcon,
    title: 'Financial plan',
    description: 'Estimate tuition, living and relocation costs per application.',
  },
  {
    to: '/financial-assessment',
    icon: PiggyBankIcon,
    title: 'Proof of funds',
    description: 'Check your funding against the plan and visa minimum.',
  },
  {
    to: '/readiness',
    icon: GaugeIcon,
    title: 'Readiness',
    description: 'See your score and the steps still missing.',
  },
  {
    to: '/visa-risk',
    icon: ShieldWarningIcon,
    title: 'Visa risk',
    description: 'Run a rule-based check and see what needs attention.',
  },
  {
    to: '/readiness-review',
    icon: SealCheckIcon,
    title: 'Final review',
    description: 'See blockers and warnings before you submit an application.',
  },
  {
    to: '/interview',
    icon: ChatCircleTextIcon,
    title: 'Mock interview',
    description: 'Practise visa questions with AI and review your feedback.',
  },
  {
    to: '/tracking',
    icon: ListChecksIcon,
    title: 'Applications',
    description: 'Move tasks along and watch each application progress.',
  },
  {
    to: '/appointments',
    icon: CalendarCheckIcon,
    title: 'Appointments',
    description: 'Book embassy, medical and university slots with reminders.',
  },
  {
    to: '/departure',
    icon: AirplaneTakeoffIcon,
    title: 'Departure plan',
    description: 'Prepare flights, housing, money and papers before you leave.',
  },
  {
    to: '/arrival',
    icon: AirplaneLandingIcon,
    title: 'Arrival plan',
    description: 'Settle in with a checklist for your first two weeks.',
  },
  {
    to: '/universities',
    icon: GraduationCapIcon,
    title: 'Universities',
    description: 'Search programs by country, tuition and intake.',
  },
  {
    to: '/scholarships',
    icon: CurrencyCircleDollarIcon,
    title: 'Scholarships',
    description: 'Find funding that fits your profile and deadlines.',
  },
  {
    to: '/careers',
    icon: BriefcaseIcon,
    title: 'Careers',
    description: 'Compare occupations, demand and salary outlook.',
  },
  {
    to: '/hospitals',
    icon: HospitalIcon,
    title: 'Hospitals',
    description: 'Look up hospitals and departments near a university.',
  },
]

function greeting(): string {
  const hour = new Date().getHours()
  if (hour < 12) {
    return 'Good morning'
  }
  if (hour < 18) {
    return 'Good afternoon'
  }
  return 'Good evening'
}

interface StatTileProps {
  to: string
  icon: typeof FilesIcon
  label: string
  value: string
  caption: string
  loading: boolean
}

function StatTile({
  to,
  icon: Icon,
  label,
  value,
  caption,
  loading,
}: StatTileProps) {
  return (
    <Link
      to={to}
      className="group bg-card rounded-xl border border-border/80 p-5 transition-colors duration-300 ease-brand hover:border-brand-200"
    >
      <div className="flex items-start justify-between gap-2">
        <span className="bg-brand-50 text-brand-600 flex size-9 items-center justify-center rounded-lg">
          <Icon weight="duotone" className="size-5" aria-hidden />
        </span>
        <ArrowRightIcon
          aria-hidden
          className="text-muted-foreground size-4 transition-transform duration-300 ease-brand group-hover:translate-x-0.5"
        />
      </div>
      {loading ? (
        <Skeleton className="mt-4 h-8 w-12" />
      ) : (
        <p className="heading-5 mt-4 tabular-nums">{value}</p>
      )}
      <p className="title-4 mt-1">{label}</p>
      <p className="caption-5 text-muted-foreground mt-0.5">{caption}</p>
    </Link>
  )
}

export function DashboardPage() {
  const { user } = useAuth()
  const [profile, setProfile] = useState<ApplicantProfile | null>(null)
  const [applications, setApplications] =
    useState<PageResponse<ApplicationSummary> | null>(null)
  const [reminders, setReminders] =
    useState<PageResponse<ReminderRecord> | null>(null)
  const [documents, setDocuments] =
    useState<PageResponse<DocumentRecord> | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let active = true

    Promise.allSettled([
      getMyProfile(),
      listApplications(0, RECENT_APPLICATION_COUNT),
      listReminders(0, 3, 'SENT'),
      listDocuments({ page: 0, size: 1 }),
    ] as const).then(([profileResult, applicationsResult, remindersResult, documentsResult]) => {
      if (!active) {
        return
      }

      const problems: string[] = []

      if (profileResult.status === 'fulfilled') {
        setProfile(profileResult.value)
      } else if (!isNotFoundError(profileResult.reason)) {
        problems.push(
          getApiErrorMessage(
            profileResult.reason,
            'Unable to load your profile.',
          ),
        )
      }

      if (applicationsResult.status === 'fulfilled') {
        setApplications(applicationsResult.value)
      } else {
        problems.push(
          getApiErrorMessage(
            applicationsResult.reason,
            'Unable to load your applications.',
          ),
        )
      }

      if (remindersResult.status === 'fulfilled') {
        setReminders(remindersResult.value)
      } else {
        problems.push(
          getApiErrorMessage(
            remindersResult.reason,
            'Unable to load your reminders.',
          ),
        )
      }

      if (documentsResult.status === 'fulfilled') {
        setDocuments(documentsResult.value)
      } else {
        problems.push(
          getApiErrorMessage(
            documentsResult.reason,
            'Unable to load your documents.',
          ),
        )
      }

      setError(problems[0] ?? null)
      setIsLoading(false)
    })

    return () => {
      active = false
    }
  }, [])

  const percent = profile?.completionPercent ?? 0
  const name =
    profile?.fullName?.trim().split(' ')[0] ??
    user?.email?.split('@')[0] ??
    'there'
  const recentApplications = applications?.content ?? []
  const waitingReminders = reminders?.content ?? []

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl px-4 py-10 sm:px-6 sm:py-14">
        <header className="max-w-3xl space-y-3">
          <p className="caption-3 text-brand-600">Dashboard</p>
          <h1 className="heading-3 text-balance">
            {greeting()}, {name}.
          </h1>
          <p className="body-3 text-muted-foreground max-w-[680px]">
            One place for your applications, documents and deadlines. Pick up
            wherever you left off.
          </p>
        </header>

        {error ? (
          <Alert variant="destructive" className="mt-8">
            {error}
          </Alert>
        ) : null}

        <div className="mt-10 grid grid-cols-2 gap-4 lg:grid-cols-4">
          <StatTile
            to="/tracking"
            icon={ListChecksIcon}
            label="Applications"
            value={String(applications?.totalItems ?? 0)}
            caption="in your workspace"
            loading={isLoading}
          />
          <StatTile
            to="/documents"
            icon={FilesIcon}
            label="Documents"
            value={String(documents?.totalItems ?? 0)}
            caption="stored and private"
            loading={isLoading}
          />
          <StatTile
            to="/reminders"
            icon={BellIcon}
            label="Reminders"
            value={String(reminders?.totalItems ?? 0)}
            caption="waiting for you"
            loading={isLoading}
          />
          <StatTile
            to="/profile"
            icon={ShieldCheckIcon}
            label="Profile"
            value={isLoading ? '0%' : `${percent}%`}
            caption={profile?.complete ? 'complete' : 'still growing'}
            loading={isLoading}
          />
        </div>

        <div className="mt-6 grid gap-6 lg:grid-cols-[1.5fr_1fr] lg:items-start">
          <Card>
            <CardHeader>
              <div className="flex items-start justify-between gap-4">
                <div className="space-y-1">
                  <CardTitle>Profile completion</CardTitle>
                  <p className="caption-2 text-muted-foreground">
                    Every feature reads from this profile, so a fuller one
                    makes each step more accurate.
                  </p>
                </div>
                {isLoading ? (
                  <Skeleton className="h-8 w-14" />
                ) : (
                  <span className="heading-4 tabular-nums">{percent}%</span>
                )}
              </div>
            </CardHeader>
            <CardContent className="space-y-6">
              {isLoading ? (
                <Skeleton className="h-2 w-full rounded-full" />
              ) : (
                <Progress value={percent} aria-label="Profile completion" />
              )}

              {isLoading ? (
                <div className="space-y-2">
                  <Skeleton className="h-4 w-56" />
                  <Skeleton className="h-4 w-40" />
                </div>
              ) : (
                <div className="flex flex-wrap items-center gap-2">
                  <Badge tone={profile?.complete ? 'success' : 'brand'}>
                    {profile?.complete ? (
                      <CheckCircleIcon weight="fill" className="size-3.5" />
                    ) : null}
                    {profile?.complete ? 'Complete' : 'In progress'}
                  </Badge>
                  <span className="caption-2 text-muted-foreground">
                    {profile
                      ? `${profile.educations.length} education, ${profile.workExperiences.length} work, ${profile.languageTests.length} language test`
                      : 'No profile saved yet'}
                  </span>
                </div>
              )}

              {isLoading ? (
                <Skeleton className="h-10 w-44 rounded-lg" />
              ) : (
                <Button asChild>
                  <Link to="/profile">
                    {profile ? 'Review my profile' : 'Create my profile'}
                    <ArrowRightIcon className="size-4" />
                  </Link>
                </Button>
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <div className="flex items-start justify-between gap-4">
                <div className="space-y-1">
                  <CardTitle>Waiting for you</CardTitle>
                  <p className="caption-2 text-muted-foreground">
                    Reminders Passage has flagged.
                  </p>
                </div>
                <Link
                  to="/reminders"
                  className="caption-3 text-brand-600 hover:text-brand-700 rounded-lg transition-colors duration-300 ease-brand"
                >
                  View all
                </Link>
              </div>
            </CardHeader>
            <CardContent>
              {isLoading ? (
                <div className="space-y-3">
                  <Skeleton className="h-10 w-full" />
                  <Skeleton className="h-10 w-full" />
                </div>
              ) : waitingReminders.length === 0 ? (
                <p className="caption-2 text-muted-foreground">
                  Nothing waiting. Reminders appear here when a task or
                  appointment comes due.
                </p>
              ) : (
                <ul className="divide-border/70 divide-y">
                  {waitingReminders.map((reminder) => (
                    <li key={reminder.id} className="py-3 first:pt-0 last:pb-0">
                      <p className="body-5">{reminder.message}</p>
                      <p className="caption-4 text-muted-foreground mt-1 tabular-nums">
                        Due {formatDate(reminder.remindAt.slice(0, 10))}
                      </p>
                    </li>
                  ))}
                </ul>
              )}
            </CardContent>
          </Card>
        </div>

        <section className="mt-10">
          <div className="flex items-end justify-between gap-4">
            <div>
              <h2 className="heading-6">Your applications</h2>
              <p className="caption-2 text-muted-foreground mt-1">
                The most recent ones, with their next task.
              </p>
            </div>
            <Link
              to="/tracking"
              className="caption-3 text-brand-600 hover:text-brand-700 rounded-lg transition-colors duration-300 ease-brand"
            >
              View all
            </Link>
          </div>

          <div className="mt-4">
            {isLoading ? (
              <div className="space-y-3">
                <Skeleton className="h-24 w-full rounded-xl" />
                <Skeleton className="h-24 w-full rounded-xl" />
              </div>
            ) : recentApplications.length === 0 ? (
              <EmptyState
                icon={<GraduationCapIcon weight="duotone" />}
                title="No applications yet"
                description="Pick a university and program to create your first application. Passage builds the timeline for you."
                action={
                  <Button asChild size="sm">
                    <Link to="/universities">Find a university</Link>
                  </Button>
                }
              />
            ) : (
              <ul className="bg-card overflow-hidden rounded-xl border border-border/80">
                {recentApplications.map((application) => (
                  <li
                    key={application.id}
                    className="border-border/70 border-b last:border-b-0"
                  >
                    <Link
                      to="/tracking"
                      className="block px-5 py-4 transition-colors duration-300 ease-brand hover:bg-sand-50"
                    >
                      <div className="flex flex-wrap items-start justify-between gap-2">
                        <div className="min-w-0">
                          <p className="title-2 truncate">
                            {application.universityName}
                          </p>
                          <p className="caption-2 text-muted-foreground">
                            {application.programName} · {application.targetIntake}
                          </p>
                        </div>
                        <Badge tone={applicationStatusTone(application.status)}>
                          {applicationStatusLabel(application.status)}
                        </Badge>
                      </div>

                      <div className="mt-3 flex items-center gap-3">
                        <Progress
                          value={application.progressPercent}
                          aria-label={`${application.universityName} progress`}
                          className="h-1.5 max-w-56"
                        />
                        <span className="caption-4 text-muted-foreground tabular-nums">
                          {application.completedTaskCount}/
                          {application.taskCount} tasks
                        </span>
                      </div>

                      {application.nextTaskTitle ? (
                        <p className="caption-2 text-muted-foreground mt-2">
                          Next: {application.nextTaskTitle}
                          {application.nextTaskDueDate
                            ? ` · ${formatDate(application.nextTaskDueDate)}`
                            : ''}
                        </p>
                      ) : null}
                    </Link>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </section>

        <section className="mt-10">
          <div>
            <h2 className="heading-6">Everything in your workspace</h2>
            <p className="caption-2 text-muted-foreground mt-1">
              All of it is live today, not a roadmap.
            </p>
          </div>

          <div className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {tools.map((tool) => (
              <Link
                key={tool.to}
                to={tool.to}
                className={cn(
                  'group bg-card flex items-start gap-4 rounded-xl border border-border/80 p-5',
                  'transition-colors duration-300 ease-brand hover:border-brand-200',
                )}
              >
                <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
                  <tool.icon weight="duotone" className="size-5" aria-hidden />
                </span>
                <span className="min-w-0">
                  <span className="flex items-center gap-1.5">
                    <span className="title-3">{tool.title}</span>
                    <ArrowRightIcon
                      aria-hidden
                      className="text-muted-foreground size-3.5 transition-transform duration-300 ease-brand group-hover:translate-x-0.5"
                    />
                  </span>
                  <span className="caption-2 text-muted-foreground mt-1 block">
                    {tool.description}
                  </span>
                </span>
              </Link>
            ))}
          </div>
        </section>
      </section>
    </main>
  )
}
