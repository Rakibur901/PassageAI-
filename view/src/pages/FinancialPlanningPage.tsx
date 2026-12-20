import {
  CalculatorIcon,
  FloppyDiskIcon,
  ReceiptIcon,
} from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'

import { listApplications } from '@/api/applications'
import { getApiErrorMessage, getApiFieldErrors } from '@/api/errors'
import { getFinancialPlan, saveFinancialPlan } from '@/api/financial'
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
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { formatDateTime, formatMoneyPrecise } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { ApplicationSummary } from '@/types/application'
import type {
  FinancialPlan,
  SaveFinancialPlanInput,
} from '@/types/financial'

const APPLICATION_PAGE_SIZE = 20
const PLAN_CURRENCIES = [
  'USD',
  'GBP',
  'EUR',
  'CAD',
  'AUD',
  'SGD',
  'NZD',
  'JPY',
]

type AmountField =
  | 'tuitionPerYear'
  | 'accommodation'
  | 'transportation'
  | 'livingCost'
  | 'insurance'
  | 'visaFees'
  | 'otherCosts'
  | 'availableFunds'
  | 'scholarshipAmount'

interface PlanFormState extends Record<AmountField, string> {
  currency: string
  durationYears: string
}

const COST_LINES: ReadonlyArray<{
  key: AmountField
  label: string
  placeholder: string
}> = [
  { key: 'accommodation', label: 'Accommodation', placeholder: '0' },
  { key: 'transportation', label: 'Transportation', placeholder: '0' },
  { key: 'livingCost', label: 'Living costs', placeholder: '0' },
  { key: 'insurance', label: 'Insurance', placeholder: '0' },
  { key: 'visaFees', label: 'Visa fees', placeholder: '0' },
  { key: 'otherCosts', label: 'Other costs', placeholder: '0' },
]

function formFromPlan(plan: FinancialPlan): PlanFormState {
  return {
    currency: plan.currency,
    durationYears: String(plan.durationYears),
    tuitionPerYear: String(plan.tuitionPerYear),
    accommodation: String(plan.accommodation),
    transportation: String(plan.transportation),
    livingCost: String(plan.livingCost),
    insurance: String(plan.insurance),
    visaFees: String(plan.visaFees),
    otherCosts: String(plan.otherCosts),
    availableFunds: String(plan.availableFunds),
    scholarshipAmount: String(plan.scholarshipAmount),
  }
}

function isDirty(form: PlanFormState, plan: FinancialPlan): boolean {
  const saved = formFromPlan(plan)
  return (Object.keys(saved) as Array<keyof PlanFormState>).some(
    (key) => saved[key] !== form[key],
  )
}

export function FinancialPlanningPage() {
  const [applications, setApplications] = useState<ApplicationSummary[]>([])
  const [listLoading, setListLoading] = useState(true)
  const [listError, setListError] = useState<string | null>(null)
  const [listReload, setListReload] = useState(0)

  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [plan, setPlan] = useState<FinancialPlan | null>(null)
  const [form, setForm] = useState<PlanFormState | null>(null)
  const [planLoading, setPlanLoading] = useState(false)
  const [planError, setPlanError] = useState<string | null>(null)
  const [planReload, setPlanReload] = useState(0)

  const [submitting, setSubmitting] = useState(false)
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
      setForm(null)
      return
    }

    let active = true
    setPlanLoading(true)
    setPlanError(null)
    setFormError(null)
    setFieldErrors({})
    setConfirmation(null)

    getFinancialPlan(selectedId)
      .then((loaded) => {
        if (active) {
          setPlan(loaded)
          setForm(formFromPlan(loaded))
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setPlanError(
            getApiErrorMessage(
              loadError,
              'Unable to load this financial plan.',
            ),
          )
        }
      })
      .finally(() => {
        if (active) {
          setPlanLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [selectedId, planReload])

  const selectedApplication =
    applications.find((application) => application.id === selectedId) ?? null
  const dirty = plan && form ? isDirty(form, plan) : false

  function updateField(key: keyof PlanFormState, value: string) {
    setForm((current) => (current ? { ...current, [key]: value } : current))
    setFieldErrors((current) => {
      if (!(key in current)) {
        return current
      }
      const next = { ...current }
      delete next[key]
      return next
    })
    setFormError(null)
    setConfirmation(null)
  }

  function resetForm() {
    if (!plan) {
      return
    }
    setForm(formFromPlan(plan))
    setFieldErrors({})
    setFormError(null)
    setConfirmation(null)
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!selectedId || !form) {
      return
    }

    setFormError(null)
    setConfirmation(null)
    const nextErrors: Record<string, string> = {}

    const currency = form.currency.trim().toUpperCase()
    if (!/^[A-Z]{3}$/.test(currency)) {
      nextErrors.currency = 'Choose a 3-letter currency code.'
    }

    const durationYears = Number(form.durationYears.trim())
    if (
      form.durationYears.trim() === '' ||
      !Number.isInteger(durationYears) ||
      durationYears < 1 ||
      durationYears > 20
    ) {
      nextErrors.durationYears =
        'Enter a whole number of years between 1 and 20.'
    }

    function parseAmount(
      key: AmountField,
      label: string,
      required = false,
    ): number {
      const raw = form?.[key].trim() ?? ''
      if (raw === '') {
        if (required) {
          nextErrors[key] = `${label} is required.`
        }
        return 0
      }
      const value = Number(raw)
      if (!Number.isFinite(value) || value < 0) {
        nextErrors[key] = `${label} must be 0 or more.`
        return 0
      }
      return value
    }

    const tuitionPerYear = parseAmount(
      'tuitionPerYear',
      'Tuition per year',
      true,
    )
    const accommodation = parseAmount('accommodation', 'Accommodation')
    const transportation = parseAmount('transportation', 'Transportation')
    const livingCost = parseAmount('livingCost', 'Living costs')
    const insurance = parseAmount('insurance', 'Insurance')
    const visaFees = parseAmount('visaFees', 'Visa fees')
    const otherCosts = parseAmount('otherCosts', 'Other costs')
    const availableFunds = parseAmount('availableFunds', 'Available funds')
    const scholarshipAmount = parseAmount(
      'scholarshipAmount',
      'Scholarship amount',
    )

    if (Object.keys(nextErrors).length > 0) {
      setFieldErrors(nextErrors)
      setFormError('Check the highlighted fields and try again.')
      return
    }

    const input: SaveFinancialPlanInput = {
      currency,
      durationYears,
      tuitionPerYear,
      accommodation,
      transportation,
      livingCost,
      insurance,
      visaFees,
      otherCosts,
      availableFunds,
      scholarshipAmount,
    }

    setFieldErrors({})
    setSubmitting(true)
    try {
      const updated = await saveFinancialPlan(selectedId, input)
      setPlan(updated)
      setForm(formFromPlan(updated))
      setConfirmation('Financial plan saved. The total was recalculated.')
    } catch (failure: unknown) {
      setFieldErrors(getApiFieldErrors(failure))
      setFormError(
        getApiErrorMessage(failure, 'Unable to save the financial plan.'),
      )
    } finally {
      setSubmitting(false)
    }
  }

  const currencyOptions =
    form && !PLAN_CURRENCIES.includes(form.currency)
      ? [form.currency, ...PLAN_CURRENCIES]
      : PLAN_CURRENCIES

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Financial planning</p>
          <h1 className="heading-4 text-balance">
            Estimate the cost of each application
          </h1>
          <p className="body-3 text-muted-foreground">
            Plan tuition, accommodation, travel and day-to-day costs for one
            application. The backend calculates the total from your saved cost
            lines.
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
            icon={<CalculatorIcon />}
            title="No applications yet"
            description="A cost plan belongs to one application. Create one on the Timeline page first."
            action={
              <Button asChild variant="outline">
                <Link to="/timeline">Open timeline</Link>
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
                  {selectedApplication?.universityName ?? 'Financial plan'}
                </h2>
                <p className="caption-2 text-muted-foreground">
                  {selectedApplication?.programName}
                  {selectedApplication
                    ? ` · ${selectedApplication.targetIntake}`
                    : ''}
                </p>
              </div>

              {planError ? (
                <div className="space-y-3">
                  <Alert variant="destructive">{planError}</Alert>
                  <Button
                    variant="outline"
                    onClick={() => setPlanReload((key) => key + 1)}
                  >
                    Try again
                  </Button>
                </div>
              ) : null}

              {!planError && planLoading ? (
                <div className="space-y-4">
                  <Skeleton className="h-32 rounded-xl" />
                  <Skeleton className="h-96 rounded-xl" />
                </div>
              ) : null}

              {!planError && !planLoading && plan && form ? (
                <>
                  <Card>
                    <CardContent className="flex flex-wrap items-start justify-between gap-4">
                      <div className="flex items-start gap-3">
                        <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
                          <ReceiptIcon
                            weight="duotone"
                            className="size-6"
                            aria-hidden
                          />
                        </span>
                        <div>
                          <p className="caption-3 text-brand-600">
                            Total estimated cost
                          </p>
                          <p className="heading-5 mt-1 tabular-nums">
                            {formatMoneyPrecise(
                              plan.totalEstimatedCost,
                              plan.currency,
                            )}
                          </p>
                          <p className="caption-2 text-muted-foreground mt-1">
                            {plan.saved
                              ? dirty
                                ? 'Save your changes to update the total.'
                                : 'Calculated by the backend from your saved plan.'
                              : 'Draft prefilled from the programme. Save it to keep this plan.'}
                          </p>
                        </div>
                      </div>
                      <div className="text-right">
                        <Badge
                          tone={
                            plan.saved && !dirty ? 'success' : 'neutral'
                          }
                        >
                          {plan.saved
                            ? dirty
                              ? 'Unsaved changes'
                              : 'Saved'
                            : 'Draft'}
                        </Badge>
                        {plan.updatedAt ? (
                          <p className="caption-4 text-muted-foreground mt-2">
                            Saved {formatDateTime(plan.updatedAt)}
                          </p>
                        ) : null}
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
                          <CalculatorIcon
                            weight="duotone"
                            className="size-6"
                            aria-hidden
                          />
                        </span>
                        <div className="space-y-1">
                          <CardTitle>Cost lines</CardTitle>
                          <CardDescription>
                            Tuition is per year; the other lines cover the whole
                            plan. Amounts are in one currency.
                          </CardDescription>
                        </div>
                      </div>
                    </CardHeader>

                    <CardContent>
                      <form
                        className="space-y-6"
                        onSubmit={handleSubmit}
                        noValidate
                      >
                        <div className="grid gap-5 sm:grid-cols-3">
                          <FormField
                            id="plan-currency"
                            label="Currency"
                            error={fieldErrors.currency}
                          >
                            <Select
                              id="plan-currency"
                              value={form.currency}
                              aria-invalid={Boolean(fieldErrors.currency)}
                              onChange={(event) =>
                                updateField('currency', event.target.value)
                              }
                            >
                              {currencyOptions.map((currency) => (
                                <option key={currency} value={currency}>
                                  {currency}
                                </option>
                              ))}
                            </Select>
                          </FormField>

                          <FormField
                            id="plan-duration"
                            label="Duration (years)"
                            error={fieldErrors.durationYears}
                          >
                            <Input
                              id="plan-duration"
                              type="number"
                              min={1}
                              max={20}
                              step={1}
                              inputMode="numeric"
                              value={form.durationYears}
                              aria-invalid={Boolean(
                                fieldErrors.durationYears,
                              )}
                              onChange={(event) =>
                                updateField(
                                  'durationYears',
                                  event.target.value,
                                )
                              }
                            />
                          </FormField>

                          <FormField
                            id="plan-tuition"
                            label="Tuition per year"
                            error={fieldErrors.tuitionPerYear}
                          >
                            <Input
                              id="plan-tuition"
                              type="number"
                              min={0}
                              step="0.01"
                              inputMode="decimal"
                              value={form.tuitionPerYear}
                              aria-invalid={Boolean(
                                fieldErrors.tuitionPerYear,
                              )}
                              onChange={(event) =>
                                updateField(
                                  'tuitionPerYear',
                                  event.target.value,
                                )
                              }
                            />
                          </FormField>
                        </div>

                        <div className="space-y-4 border-t border-border/70 pt-6">
                          <div>
                            <p className="title-3">Other cost lines</p>
                            <p className="caption-2 text-muted-foreground">
                              Whole-plan estimates. Leave a line at 0 if it does
                              not apply.
                            </p>
                          </div>
                          <div className="grid gap-5 sm:grid-cols-2">
                            {COST_LINES.map((line) => (
                              <FormField
                                key={line.key}
                                id={`plan-${line.key}`}
                                label={line.label}
                                error={fieldErrors[line.key]}
                              >
                                <Input
                                  id={`plan-${line.key}`}
                                  type="number"
                                  min={0}
                                  step="0.01"
                                  inputMode="decimal"
                                  placeholder={line.placeholder}
                                  value={form[line.key]}
                                  aria-invalid={Boolean(
                                    fieldErrors[line.key],
                                  )}
                                  onChange={(event) =>
                                    updateField(line.key, event.target.value)
                                  }
                                />
                              </FormField>
                            ))}
                          </div>
                        </div>

                        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border/70 pt-6">
                          <p className="caption-2 text-muted-foreground max-w-md">
                            Totals are calculated by the backend when you save.
                          </p>
                          <div className="flex items-center gap-2">
                            <Button
                              type="button"
                              variant="ghost"
                              disabled={!dirty || submitting}
                              onClick={resetForm}
                            >
                              Reset
                            </Button>
                            <Button
                              type="submit"
                              disabled={
                                submitting || (plan.saved && !dirty)
                              }
                            >
                              <FloppyDiskIcon
                                className="size-4"
                                aria-hidden
                              />
                              {submitting ? 'Saving…' : 'Save plan'}
                            </Button>
                          </div>
                        </div>
                      </form>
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
