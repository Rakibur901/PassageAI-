import {
  ArrowRightIcon,
  ChartLineUpIcon,
  FilesIcon,
  GaugeIcon,
  GraduationCapIcon,
  ListChecksIcon,
  PiggyBankIcon,
  PrinterIcon,
  UserCircleIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { getApiErrorMessage, isNotFoundError } from '@/api/errors'
import { getReadiness } from '@/api/readiness'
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
import { Progress } from '@/components/ui/progress'
import { Skeleton } from '@/components/ui/skeleton'
import { useAuth } from '@/hooks/useAuth'
import type { ReadinessReport } from '@/types/readiness'

/**
 * Display maximum for each block. The backend owns the actual weights and
 * returns the earned points in `breakdown`; these are labels only.
 */
const SECTION_META = [
  {
    key: 'profile',
    label: 'Profile',
    max: 40,
    to: '/profile',
    icon: UserCircleIcon,
  },
  {
    key: 'documents',
    label: 'Documents',
    max: 25,
    to: '/documents',
    icon: FilesIcon,
  },
  {
    key: 'language',
    label: 'Language',
    max: 15,
    to: '/profile',
    icon: GraduationCapIcon,
  },
  {
    key: 'funds',
    label: 'Funds',
    max: 20,
    to: '/financial-assessment',
    icon: PiggyBankIcon,
  },
] as const

function scoreTone(
  score: number,
): 'success' | 'brand' | 'warning' {
  if (score >= 80) {
    return 'success'
  }
  if (score >= 50) {
    return 'brand'
  }
  return 'warning'
}

function ReadinessLoading() {
  return (
    <div className="space-y-6">
      <Skeleton className="h-60 rounded-xl" />
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {Array.from({ length: 4 }, (_, index) => (
          <Skeleton key={index} className="h-36 rounded-xl" />
        ))}
      </div>
      <Skeleton className="h-64 rounded-xl" />
    </div>
  )
}

function ReportView({
  report,
  userEmail,
}: {
  report: ReadinessReport
  userEmail?: string
}) {
  const generatedLabel = new Date().toLocaleDateString(undefined, {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
  })

  return (
    <div className="space-y-8">
      <div className="hidden border-b border-slate-300 pb-4 print:block">
        <p className="text-xs font-semibold tracking-wider text-indigo-700 uppercase">
          Passage AI · Application Readiness Report
        </p>
        <p className="mt-1 text-2xl font-bold text-slate-900">
          Readiness score: {report.score} / 100
        </p>
        <p className="mt-1 text-sm text-slate-600">
          {userEmail ? `Prepared for ${userEmail} · ` : ''}Generated {generatedLabel}
        </p>
      </div>

      <Card className="print-avoid-break">
        <CardContent className="space-y-6">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div className="flex items-start gap-3">
              <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
                <ChartLineUpIcon
                  weight="duotone"
                  className="size-6"
                  aria-hidden
                />
              </span>
              <div>
                <p className="caption-3 text-brand-600">Readiness score</p>
                <h2 className="heading-5 mt-1">
                  Your application readiness
                </h2>
                <p className="caption-2 text-muted-foreground mt-1">
                  Calculated now from your profile, documents, language tests
                  and latest proof of funds check.
                </p>
              </div>
            </div>
            <Badge tone={scoreTone(report.score)} size="md">
              {report.score}/100
            </Badge>
          </div>

          <div>
            <div className="flex items-end gap-2">
              <p className="heading-2 tabular-nums">{report.score}</p>
              <p className="body-2 text-muted-foreground pb-2">out of 100</p>
            </div>
            <Progress
              value={report.score}
              className="mt-3"
              aria-label="Readiness score"
            />
          </div>
        </CardContent>
      </Card>

      <section aria-labelledby="breakdown-heading" className="space-y-4">
        <div>
          <h2 id="breakdown-heading" className="heading-6">
            Score breakdown
          </h2>
          <p className="caption-2 text-muted-foreground">
            Four blocks make up the total. Open a tile to work on that section.
          </p>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {SECTION_META.map(({ key, label, max, to, icon: Icon }) => (
            <Link
              key={key}
              to={to}
              className="group bg-card hover:border-brand-200 rounded-xl border border-border/80 p-5 transition-colors duration-300 ease-brand"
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
              <p className="heading-5 mt-4 tabular-nums">
                {report.breakdown[key]} of {max}
              </p>
              <p className="body-5 text-muted-foreground mt-1">{label}</p>
            </Link>
          ))}
        </div>
      </section>

      <Card>
        <CardHeader className="gap-3">
          <div className="flex items-start gap-3">
            <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
              <ListChecksIcon
                weight="duotone"
                className="size-6"
                aria-hidden
              />
            </span>
            <div className="space-y-1">
              <CardTitle>What to do next</CardTitle>
              <CardDescription>
                Every missing item comes from the backend checklist. Work
                through them in any order.
              </CardDescription>
            </div>
          </div>
        </CardHeader>
        <CardContent className="space-y-6">
          {report.missingItems.length === 0 ? (
            <Alert variant="success">
              Everything on the checklist is complete. Keep your documents,
              test scores and funds current.
            </Alert>
          ) : (
            <>
              <ul className="space-y-3">
                {report.missingItems.map((item, index) => (
                  <li
                    key={item}
                    className="bg-sand-50/60 flex items-start gap-3 rounded-lg border border-border/70 p-4"
                  >
                    <span className="bg-card text-brand-600 border-border/70 caption-3 flex size-6 shrink-0 items-center justify-center rounded-full border tabular-nums">
                      {index + 1}
                    </span>
                    <p className="body-5">{item}</p>
                  </li>
                ))}
              </ul>

              <div className="flex flex-wrap gap-2 border-t border-border/70 pt-6 print:hidden">
                <Button asChild variant="outline">
                  <Link to="/profile">Update profile</Link>
                </Button>
                <Button asChild variant="outline">
                  <Link to="/documents">Upload documents</Link>
                </Button>
                <Button asChild variant="outline">
                  <Link to="/financial-assessment">Check proof of funds</Link>
                </Button>
              </div>
            </>
          )}
        </CardContent>
      </Card>
    </div>
  )
}

export function ReadinessPage() {
  const { user } = useAuth()
  const [report, setReport] = useState<ReadinessReport | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [notFound, setNotFound] = useState(false)
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError(null)
    setNotFound(false)
    setReport(null)

    getReadiness()
      .then((data) => {
        if (active) {
          setReport(data)
        }
      })
      .catch((loadError: unknown) => {
        if (!active) {
          return
        }
        if (isNotFoundError(loadError)) {
          setNotFound(true)
        } else {
          setError(
            getApiErrorMessage(
              loadError,
              'Unable to load your readiness assessment.',
            ),
          )
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [reload])

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="flex flex-wrap items-end justify-between gap-4 print:hidden">
          <div className="max-w-[700px] space-y-2">
            <p className="caption-3 text-brand-600">Readiness assessment</p>
            <h1 className="heading-4 text-balance">
              See how ready your application is
            </h1>
            <p className="body-3 text-muted-foreground">
              One score from your profile, documents, language tests and funds,
              with the steps that still need attention.
            </p>
          </div>
          {!loading && !error && !notFound && report ? (
            <Button
              type="button"
              variant="outline"
              onClick={() => window.print()}
            >
              <PrinterIcon className="size-4" aria-hidden />
              Download PDF report
            </Button>
          ) : null}
        </header>

        {loading ? <ReadinessLoading /> : null}

        {!loading && error ? (
          <div className="space-y-3">
            <Alert variant="destructive">{error}</Alert>
            <Button
              variant="outline"
              onClick={() => setReload((key) => key + 1)}
            >
              Try again
            </Button>
          </div>
        ) : null}

        {!loading && !error && notFound ? (
          <EmptyState
            icon={<GaugeIcon />}
            title="Create your profile first"
            description="Readiness is calculated from your profile, documents and plan. Save your profile to start the assessment."
            action={
              <Button asChild variant="outline">
                <Link to="/profile">Go to profile</Link>
              </Button>
            }
          />
        ) : null}

        {!loading && !error && !notFound && report ? (
          <ReportView report={report} userEmail={user?.email} />
        ) : null}
      </section>
    </main>
  )
}
