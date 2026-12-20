import {
  CheckCircleIcon,
  CurrencyCircleDollarIcon,
  FloppyDiskIcon,
  PiggyBankIcon,
  ReceiptIcon,
  WarningCircleIcon,
} from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'

import { listApplications } from '@/api/applications'
import { getApiErrorMessage, getApiFieldErrors } from '@/api/errors'
import {
  getFinancialPlan,
  getProofOfFundsAssessment,
  saveFinancialPlan,
} from '@/api/financial'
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
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { formatMoneyPrecise } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { ApplicationSummary } from '@/types/application'
import type {
  FinancialPlan,
  ProofOfFundsAssessment,
  SaveFinancialPlanInput,
} from '@/types/financial'

const APPLICATION_PAGE_SIZE = 20

interface MetricProps {
  label: string
  value: string
  hint: string
  tone?: 'default' | 'success' | 'warning'
}

function Metric({ label, value, hint, tone = 'default' }: MetricProps) {
  return (
    <div
      className={cn(
        'rounded-lg border p-4',
        tone === 'success'
          ? 'border-success/30 bg-success-soft/60'
          : tone === 'warning'
            ? 'border-destructive/30 bg-destructive/5'
            : 'border-border/70 bg-sand-50/60',
      )}
    >
      <p className="caption-3 text-muted-foreground">{label}</p>
      <p className="title-2 mt-1 tabular-nums">{value}</p>
      <p className="caption-4 text-muted-foreground mt-1">{hint}</p>
    </div>
  )
}

export function FinancialAssessmentPage() {
  const [applications, setApplications] = useState<ApplicationSummary[]>([])
  const [listLoading, setListLoading] = useState(true)
  const [listError, setListError] = useState<string | null>(null)
  const [listReload, setListReload] = useState(0)

  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [plan, setPlan] = useState<FinancialPlan | null>(null)
  const [assessment, setAssessment] = useState<ProofOfFundsAssessment | null>(
    null,
  )
  const [dataLoading, setDataLoading] = useState(false)
  const [dataError, setDataError] = useState<string | null>(null)
  const [dataReload, setDataReload] = useState(0)

  const [availableFundsInput, setAvailableFundsInput] = useState('')
  const [scholarshipInput, setScholarshipInput] = useState('')
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [confirmation, setConfirmation] = useState<string | null>(null)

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
      setPlan(null)
      setAssessment(null)
      return
    }

    let active = true
    setDataLoading(true)
    setDataError(null)
    setFormError(null)
    setFieldErrors({})
    setConfirmation(null)

    Promise.all([
      getFinancialPlan(selectedId),
      getProofOfFundsAssessment(selectedId),
    ])
      .then(([loadedPlan, loadedAssessment]) => {
        if (!active) {
          return
        }
        setPlan(loadedPlan)
        setAssessment(loadedAssessment)
        setAvailableFundsInput(String(loadedPlan.availableFunds))
        setScholarshipInput(String(loadedPlan.scholarshipAmount))
      })
      .catch((loadError: unknown) => {
        if (active) {
          setDataError(
            getApiErrorMessage(
              loadError,
              'Unable to load this proof of funds assessment.',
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
  }, [selectedId, dataReload])

  const selectedApplication =
    applications.find((application) => application.id === selectedId) ?? null
  const fundingDirty =
    plan !== null &&
    (availableFundsInput !== String(plan.availableFunds) ||
      scholarshipInput !== String(plan.scholarshipAmount))

  function updateFunding(field: 'availableFunds' | 'scholarshipAmount', value: string) {
    if (field === 'availableFunds') {
      setAvailableFundsInput(value)
    } else {
      setScholarshipInput(value)
    }
    setFieldErrors((current) => {
      if (!(field in current)) {
        return current
      }
      const next = { ...current }
      delete next[field]
      return next
    })
    setFormError(null)
    setConfirmation(null)
  }

  function resetFunding() {
    if (!plan) {
      return
    }
    setAvailableFundsInput(String(plan.availableFunds))
    setScholarshipInput(String(plan.scholarshipAmount))
    setFieldErrors({})
    setFormError(null)
    setConfirmation(null)
  }

  async function handleFundingSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!selectedId || !plan) {
      return
    }

    setFormError(null)
    setConfirmation(null)
    const nextErrors: Record<string, string> = {}

    function parseFunding(
      key: 'availableFunds' | 'scholarshipAmount',
      label: string,
      raw: string,
    ): number {
      const trimmed = raw.trim()
      if (trimmed === '') {
        return 0
      }
      const value = Number(trimmed)
      if (!Number.isFinite(value) || value < 0) {
        nextErrors[key] = `${label} must be 0 or more.`
        return 0
      }
      return value
    }

    const availableFunds = parseFunding(
      'availableFunds',
      'Available funds',
      availableFundsInput,
    )
    const scholarshipAmount = parseFunding(
      'scholarshipAmount',
      'Scholarship amount',
      scholarshipInput,
    )

    if (Object.keys(nextErrors).length > 0) {
      setFieldErrors(nextErrors)
      setFormError('Check the highlighted fields and try again.')
      return
    }

    const input: SaveFinancialPlanInput = {
      currency: plan.currency,
      durationYears: plan.durationYears,
      tuitionPerYear: plan.tuitionPerYear,
      accommodation: plan.accommodation,
      transportation: plan.transportation,
      livingCost: plan.livingCost,
      insurance: plan.insurance,
      visaFees: plan.visaFees,
      otherCosts: plan.otherCosts,
      availableFunds,
      scholarshipAmount,
    }

    setFieldErrors({})
    setSaving(true)
    try {
      let updatedPlan: FinancialPlan
      try {
        updatedPlan = await saveFinancialPlan(selectedId, input)
      } catch (saveError: unknown) {
        setFieldErrors(getApiFieldErrors(saveError))
        setFormError(
          getApiErrorMessage(saveError, 'Unable to save your funding.'),
        )
        return
      }

      setPlan(updatedPlan)
      setAvailableFundsInput(String(updatedPlan.availableFunds))
      setScholarshipInput(String(updatedPlan.scholarshipAmount))

      try {
        const updatedAssessment = await getProofOfFundsAssessment(selectedId)
        setAssessment(updatedAssessment)
        setConfirmation('Funding updated. The assessment was recalculated.')
      } catch (refreshError: unknown) {
        setFormError(
          getApiErrorMessage(
            refreshError,
            'Funding was saved, but the assessment could not be refreshed. Use Try again.',
          ),
        )
      }
    } finally {
      setSaving(false)
    }
  }

  const visaMinimumSummary =
    assessment?.visaMinimumTotal !== null &&
    assessment?.visaMinimumTotal !== undefined
      ? formatMoneyPrecise(
          assessment.visaMinimumTotal,
          assessment.visaCurrency ?? assessment.currency,
        )
      : 'Not on file'

  const visaMinimumHint =
    assessment?.visaMinimumPerYear !== null &&
    assessment?.visaMinimumPerYear !== undefined
      ? `${formatMoneyPrecise(
          assessment.visaMinimumPerYear,
          assessment.visaCurrency ?? assessment.currency,
        )} per year`
      : assessment?.visaRequirementFound
        ? 'Requirement has no minimum amount'
        : 'No destination requirement found'

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[700px] space-y-2">
          <p className="caption-3 text-brand-600">Proof of funds</p>
          <h1 className="heading-4 text-balance">
            Check whether your funds cover each application
          </h1>
          <p className="body-3 text-muted-foreground">
            Enter your available funds and scholarship amount, then compare them
            with the planned cost and the destination visa minimum. The backend
            calculates the gap and the verdict.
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
            icon={<PiggyBankIcon />}
            title="No applications yet"
            description="Proof of funds is assessed for one application. Create an application from a university program first."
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
                        onClick={() => {
                          setSelectedId(application.id)
                          setConfirmation(null)
                          setFormError(null)
                          setFieldErrors({})
                        }}
                        className={cn(
                          'w-full rounded-xl border p-4 text-left transition-colors duration-300 ease-brand outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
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
              <div>
                <h2 className="title-1">
                  {selectedApplication?.universityName ?? 'Proof of funds'}
                </h2>
                <p className="caption-2 text-muted-foreground">
                  {selectedApplication?.programName}
                  {selectedApplication
                    ? ` · ${selectedApplication.targetIntake}`
                    : ''}
                </p>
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
                  <Skeleton className="h-48 rounded-xl" />
                  <Skeleton className="h-64 rounded-xl" />
                </div>
              ) : null}

              {!dataError && !dataLoading && plan && assessment ? (
                <>
                  {!assessment.planSaved ? (
                    <Alert>
                      This assessment uses a draft plan prefilled from the
                      program. Saving your funding below creates the plan.
                    </Alert>
                  ) : null}

                  <Card>
                    <CardContent className="space-y-6">
                      <div className="flex flex-wrap items-start justify-between gap-4">
                        <div className="flex items-start gap-3">
                          <span
                            className={cn(
                              'flex size-10 shrink-0 items-center justify-center rounded-lg',
                              assessment.passed
                                ? 'bg-success-soft text-success'
                                : 'bg-destructive/5 text-destructive',
                            )}
                          >
                            {assessment.passed ? (
                              <CheckCircleIcon
                                weight="duotone"
                                className="size-6"
                                aria-hidden
                              />
                            ) : (
                              <WarningCircleIcon
                                weight="duotone"
                                className="size-6"
                                aria-hidden
                              />
                            )}
                          </span>
                          <div>
                            <p className="caption-3 text-brand-600">
                              Proof of funds verdict
                            </p>
                            <h3 className="heading-5 mt-1">
                              {assessment.passed
                                ? 'Your funds cover this application'
                                : 'Your funding is not enough yet'}
                            </h3>
                            <p className="caption-2 text-muted-foreground mt-1">
                              {assessment.summary}
                            </p>
                          </div>
                        </div>
                        <div className="text-right">
                          <Badge
                            tone={assessment.passed ? 'success' : 'warning'}
                            size="md"
                          >
                            {assessment.passed ? 'Passed' : 'Failed'}
                          </Badge>
                          <p className="caption-4 text-muted-foreground mt-2">
                            {assessment.planSaved ? 'Saved plan' : 'Draft plan'}
                          </p>
                        </div>
                      </div>

                      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                        <Metric
                          label="Total estimated cost"
                          value={formatMoneyPrecise(
                            assessment.totalEstimatedCost,
                            assessment.currency,
                          )}
                          hint={`${assessment.durationYears} ${
                            assessment.durationYears === 1
                              ? 'year'
                              : 'years'
                          } plan`}
                        />
                        <Metric
                          label="Total funding"
                          value={formatMoneyPrecise(
                            assessment.totalFunding,
                            assessment.currency,
                          )}
                          hint="Available funds + scholarships"
                        />
                        <Metric
                          label="Plan funding gap"
                          value={
                            assessment.fundingGap > 0
                              ? formatMoneyPrecise(
                                  assessment.fundingGap,
                                  assessment.currency,
                                )
                              : 'Covered'
                          }
                          hint="Against your estimated cost"
                          tone={
                            assessment.fundingGap > 0 ? 'warning' : 'success'
                          }
                        />
                        <Metric
                          label="Visa minimum"
                          value={visaMinimumSummary}
                          hint={visaMinimumHint}
                          tone={
                            assessment.meetsVisaMinimum === false
                              ? 'warning'
                              : assessment.meetsVisaMinimum === true
                                ? 'success'
                                : 'default'
                          }
                        />
                      </div>
                    </CardContent>
                  </Card>

                  {confirmation ? (
                    <Alert variant="success">{confirmation}</Alert>
                  ) : null}
                  {formError ? (
                    <Alert variant="destructive">{formError}</Alert>
                  ) : null}

                  <Card>
                    <CardHeader className="gap-3">
                      <div className="flex items-start gap-3">
                        <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
                          <PiggyBankIcon
                            weight="duotone"
                            className="size-6"
                            aria-hidden
                          />
                        </span>
                        <div className="space-y-1">
                          <CardTitle>Available funds and scholarships</CardTitle>
                          <CardDescription>
                            Enter the money you can evidence for this
                            application. Saving updates the plan and reruns the
                            assessment.
                          </CardDescription>
                        </div>
                      </div>
                    </CardHeader>

                    <CardContent>
                      <form
                        className="space-y-6"
                        onSubmit={handleFundingSubmit}
                        noValidate
                      >
                        <div className="grid gap-5 sm:grid-cols-2">
                          <FormField
                            id="assessment-available-funds"
                            label={`Available funds (${plan.currency})`}
                            error={fieldErrors.availableFunds}
                          >
                            <Input
                              id="assessment-available-funds"
                              type="number"
                              min={0}
                              step="0.01"
                              inputMode="decimal"
                              placeholder="0"
                              value={availableFundsInput}
                              aria-invalid={Boolean(
                                fieldErrors.availableFunds,
                              )}
                              onChange={(event) =>
                                updateFunding(
                                  'availableFunds',
                                  event.target.value,
                                )
                              }
                            />
                          </FormField>

                          <FormField
                            id="assessment-scholarship"
                            label={`Scholarship amount (${plan.currency})`}
                            error={fieldErrors.scholarshipAmount}
                          >
                            <Input
                              id="assessment-scholarship"
                              type="number"
                              min={0}
                              step="0.01"
                              inputMode="decimal"
                              placeholder="0"
                              value={scholarshipInput}
                              aria-invalid={Boolean(
                                fieldErrors.scholarshipAmount,
                              )}
                              onChange={(event) =>
                                updateFunding(
                                  'scholarshipAmount',
                                  event.target.value,
                                )
                              }
                            />
                          </FormField>
                        </div>

                        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border/70 pt-6">
                          <p className="caption-2 text-muted-foreground max-w-md">
                            Need to change cost lines, currency or duration?{' '}
                            <Link
                              to="/financial-plan"
                              className="text-brand-600 hover:text-brand-700 rounded-lg transition-colors duration-300 ease-brand"
                            >
                              Edit the financial plan
                            </Link>
                            .
                          </p>
                          <div className="flex items-center gap-2">
                            <Button
                              type="button"
                              variant="ghost"
                              disabled={!fundingDirty || saving}
                              onClick={resetFunding}
                            >
                              Reset
                            </Button>
                            <Button
                              type="submit"
                              disabled={saving || !fundingDirty}
                            >
                              <FloppyDiskIcon
                                className="size-4"
                                aria-hidden
                              />
                              {saving ? 'Saving…' : 'Save and assess'}
                            </Button>
                          </div>
                        </div>
                      </form>
                    </CardContent>
                  </Card>

                  <Card>
                    <CardHeader className="gap-3">
                      <div className="flex items-start gap-3">
                        <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
                          <ReceiptIcon
                            weight="duotone"
                            className="size-6"
                            aria-hidden
                          />
                        </span>
                        <div className="space-y-1">
                          <CardTitle>How this was assessed</CardTitle>
                          <CardDescription>
                            The figures the backend compared for this
                            application.
                          </CardDescription>
                        </div>
                      </div>
                    </CardHeader>
                    <CardContent>
                      <dl className="grid gap-4 sm:grid-cols-2">
                        <div>
                          <dt className="caption-3 text-muted-foreground">
                            Available funds
                          </dt>
                          <dd className="body-5 mt-1 tabular-nums">
                            {formatMoneyPrecise(
                              assessment.availableFunds,
                              assessment.currency,
                            )}
                          </dd>
                        </div>
                        <div>
                          <dt className="caption-3 text-muted-foreground">
                            Scholarship amount
                          </dt>
                          <dd className="body-5 mt-1 tabular-nums">
                            {formatMoneyPrecise(
                              assessment.scholarshipAmount,
                              assessment.currency,
                            )}
                          </dd>
                        </div>
                        <div>
                          <dt className="caption-3 text-muted-foreground">
                            Destination
                          </dt>
                          <dd className="body-5 mt-1">
                            {assessment.country ?? 'Not specified'}
                          </dd>
                        </div>
                        <div>
                          <dt className="caption-3 text-muted-foreground">
                            Visa requirement
                          </dt>
                          <dd className="body-5 mt-1">
                            {assessment.visaRequirementFound
                              ? (assessment.visaType ?? 'On file')
                              : 'Not on file'}
                          </dd>
                        </div>
                        <div>
                          <dt className="caption-3 text-muted-foreground">
                            Visa minimum per year
                          </dt>
                          <dd className="body-5 mt-1 tabular-nums">
                            {assessment.visaMinimumPerYear !== null
                              ? formatMoneyPrecise(
                                  assessment.visaMinimumPerYear,
                                  assessment.visaCurrency ??
                                    assessment.currency,
                                )
                              : 'Not on file'}
                          </dd>
                        </div>
                        <div>
                          <dt className="caption-3 text-muted-foreground">
                            Visa minimum for the plan
                          </dt>
                          <dd className="body-5 mt-1 tabular-nums">
                            {visaMinimumSummary}
                          </dd>
                        </div>
                        <div>
                          <dt className="caption-3 text-muted-foreground">
                            Visa minimum check
                          </dt>
                          <dd className="body-5 mt-1">
                            {assessment.meetsVisaMinimum === true
                              ? 'Met'
                              : assessment.meetsVisaMinimum === false
                                ? 'Not met'
                                : 'Not on file'}
                          </dd>
                        </div>
                        <div>
                          <dt className="caption-3 text-muted-foreground">
                            Visa shortfall
                          </dt>
                          <dd className="body-5 mt-1 tabular-nums">
                            {assessment.visaFundingGap !== null
                              ? formatMoneyPrecise(
                                  assessment.visaFundingGap,
                                  assessment.visaCurrency ??
                                    assessment.currency,
                                )
                              : assessment.meetsVisaMinimum === false &&
                                  assessment.visaMinimumTotal !== null
                                ? 'Not comparable'
                                : 'Not applicable'}
                          </dd>
                        </div>
                      </dl>
                      <div className="mt-6 flex items-center gap-2 border-t border-border/70 pt-4">
                        <CurrencyCircleDollarIcon
                          weight="duotone"
                          className="text-brand-600 size-5 shrink-0"
                          aria-hidden
                        />
                        <p className="caption-2 text-muted-foreground">
                          Amounts stay in the plan currency. A visa minimum in a
                          different currency is reported as not comparable
                          rather than converted.
                        </p>
                      </div>
                    </CardContent>
                  </Card>
                </>
              ) : null}
            </div>
          </div>
        ) : null}
      </section>
    </main>
  )
}
