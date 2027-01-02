import {
  ArrowClockwiseIcon,
  CheckCircleIcon,
  ClockIcon,
  CurrencyCircleDollarIcon,
  FilesIcon,
  GraduationCapIcon,
  ListChecksIcon,
  ShieldWarningIcon,
  TranslateIcon,
  UsersThreeIcon,
} from '@phosphor-icons/react'
import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import { listApplications } from '@/api/applications'
import { DATA_UPDATED_EVENT, VISA_RISK_DIRTY_KEY } from '@/api/client'
import { getApiErrorMessage, isNotFoundError } from '@/api/errors'
import { getLatestVisaRisk, runVisaRiskAssessment } from '@/api/visaRisk'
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
import { showToast } from '@/components/ui/toast'
import { formatDateTime } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { ApplicationSummary } from '@/types/application'
import type {
  RiskFactorRecord,
  RiskLevel,
  VisaRiskAssessment,
} from '@/types/visaRisk'

const APPLICATION_PAGE_SIZE = 20

const FACTOR_META: Record<
  string,
  { label: string; icon: typeof ShieldWarningIcon }
> = {
  FUNDS: { label: 'Proof of funds', icon: CurrencyCircleDollarIcon },
  DOCUMENTS: { label: 'Documents', icon: FilesIcon },
  STUDY_GAP: { label: 'Study gap', icon: GraduationCapIcon },
  TIES: { label: 'Ties to home country', icon: UsersThreeIcon },
  LANGUAGE: { label: 'Language test', icon: TranslateIcon },
}

function riskTone(level: RiskLevel): 'success' | 'brand' | 'warning' {
  if (level === 'LOW') {
    return 'success'
  }
  if (level === 'MEDIUM') {
    return 'brand'
  }
  return 'warning'
}

function severityTone(severity: RiskLevel): 'success' | 'brand' | 'warning' {
  return riskTone(severity)
}

function riskLabel(level: RiskLevel): string {
  if (level === 'LOW') {
    return 'Low risk'
  }
  if (level === 'MEDIUM') {
    return 'Medium risk'
  }
  return 'High risk'
}

function riskSummary(level: RiskLevel): string {
  if (level === 'LOW') {
    return 'Few or no risk factors were triggered. Keep the supporting evidence current.'
  }
  if (level === 'MEDIUM') {
    return 'Some risk factors need attention before the visa application.'
  }
  return 'Several significant risk factors were found. Address them before applying.'
}

function FactorRow({ factor }: { factor: RiskFactorRecord }) {
  const meta = FACTOR_META[factor.category] ?? {
    label: factor.category.replaceAll('_', ' '),
    icon: ShieldWarningIcon,
  }
  const Icon = meta.icon

  return (
    <li className="border-border/70 bg-sand-50/60 rounded-xl border p-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="flex items-start gap-3">
          <span className="bg-brand-50 text-brand-600 flex size-9 shrink-0 items-center justify-center rounded-lg">
            <Icon weight="duotone" className="size-5" aria-hidden />
          </span>
          <div>
            <p className="title-4">{meta.label}</p>
            <p className="body-5 text-muted-foreground mt-1">
              {factor.description}
            </p>
          </div>
        </div>
        <Badge tone={severityTone(factor.severity)} size="sm">
          {factor.severity}
        </Badge>
      </div>
    </li>
  )
}

function AssessmentView({
  assessment,
  running,
  runError,
}: {
  assessment: VisaRiskAssessment
  running: boolean
  runError: string | null
}) {
  return (
    <div className="space-y-4">
      {runError ? <Alert variant="destructive">{runError}</Alert> : null}

      <Card>
        <CardContent className="space-y-6">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div className="flex items-start gap-3">
              <span
                className={cn(
                  'flex size-10 shrink-0 items-center justify-center rounded-lg',
                  assessment.riskLevel === 'LOW'
                    ? 'bg-success-soft text-success'
                    : assessment.riskLevel === 'MEDIUM'
                      ? 'bg-brand-50 text-brand-600'
                      : 'bg-destructive/5 text-destructive',
                )}
              >
                <ShieldWarningIcon
                  weight="duotone"
                  className="size-6"
                  aria-hidden
                />
              </span>
              <div>
                <p className="caption-3 text-brand-600">Visa risk assessment</p>
                <h3 className="heading-5 mt-1">
                  {riskLabel(assessment.riskLevel)}
                </h3>
                <p className="caption-2 text-muted-foreground mt-1">
                  {riskSummary(assessment.riskLevel)}
                </p>
              </div>
            </div>
            <div className="flex flex-col items-end gap-2">
              <Badge tone={riskTone(assessment.riskLevel)} size="md">
                {assessment.riskScore}/100
              </Badge>
              <span className="caption-4 text-muted-foreground inline-flex items-center gap-1.5">
                {running ? (
                  <>
                    <ArrowClockwiseIcon
                      weight="bold"
                      className="text-brand-600 size-3.5 animate-spin"
                      aria-hidden
                    />
                    Updating score…
                  </>
                ) : (
                  <>
                    <CheckCircleIcon
                      weight="fill"
                      className="text-success size-3.5"
                      aria-hidden
                    />
                    Auto-updates on change
                  </>
                )}
              </span>
            </div>
          </div>

          <div>
            <div className="flex items-end justify-between gap-3">
              <div className="flex items-end gap-2">
                <p className="heading-2 tabular-nums">{assessment.riskScore}</p>
                <p className="body-2 text-muted-foreground pb-2">
                  out of 100
                </p>
              </div>
              <p className="caption-4 text-muted-foreground flex items-center gap-1.5">
                <ClockIcon className="size-4" aria-hidden />
                {formatDateTime(assessment.assessedAt)}
              </p>
            </div>
            <Progress
              value={assessment.riskScore}
              className="mt-3"
              aria-label="Visa risk score"
            />
          </div>
        </CardContent>
      </Card>

      <section aria-labelledby="risk-factors-heading" className="space-y-3">
        <div>
          <h2 id="risk-factors-heading" className="heading-6">
            Risk factors
          </h2>
          <p className="caption-2 text-muted-foreground">
            Each factor updates automatically whenever your profile, documents,
            tests, or funds change.
          </p>
        </div>

        {assessment.riskFactors.length === 0 ? (
          <Alert variant="success">
            No risk factors were triggered. Keep your documents, funds, language
            score and study plans up to date.
          </Alert>
        ) : (
          <ul className="space-y-3">
            {assessment.riskFactors.map((factor) => (
              <FactorRow
                key={`${factor.category}-${factor.description}`}
                factor={factor}
              />
            ))}
          </ul>
        )}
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
                The backend writes one action for each triggered factor.
              </CardDescription>
            </div>
          </div>
        </CardHeader>
        <CardContent className="space-y-5">
          <p className="body-5">{assessment.recommendations}</p>
          <div className="flex flex-wrap gap-2 border-t border-border/70 pt-5">
            <Button asChild variant="outline">
              <Link to="/financial-assessment">Review proof of funds</Link>
            </Button>
            <Button asChild variant="outline">
              <Link to="/documents">Review documents</Link>
            </Button>
            <Button asChild variant="outline">
              <Link to="/profile">Update profile</Link>
            </Button>
          </div>
        </CardContent>
      </Card>

      <p className="caption-4 text-muted-foreground">
        This is a rule-based screening based on the information saved in your
        profile and applications. It is not a prediction or a visa decision.
      </p>
    </div>
  )
}

export function VisaRiskPage() {
  const [applications, setApplications] = useState<ApplicationSummary[]>([])
  const [listLoading, setListLoading] = useState(true)
  const [listError, setListError] = useState<string | null>(null)
  const [listReload, setListReload] = useState(0)

  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [assessment, setAssessment] = useState<VisaRiskAssessment | null>(null)
  const [dataLoading, setDataLoading] = useState(false)
  const [dataError, setDataError] = useState<string | null>(null)
  const [dataReload, setDataReload] = useState(0)

  const [running, setRunning] = useState(false)
  const [runError, setRunError] = useState<string | null>(null)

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

  const recalculate = useCallback(
    async (applicationId: string, notify: boolean) => {
      setRunning(true)
      setRunError(null)
      try {
        const result = await runVisaRiskAssessment(applicationId)
        setAssessment(result)
        if (notify) {
          showToast({
            message: 'Visa risk score updated',
            detail: `Current score: ${result.riskScore}/100 (${riskLabel(result.riskLevel)})`,
            tone: 'info',
          })
        }
      } catch (error: unknown) {
        setRunError(
          getApiErrorMessage(
            error,
            'Unable to update the visa risk assessment. Please try again.',
          ),
        )
      } finally {
        setRunning(false)
      }
    },
    [],
  )

  useEffect(() => {
    if (!selectedId) {
      setAssessment(null)
      setDataLoading(false)
      setDataError(null)
      setRunError(null)
      return
    }

    let active = true
    setDataLoading(true)
    setDataError(null)
    setRunError(null)
    setAssessment(null)

    let dirtyAt = 0
    try {
      dirtyAt = Number(sessionStorage.getItem(VISA_RISK_DIRTY_KEY) ?? 0)
    } catch {
      dirtyAt = 0
    }

    getLatestVisaRisk(selectedId)
      .then((data) => {
        if (!active) {
          return
        }
        const assessedTime = new Date(data.assessedAt).getTime()
        if (Number.isFinite(dirtyAt) && dirtyAt > 0 && assessedTime < dirtyAt) {
          // Underlying profile/docs/funds changed since last assessment — refresh automatically.
          void recalculate(selectedId, true)
        } else {
          setAssessment(data)
        }
      })
      .catch((loadError: unknown) => {
        if (!active) {
          return
        }
        if (isNotFoundError(loadError)) {
          // No prior assessment exists — calculate immediately so no manual click is needed.
          void recalculate(selectedId, false)
        } else {
          setDataError(
            getApiErrorMessage(
              loadError,
              'Unable to load the visa risk assessment.',
            ),
          )
        }
      })
      .finally(() => {
        if (active) {
          setDataLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [selectedId, dataReload, recalculate])

  // Immediately refresh the score when any profile/doc/fund/application field changes.
  useEffect(() => {
    if (!selectedId) {
      return
    }
    function handleUpdate(event: Event) {
      const url = (event as CustomEvent<{ url?: string }>).detail?.url ?? ''
      if (url.includes('/visa-risk')) {
        return
      }
      if (
        url.includes('/applicants/me') ||
        url.includes('/documents') ||
        url.includes('/financial-plan') ||
        url.includes('/financial-assessment') ||
        url.includes('/applications')
      ) {
        void recalculate(selectedId!, true)
      }
    }

    window.addEventListener(DATA_UPDATED_EVENT, handleUpdate)
    return () => window.removeEventListener(DATA_UPDATED_EVENT, handleUpdate)
  }, [selectedId, recalculate])

  const selectedApplication =
    applications.find((application) => application.id === selectedId) ?? null

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[700px] space-y-2">
          <p className="caption-3 text-brand-600">Visa risk</p>
          <h1 className="heading-4 text-balance">
            Check the risk factors in each application
          </h1>
          <p className="body-3 text-muted-foreground">
            Your rule-based score updates automatically whenever your profile,
            documents, language or test scores, and proof of funds change.
          </p>
        </header>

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
            icon={<ShieldWarningIcon />}
            title="No applications yet"
            description="Visa risk is assessed for one application. Create an application from a university program first."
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
                        disabled={running}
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
                    {selectedApplication?.universityName ?? 'Visa risk'}
                  </h2>
                  <p className="caption-2 text-muted-foreground">
                    {selectedApplication?.programName}
                    {selectedApplication
                      ? ` · ${selectedApplication.targetIntake}`
                      : ''}
                  </p>
                </div>
              </div>

              {dataError ? (
                <div className="space-y-3">
                  <Alert variant="destructive">{dataError}</Alert>
                  <Button
                    variant="outline"
                    onClick={() => setDataReload((key) => key + 1)}
                  >
                    Try again
                  </Button>
                </div>
              ) : null}

              {!dataError && dataLoading ? (
                <div className="space-y-4">
                  <Skeleton className="h-56 rounded-xl" />
                  <Skeleton className="h-40 rounded-xl" />
                </div>
              ) : null}

              {!dataError && !dataLoading && !assessment ? (
                <div className="space-y-4">
                  {runError ? (
                    <Alert variant="destructive">{runError}</Alert>
                  ) : null}
                  <EmptyState
                    icon={<CheckCircleIcon />}
                    title="Calculating your visa risk…"
                    description="Your risk level is calculated automatically from your saved profile, documents, tests, and financial plan."
                  />
                  <Alert>
                    The result is a screening, not a visa decision. Each run is
                    saved so you can compare it after fixing an item.
                  </Alert>
                </div>
              ) : null}

              {!dataError && !dataLoading && assessment ? (
                <AssessmentView
                  assessment={assessment}
                  running={running}
                  runError={runError}
                />
              ) : null}
            </div>
          </div>
        ) : null}
      </section>
    </main>
  )
}
