import {
  CheckCircleIcon,
  PrinterIcon,
  WarningCircleIcon,
  XCircleIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { getApiErrorMessage } from '@/api/errors'
import { getReadinessReview } from '@/api/readinessReview'
import { ApplicationWorkspace } from '@/components/applications/ApplicationWorkspace'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'
import type {
  ReadinessReview,
  ReviewArea,
  ReviewItem,
  ReviewOutcome,
  ReviewVerdict,
} from '@/types/readinessReview'

const VERDICTS: Record<
  ReviewVerdict,
  { label: string; tone: 'success' | 'brand' | 'warning' }
> = {
  READY: { label: 'Ready to submit', tone: 'success' },
  READY_WITH_WARNINGS: { label: 'Ready with warnings', tone: 'brand' },
  NOT_READY: { label: 'Not ready', tone: 'warning' },
}

const OUTCOMES: Record<
  ReviewOutcome,
  { label: string; icon: typeof CheckCircleIcon; iconClass: string }
> = {
  BLOCKER: {
    label: 'Blocker',
    icon: XCircleIcon,
    iconClass: 'text-destructive',
  },
  WARNING: {
    label: 'Warning',
    icon: WarningCircleIcon,
    iconClass: 'text-brand-600',
  },
  PASS: { label: 'Passed', icon: CheckCircleIcon, iconClass: 'text-success' },
}

/** Where the applicant goes to fix each part of the review. */
const AREAS: Record<ReviewArea, { label: string; to: string; action: string }> =
  {
    PROFILE: { label: 'Profile', to: '/profile', action: 'Open profile' },
    LANGUAGE: {
      label: 'English test',
      to: '/profile',
      action: 'Open profile',
    },
    DOCUMENTS: {
      label: 'Documents',
      to: '/document-check',
      action: 'Check documents',
    },
    FUNDS: {
      label: 'Proof of funds',
      to: '/financial-plan',
      action: 'Open financial plan',
    },
    VISA_RISK: {
      label: 'Visa risk',
      to: '/visa-risk',
      action: 'Open visa risk',
    },
    TASKS: { label: 'Tasks', to: '/tracking', action: 'Open tasks' },
  }

const GROUPS: { outcome: ReviewOutcome; title: string }[] = [
  { outcome: 'BLOCKER', title: 'Fix before submitting' },
  { outcome: 'WARNING', title: 'Worth checking' },
  { outcome: 'PASS', title: 'Passed' },
]

function ReviewRow({ item }: { item: ReviewItem }) {
  const outcome = OUTCOMES[item.outcome]
  const area = AREAS[item.area]
  const Icon = outcome.icon

  return (
    <li className="bg-card print-avoid-break flex flex-wrap items-start gap-3 rounded-xl border border-border/80 p-4">
      <Icon
        className={cn('mt-0.5 size-5 shrink-0', outcome.iconClass)}
        weight="fill"
        aria-label={outcome.label}
      />
      <div className="min-w-0 flex-1 basis-60 space-y-1">
        <p className="title-3">{area.label}</p>
        <p className="caption-2 text-muted-foreground">{item.detail}</p>
      </div>
      {item.outcome === 'PASS' ? null : (
        <Button asChild variant="outline" size="sm" className="print:hidden">
          <Link to={area.to}>{area.action}</Link>
        </Button>
      )}
    </li>
  )
}

function ReviewPanel({ applicationId }: { applicationId: string }) {
  const [review, setReview] = useState<ReadinessReview | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let active = true

    getReadinessReview(applicationId)
      .then((data) => {
        if (active) {
          setReview(data)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load this review.'),
          )
        }
      })

    return () => {
      active = false
    }
  }, [applicationId, reload])

  if (error) {
    return (
      <div className="space-y-3">
        <Alert variant="destructive">{error}</Alert>
        <Button
          variant="outline"
          onClick={() => {
            setError(null)
            setReload((key) => key + 1)
          }}
        >
          Try again
        </Button>
      </div>
    )
  }

  if (!review) {
    return (
      <div className="space-y-4" aria-busy>
        <Skeleton className="h-36 rounded-xl" />
        <Skeleton className="h-64 rounded-xl" />
      </div>
    )
  }

  const verdict = VERDICTS[review.verdict]

  return (
    <>
      <div className="hidden border-b border-slate-300 pb-4 print:block">
        <p className="text-xs font-semibold tracking-wider text-indigo-700 uppercase">
          Passage AI · Final Application Review
        </p>
        <p className="mt-1 text-2xl font-bold text-slate-900">
          {review.universityName} — {review.programName}
        </p>
        <p className="mt-1 text-sm text-slate-600">
          Verdict: {verdict.label} · Readiness score: {review.readinessScore}/100
        </p>
      </div>

      <Card className="print-avoid-break">
        <CardHeader>
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div className="space-y-1">
              <h2 className="title-1">{review.universityName}</h2>
              <p className="caption-2 text-muted-foreground">
                {review.programName}
              </p>
            </div>
            <Badge tone={verdict.tone} size="md">
              {verdict.label}
            </Badge>
          </div>
        </CardHeader>
        <CardContent className="space-y-3">
          <p className="body-3">{review.summary}</p>
          <p className="caption-2 text-muted-foreground">
            Overall readiness score: {review.readinessScore} of 100.{' '}
            <Link to="/readiness" className="text-brand-700 underline">
              See how it is made up
            </Link>
          </p>
        </CardContent>
      </Card>

      {GROUPS.map((group) => {
        const items = review.items.filter(
          (item) => item.outcome === group.outcome,
        )
        return items.length > 0 ? (
          <section key={group.outcome} className="space-y-2">
            <h3 className="title-3">
              {group.title} ({items.length})
            </h3>
            <ul className="space-y-2">
              {items.map((item) => (
                <ReviewRow key={item.area} item={item} />
              ))}
            </ul>
          </section>
        ) : null
      })}
    </>
  )
}

export function ReadinessReviewPage() {
  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="flex flex-wrap items-end justify-between gap-4 print:hidden">
          <div className="max-w-[700px] space-y-2">
            <p className="caption-3 text-brand-600">Final review</p>
            <h1 className="heading-4 text-balance">
              Check an application before you submit it
            </h1>
            <p className="body-3 text-muted-foreground">
              Your profile, documents, funds, visa risk and tasks in one list.
              Blockers must be fixed first. Warnings are worth a look.
            </p>
          </div>
          <Button
            type="button"
            variant="outline"
            onClick={() => window.print()}
          >
            <PrinterIcon className="size-4" aria-hidden />
            Print / Save PDF
          </Button>
        </header>

        <ApplicationWorkspace emptyDescription="The final review checks one application at a time. Create an application first.">
          {(application) => <ReviewPanel applicationId={application.id} />}
        </ApplicationWorkspace>
      </section>
    </main>
  )
}
