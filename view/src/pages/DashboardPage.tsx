import {
  ArrowRightIcon,
  CalendarCheckIcon,
  CheckCircleIcon,
  FileTextIcon,
  GraduationCapIcon,
  MicrophoneIcon,
  ShieldCheckIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { getMyProfile } from '@/api/applicants'
import { getApiErrorMessage, isNotFoundError } from '@/api/errors'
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
import { Progress } from '@/components/ui/progress'
import { Skeleton } from '@/components/ui/skeleton'
import { useAuth } from '@/hooks/useAuth'
import type { ApplicantProfile } from '@/types/applicant'

const upcoming = [
  {
    icon: FileTextIcon,
    title: 'Documents',
    description: 'Draft and store statements, CVs and cover letters.',
  },
  {
    icon: GraduationCapIcon,
    title: 'Universities and scholarships',
    description: 'Search, compare and shortlist your options.',
  },
  {
    icon: MicrophoneIcon,
    title: 'Visa practice',
    description: 'Rehearse interview questions with feedback.',
  },
]

export function DashboardPage() {
  const { user } = useAuth()
  const [profile, setProfile] = useState<ApplicantProfile | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let active = true

    getMyProfile()
      .then((data) => {
        if (active) {
          setProfile(data)
        }
      })
      .catch((loadError: unknown) => {
        if (!active || isNotFoundError(loadError)) {
          return
        }
        setError(getApiErrorMessage(loadError, 'Unable to load your profile.'))
      })
      .finally(() => {
        if (active) {
          setIsLoading(false)
        }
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

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="space-y-2">
          <p className="caption-3 text-brand-600">Dashboard</p>
          <h1 className="heading-4 text-balance">Welcome back, {name}</h1>
          <p className="body-3 text-muted-foreground max-w-[680px]">
            Your profile is the base every other feature reads from. Keep it
            current and the rest of the app stays accurate.
          </p>
        </header>

        {error ? <Alert variant="destructive">{error}</Alert> : null}

        <div className="grid gap-6 lg:grid-cols-[1.4fr_1fr]">
          <Card>
            <CardHeader>
              <div className="flex items-start justify-between gap-4">
                <div className="space-y-1">
                  <CardTitle>Profile completion</CardTitle>
                  <CardDescription>
                    {profile?.complete
                      ? 'Every section is filled in. Nice.'
                      : 'A fuller profile means better recommendations later.'}
                  </CardDescription>
                </div>
                {isLoading ? (
                  <Skeleton className="h-9 w-16" />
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

              <Button asChild>
                <Link to="/profile">
                  {profile ? 'Review my profile' : 'Create my profile'}
                  <ArrowRightIcon className="size-4" />
                </Link>
              </Button>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Your account</CardTitle>
              <CardDescription>
                Signed in with this address.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="bg-sand-50 rounded-lg p-4">
                <p className="caption-4 text-muted-foreground">Email</p>
                <p className="body-5 mt-1 break-all">
                  {user?.email ?? 'Loading'}
                </p>
              </div>
              <div className="flex items-start gap-2.5">
                <ShieldCheckIcon
                  weight="duotone"
                  className="text-brand-600 mt-0.5 size-5 shrink-0"
                />
                <p className="caption-2 text-muted-foreground">
                  Your records are private to this account.
                </p>
              </div>
            </CardContent>
          </Card>
        </div>

        <section className="space-y-4">
          <div className="flex items-end justify-between gap-4">
            <div>
              <h2 className="heading-6">Coming next</h2>
              <p className="caption-2 text-muted-foreground mt-1">
                Built in later sprints, in this order.
              </p>
            </div>
            <CalendarCheckIcon
              aria-hidden
              className="text-muted-foreground size-5"
            />
          </div>

          <div className="grid gap-4 sm:grid-cols-3">
            {upcoming.map((item) => (
              <div
                key={item.title}
                className="bg-card rounded-xl border border-dashed border-border p-5"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="bg-muted text-muted-foreground flex size-9 items-center justify-center rounded-lg">
                    <item.icon weight="duotone" className="size-5" />
                  </span>
                  <Badge tone="neutral">Soon</Badge>
                </div>
                <h3 className="title-3 mt-4">{item.title}</h3>
                <p className="caption-2 text-muted-foreground mt-1">
                  {item.description}
                </p>
              </div>
            ))}
          </div>
        </section>
      </section>
    </main>
  )
}
