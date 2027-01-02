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
  GlobeHemisphereWestIcon,
  GraduationCapIcon,
  HospitalIcon,
  ListChecksIcon,
  MagicWandIcon,
  MagnifyingGlassIcon,
  PiggyBankIcon,
  SealCheckIcon,
  ShieldCheckIcon,
  ShieldWarningIcon,
  SparkleIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { getMyProfile } from '@/api/applicants'
import { listApplications } from '@/api/applications'
import { listDocuments } from '@/api/documents'
import { getApiErrorMessage, isNotFoundError } from '@/api/errors'
import { listReminders } from '@/api/reminders'
import { NextBestActionCard } from '@/components/dashboard/NextBestActionCard'
import { OnboardingWizard } from '@/components/dashboard/OnboardingWizard'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { EmptyState } from '@/components/ui/empty-state'
import { Input } from '@/components/ui/input'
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

type ToolCategory = 'all' | 'ai-docs' | 'readiness' | 'discover' | 'travel'

interface WorkspaceTool {
  to: string
  icon: typeof FilesIcon
  title: string
  description: string
  category: Exclude<ToolCategory, 'all'>
  accent: string
  ai?: boolean
}

const categoryTabs: ReadonlyArray<{ id: ToolCategory; label: string }> = [
  { id: 'all', label: 'All tools' },
  { id: 'ai-docs', label: 'AI & Documents' },
  { id: 'readiness', label: 'Readiness & Finance' },
  { id: 'discover', label: 'Discover' },
  { id: 'travel', label: 'Travel & Schedule' },
]

const tools: WorkspaceTool[] = [
  {
    to: '/document-generator',
    icon: MagicWandIcon,
    title: 'AI Document Studio',
    description:
      'Generate tailored SOPs or cover letters from your profile with version history.',
    category: 'ai-docs',
    accent: 'bg-indigo-500/12 text-indigo-600 dark:text-indigo-400',
    ai: true,
  },
  {
    to: '/interview',
    icon: ChatCircleTextIcon,
    title: 'Mock Visa Interview',
    description:
      'Practise realistic embassy questions with AI and review scored feedback.',
    category: 'ai-docs',
    accent: 'bg-violet-500/12 text-violet-600 dark:text-violet-400',
    ai: true,
  },
  {
    to: '/documents',
    icon: FilesIcon,
    title: 'Document Tracker',
    description: 'Verify passports, photos & PDFs locally on your device—zero server uploads.',
    category: 'ai-docs',
    accent: 'bg-sky-500/12 text-sky-600 dark:text-sky-400',
  },
  {
    to: '/document-check',
    icon: CheckCircleIcon,
    title: 'Document Check',
    description: 'Spot missing, expired, or unverified documents before submitting.',
    category: 'ai-docs',
    accent: 'bg-emerald-500/12 text-emerald-600 dark:text-emerald-400',
  },
  {
    to: '/tracking',
    icon: ListChecksIcon,
    title: 'Applications',
    description: 'Move tasks along and track every university submission in one board.',
    category: 'readiness',
    accent: 'bg-indigo-500/12 text-indigo-600 dark:text-indigo-400',
  },
  {
    to: '/readiness',
    icon: GaugeIcon,
    title: 'Readiness Score',
    description: 'See your 0–100 score and the exact steps still missing.',
    category: 'readiness',
    accent: 'bg-emerald-500/12 text-emerald-600 dark:text-emerald-400',
  },
  {
    to: '/visa-risk',
    icon: ShieldWarningIcon,
    title: 'Visa Risk Check',
    description: 'Run a transparent rule-based check and surface risk factors early.',
    category: 'readiness',
    accent: 'bg-amber-500/12 text-amber-600 dark:text-amber-400',
  },
  {
    to: '/readiness-review',
    icon: SealCheckIcon,
    title: 'Final Review',
    description: 'Review blockers and warnings right before you submit an application.',
    category: 'readiness',
    accent: 'bg-indigo-500/12 text-indigo-600 dark:text-indigo-400',
  },
  {
    to: '/financial-plan',
    icon: CalculatorIcon,
    title: 'Financial Plan',
    description: 'Estimate tuition, living, and relocation budgets per application.',
    category: 'readiness',
    accent: 'bg-emerald-500/12 text-emerald-600 dark:text-emerald-400',
  },
  {
    to: '/financial-assessment',
    icon: PiggyBankIcon,
    title: 'Proof of Funds',
    description: 'Verify your total funding against your budget and visa minimum.',
    category: 'readiness',
    accent: 'bg-teal-500/12 text-teal-600 dark:text-teal-400',
  },
  {
    to: '/timeline',
    icon: ChartLineUpIcon,
    title: 'Timeline',
    description: 'Every deadline and milestone, ordered chronologically.',
    category: 'travel',
    accent: 'bg-sky-500/12 text-sky-600 dark:text-sky-400',
  },
  {
    to: '/appointments',
    icon: CalendarCheckIcon,
    title: 'Appointments',
    description: 'Schedule embassy, medical, and university slots with reminders.',
    category: 'travel',
    accent: 'bg-amber-500/12 text-amber-600 dark:text-amber-400',
  },
  {
    to: '/departure',
    icon: AirplaneTakeoffIcon,
    title: 'Departure Plan',
    description: 'Prepare flights, housing, currency, and travel papers before flying.',
    category: 'travel',
    accent: 'bg-indigo-500/12 text-indigo-600 dark:text-indigo-400',
  },
  {
    to: '/arrival',
    icon: AirplaneLandingIcon,
    title: 'Arrival Plan',
    description: 'Settle in smoothly with a checklist for your first two weeks abroad.',
    category: 'travel',
    accent: 'bg-emerald-500/12 text-emerald-600 dark:text-emerald-400',
  },
  {
    to: '/universities',
    icon: GraduationCapIcon,
    title: 'Universities',
    description: 'Search programs by country, tuition, degree level, and intake.',
    category: 'discover',
    accent: 'bg-indigo-500/12 text-indigo-600 dark:text-indigo-400',
  },
  {
    to: '/scholarships',
    icon: CurrencyCircleDollarIcon,
    title: 'Scholarships',
    description: 'Find funding awards that fit your profile and track deadlines.',
    category: 'discover',
    accent: 'bg-emerald-500/12 text-emerald-600 dark:text-emerald-400',
  },
  {
    to: '/careers',
    icon: BriefcaseIcon,
    title: 'Career Outlook',
    description: 'Compare occupations, global demand, skills, and salary outlook.',
    category: 'discover',
    accent: 'bg-sky-500/12 text-sky-600 dark:text-sky-400',
  },
  {
    to: '/hospitals',
    icon: HospitalIcon,
    title: 'Hospitals',
    description: 'Look up hospitals and medical departments near target universities.',
    category: 'discover',
    accent: 'bg-rose-500/12 text-rose-600 dark:text-rose-400',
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
  accent: string
  loading: boolean
}

function StatTile({
  to,
  icon: Icon,
  label,
  value,
  caption,
  accent,
  loading,
}: StatTileProps) {
  return (
    <Link to={to} className="card-interactive group p-5">
      <div className="flex items-start justify-between gap-2">
        <span
          className={cn(
            'flex size-10 items-center justify-center rounded-xl',
            accent,
          )}
        >
          <Icon weight="duotone" className="size-5" aria-hidden />
        </span>
        <ArrowRightIcon
          aria-hidden
          className="text-muted-foreground size-4 transition-transform duration-200 group-hover:translate-x-1"
        />
      </div>
      {loading ? (
        <Skeleton className="mt-4 h-8 w-14" />
      ) : (
        <p className="heading-4 mt-4 tabular-nums">{value}</p>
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
  const [selectedCategory, setSelectedCategory] = useState<ToolCategory>('all')
  const [toolQuery, setToolQuery] = useState('')
  const [wizardDismissed, setWizardDismissed] = useState(() => {
    try {
      return localStorage.getItem('passageai.onboardingDismissed') === '1'
    } catch {
      return false
    }
  })
  const [wizardForcedOpen, setWizardForcedOpen] = useState(false)

  useEffect(() => {
    let active = true

    Promise.allSettled([
      getMyProfile(),
      listApplications(0, RECENT_APPLICATION_COUNT),
      listReminders(0, 3, 'SENT'),
      listDocuments({ page: 0, size: 1 }),
    ] as const).then(
      ([profileResult, applicationsResult, remindersResult, documentsResult]) => {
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
      },
    )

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

  const radius = 38
  const circumference = 2 * Math.PI * radius
  const strokeDashoffset = circumference - (percent / 100) * circumference

  const query = toolQuery.trim().toLowerCase()
  const filteredTools = tools.filter((tool) => {
    const matchesCategory =
      selectedCategory === 'all' || tool.category === selectedCategory
    const matchesQuery =
      !query ||
      tool.title.toLowerCase().includes(query) ||
      tool.description.toLowerCase().includes(query)
    return matchesCategory && matchesQuery
  })

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-8 sm:px-6 sm:py-10">
        {/* Command Center Hero Banner */}
        <header className="hero-mesh relative overflow-hidden rounded-3xl border border-border/80 bg-card p-6 shadow-[0_12px_40px_-24px_rgb(15_23_42/0.2)] sm:p-8 dark:shadow-[0_18px_48px_-24px_rgb(0_0_0/0.65)]">
          <div
            aria-hidden
            className="bg-grid-pattern pointer-events-none absolute inset-0 opacity-50 [mask-image:radial-gradient(ellipse_80%_80%_at_90%_10%,black,transparent)]"
          />

          <div className="relative flex flex-col justify-between gap-6 lg:flex-row lg:items-center">
            <div className="max-w-2xl space-y-3">
              <div className="flex flex-wrap items-center gap-2">
                <Badge tone="brand">
                  <SparkleIcon weight="fill" className="size-3" />
                  Student Command Center
                </Badge>
                {profile?.targetCountry ? (
                  <Badge tone="neutral">
                    <GlobeHemisphereWestIcon weight="duotone" className="size-3.5" />
                    Target: {profile.targetCountry}
                    {profile.intendedIntake ? ` · ${profile.intendedIntake}` : ''}
                  </Badge>
                ) : null}
              </div>

              <h1 className="heading-3 text-balance">
                {greeting()}, {name}.
              </h1>
              <p className="body-3 text-muted-foreground max-w-xl">
                Track applications, draft statements with AI, check visa readiness, and keep
                every deadline moving forward from one place.
              </p>

              <div className="flex flex-wrap items-center gap-2.5 pt-2">
                <Button asChild size="sm">
                  <Link to="/document-generator">
                    <MagicWandIcon weight="duotone" className="size-4" />
                    AI Document Studio
                  </Link>
                </Button>
                <Button asChild size="sm" variant="outline">
                  <Link to="/interview">
                    <ChatCircleTextIcon weight="duotone" className="size-4" />
                    Mock Interview
                  </Link>
                </Button>
                <Button asChild size="sm" variant="outline">
                  <Link to="/universities">
                    <GraduationCapIcon weight="duotone" className="size-4" />
                    Find Universities
                  </Link>
                </Button>
              </div>
            </div>

            {/* Circular Profile Readiness Ring */}
            <Link
              to="/profile"
              className="bg-background/80 group flex shrink-0 items-center gap-4 rounded-2xl border border-border/80 p-4 backdrop-blur-md transition-colors hover:border-brand-200"
            >
              <div className="relative flex size-22 shrink-0 items-center justify-center">
                <svg className="size-22 -rotate-90" viewBox="0 0 92 92">
                  <circle
                    cx="46"
                    cy="46"
                    r={radius}
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="7"
                    className="text-muted"
                  />
                  <circle
                    cx="46"
                    cy="46"
                    r={radius}
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="7"
                    strokeLinecap="round"
                    strokeDasharray={circumference}
                    strokeDashoffset={isLoading ? circumference : strokeDashoffset}
                    className="text-brand-600 transition-all duration-700 ease-out"
                  />
                </svg>
                <span className="title-1 text-foreground absolute font-bold tabular-nums">
                  {isLoading ? '…' : `${percent}%`}
                </span>
              </div>
              <div className="min-w-0">
                <p className="caption-4 text-muted-foreground">Master profile</p>
                <p className="title-3 text-foreground mt-0.5">
                  {profile?.complete ? 'Complete' : 'Keep building'}
                </p>
                <span className="caption-3 text-brand-600 mt-1.5 inline-flex items-center gap-1">
                  {profile ? 'Edit profile' : 'Start profile'}
                  <ArrowRightIcon className="size-3.5 transition-transform group-hover:translate-x-0.5" />
                </span>
              </div>
            </Link>
          </div>
        </header>

        {error ? <Alert variant="destructive">{error}</Alert> : null}

        {!isLoading &&
        (wizardForcedOpen ||
          (!wizardDismissed && (!profile || !profile.targetCountry))) ? (
          <OnboardingWizard
            profile={profile}
            defaultName={profile?.fullName ?? ''}
            onCompleted={(updated) => {
              setProfile(updated)
              try {
                localStorage.setItem('passageai.onboardingDismissed', '1')
              } catch {
                // ignore storage errors
              }
            }}
            onDismiss={() => {
              setWizardDismissed(true)
              setWizardForcedOpen(false)
              try {
                localStorage.setItem('passageai.onboardingDismissed', '1')
              } catch {
                // ignore storage errors
              }
            }}
          />
        ) : null}

        <NextBestActionCard
          profile={profile}
          applicationCount={applications?.totalItems ?? 0}
          documentCount={documents?.totalItems ?? 0}
          loading={isLoading}
          onOpenWizard={() => setWizardForcedOpen(true)}
        />

        {/* KPI Metric Row */}
        <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
          <StatTile
            to="/tracking"
            icon={ListChecksIcon}
            label="Applications"
            value={String(applications?.totalItems ?? 0)}
            caption="active in workspace"
            accent="bg-indigo-500/12 text-indigo-600 dark:text-indigo-400"
            loading={isLoading}
          />
          <StatTile
            to="/documents"
            icon={FilesIcon}
            label="Documents"
            value={String(documents?.totalItems ?? 0)}
            caption="stored privately"
            accent="bg-sky-500/12 text-sky-600 dark:text-sky-400"
            loading={isLoading}
          />
          <StatTile
            to="/reminders"
            icon={BellIcon}
            label="Reminders"
            value={String(reminders?.totalItems ?? 0)}
            caption="needing attention"
            accent="bg-amber-500/12 text-amber-600 dark:text-amber-400"
            loading={isLoading}
          />
          <StatTile
            to="/readiness"
            icon={ShieldCheckIcon}
            label="Profile strength"
            value={isLoading ? '0%' : `${percent}%`}
            caption={profile?.complete ? 'submission ready' : 'check readiness'}
            accent="bg-emerald-500/12 text-emerald-600 dark:text-emerald-400"
            loading={isLoading}
          />
        </div>

        {/* Recent Applications + Waiting Reminders */}
        <div className="grid gap-6 lg:grid-cols-[1.55fr_1fr] lg:items-start">
          <Card>
            <CardHeader>
              <div className="flex items-start justify-between gap-4">
                <div className="space-y-1">
                  <CardTitle>Active applications</CardTitle>
                  <p className="caption-2 text-muted-foreground">
                    Your latest target programs and their immediate next step.
                  </p>
                </div>
                <Link
                  to="/tracking"
                  className="caption-3 text-brand-600 hover:text-brand-700 shrink-0 transition-colors"
                >
                  View all
                </Link>
              </div>
            </CardHeader>
            <CardContent>
              {isLoading ? (
                <div className="space-y-3">
                  <Skeleton className="h-20 w-full rounded-xl" />
                  <Skeleton className="h-20 w-full rounded-xl" />
                </div>
              ) : recentApplications.length === 0 ? (
                <EmptyState
                  icon={<GraduationCapIcon weight="duotone" />}
                  title="No applications yet"
                  description="Pick a university and program to create your first application. PassageAI builds the full timeline for you."
                  action={
                    <Button asChild size="sm">
                      <Link to="/universities">Find a university</Link>
                    </Button>
                  }
                />
              ) : (
                <ul className="space-y-3">
                  {recentApplications.map((application) => (
                    <li key={application.id}>
                      <Link
                        to="/tracking"
                        className="bg-sand-50/80 hover:border-brand-200 hover:bg-brand-50/40 block rounded-xl border border-border/70 p-4 transition-colors"
                      >
                        <div className="flex flex-wrap items-start justify-between gap-2">
                          <div className="min-w-0">
                            <p className="title-3 truncate">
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
                            Next: <span className="text-foreground font-medium">{application.nextTaskTitle}</span>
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
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <div className="flex items-start justify-between gap-4">
                <div className="space-y-1">
                  <CardTitle>Upcoming reminders</CardTitle>
                  <p className="caption-2 text-muted-foreground">
                    Deadlines and appointments flagged for you.
                  </p>
                </div>
                <Link
                  to="/reminders"
                  className="caption-3 text-brand-600 hover:text-brand-700 shrink-0 transition-colors"
                >
                  View all
                </Link>
              </div>
            </CardHeader>
            <CardContent>
              {isLoading ? (
                <div className="space-y-3">
                  <Skeleton className="h-12 w-full" />
                  <Skeleton className="h-12 w-full" />
                </div>
              ) : waitingReminders.length === 0 ? (
                <div className="bg-sand-50/80 rounded-xl border border-border/70 p-4 text-center">
                  <CheckCircleIcon
                    weight="duotone"
                    className="text-success mx-auto size-7"
                  />
                  <p className="body-5 text-foreground mt-2">All caught up</p>
                  <p className="caption-5 text-muted-foreground mt-1">
                    Reminders appear automatically when tasks or appointments come due.
                  </p>
                </div>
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

        {/* Categorized Workspace Tools with Live Search */}
        <section className="space-y-5 pt-2">
          <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
            <div>
              <h2 className="heading-5">Workspace tools</h2>
              <p className="caption-2 text-muted-foreground mt-1">
                Filter by stage or search to jump straight into any module.
              </p>
            </div>

            <div className="relative w-full sm:w-64">
              <MagnifyingGlassIcon
                aria-hidden
                className="text-muted-foreground pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2"
              />
              <Input
                value={toolQuery}
                onChange={(event) => setToolQuery(event.target.value)}
                placeholder="Search tools..."
                aria-label="Filter workspace tools"
                className="h-9 pl-9"
              />
            </div>
          </div>

          <div
            role="tablist"
            aria-label="Tool categories"
            className="flex flex-wrap gap-1.5"
          >
            {categoryTabs.map((tab) => {
              const active = selectedCategory === tab.id
              return (
                <button
                  key={tab.id}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  onClick={() => setSelectedCategory(tab.id)}
                  className={cn(
                    'rounded-full px-3.5 py-1.5 text-xs font-semibold transition-all duration-200',
                    active
                      ? 'bg-primary text-primary-foreground shadow-xs'
                      : 'bg-card text-muted-foreground hover:border-brand-200 hover:text-foreground border border-border/80',
                  )}
                >
                  {tab.label}
                </button>
              )
            })}
          </div>

          {filteredTools.length === 0 ? (
            <EmptyState
              icon={<MagnifyingGlassIcon weight="duotone" />}
              title="No matching tools"
              description="Try another search term or switch back to All tools."
              action={
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => {
                    setSelectedCategory('all')
                    setToolQuery('')
                  }}
                >
                  Reset filter
                </Button>
              }
            />
          ) : (
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {filteredTools.map((tool) => (
                <Link
                  key={tool.to}
                  to={tool.to}
                  className="card-interactive group flex items-start gap-4 p-5"
                >
                  <span
                    className={cn(
                      'flex size-11 shrink-0 items-center justify-center rounded-xl',
                      tool.accent,
                    )}
                  >
                    <tool.icon weight="duotone" className="size-5.5" aria-hidden />
                  </span>
                  <span className="min-w-0 flex-1">
                    <span className="flex items-center gap-2">
                      <span className="title-3 truncate">{tool.title}</span>
                      {tool.ai ? (
                        <span className="bg-brand-100 text-brand-700 rounded-md px-1.5 py-0.5 text-[10px] font-bold">
                          AI
                        </span>
                      ) : null}
                      <ArrowRightIcon
                        aria-hidden
                        className="text-muted-foreground ml-auto size-3.5 shrink-0 transition-transform duration-200 group-hover:translate-x-1"
                      />
                    </span>
                    <span className="caption-2 text-muted-foreground mt-1 block">
                      {tool.description}
                    </span>
                  </span>
                </Link>
              ))}
            </div>
          )}
        </section>
      </section>
    </main>
  )
}
