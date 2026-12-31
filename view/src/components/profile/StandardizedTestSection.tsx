import {
  CircleNotchIcon,
  ExamIcon,
  PencilSimpleIcon,
  PlusIcon,
  TrashIcon,
} from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'

import {
  addStandardizedTest,
  deleteStandardizedTest,
  updateStandardizedTest,
} from '@/api/applicants'
import { getApiErrorMessage } from '@/api/errors'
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
import { emptyToNull } from '@/lib/form'
import { formatMonthYear } from '@/lib/format'
import {
  STANDARDIZED_TEST_OPTIONS,
  standardizedTestLabel,
} from '@/lib/profile-options'
import type {
  ApplicantProfile,
  StandardizedTest,
  StandardizedTestPayload,
  StandardizedTestType,
} from '@/types/applicant'

interface StandardizedTestSectionProps {
  profile: ApplicantProfile
  onChanged: (profile: ApplicantProfile) => void
  onReload: () => Promise<void>
}

interface StandardizedTestFormValues {
  testType: StandardizedTestType | ''
  totalScore: string
  verbalScore: string
  quantScore: string
  writingScore: string
  testDate: string
  expiryDate: string
}

const EMPTY_FORM: StandardizedTestFormValues = {
  testType: '',
  totalScore: '',
  verbalScore: '',
  quantScore: '',
  writingScore: '',
  testDate: '',
  expiryDate: '',
}

function parseOptionalScore(raw: string): number | null {
  const trimmed = raw.trim()
  if (trimmed === '') {
    return null
  }
  const value = Number(trimmed)
  return Number.isFinite(value) ? value : Number.NaN
}

function formatSubscores(test: StandardizedTest): string | null {
  const parts: string[] = []
  if (test.testType === 'SAT') {
    if (test.verbalScore != null) parts.push(`R&W ${test.verbalScore}`)
    if (test.quantScore != null) parts.push(`Math ${test.quantScore}`)
  } else if (test.testType === 'GRE') {
    if (test.verbalScore != null) parts.push(`V ${test.verbalScore}`)
    if (test.quantScore != null) parts.push(`Q ${test.quantScore}`)
    if (test.writingScore != null) parts.push(`AW ${test.writingScore}`)
  }
  return parts.length > 0 ? parts.join(' · ') : null
}

function toFormValues(test: StandardizedTest): StandardizedTestFormValues {
  return {
    testType: test.testType,
    totalScore: String(test.totalScore),
    verbalScore: test.verbalScore != null ? String(test.verbalScore) : '',
    quantScore: test.quantScore != null ? String(test.quantScore) : '',
    writingScore: test.writingScore != null ? String(test.writingScore) : '',
    testDate: test.testDate,
    expiryDate: test.expiryDate ?? '',
  }
}

export function StandardizedTestSection({
  profile,
  onChanged,
  onReload,
}: StandardizedTestSectionProps) {
  const tests = profile.standardizedTests ?? []
  const [form, setForm] = useState<{
    id: string | null
    values: StandardizedTestFormValues
  } | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [isSaving, setIsSaving] = useState(false)
  const [deletingId, setDeletingId] = useState<string | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)

  function updateValue<K extends keyof StandardizedTestFormValues>(
    field: K,
    value: StandardizedTestFormValues[K],
  ) {
    setForm((current) => {
      if (!current) {
        return current
      }
      const nextValues = { ...current.values, [field]: value }
      // Auto-sync total score for SAT/GRE when both section scores are typed.
      if (
        (field === 'verbalScore' || field === 'quantScore') &&
        (nextValues.testType === 'SAT' || nextValues.testType === 'GRE')
      ) {
        const v = parseOptionalScore(nextValues.verbalScore)
        const q = parseOptionalScore(nextValues.quantScore)
        if (v !== null && q !== null && !Number.isNaN(v) && !Number.isNaN(q)) {
          nextValues.totalScore = String(v + q)
        }
      }
      return { ...current, values: nextValues }
    })
  }

  function startCreate() {
    setError(null)
    setDeletingId(null)
    setForm({ id: null, values: EMPTY_FORM })
  }

  function startEdit(test: StandardizedTest) {
    setError(null)
    setDeletingId(null)
    setForm({ id: test.id, values: toFormValues(test) })
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!form) {
      return
    }
    setError(null)

    const { values } = form
    if (values.testType === '') {
      setError('Please select a test type.')
      return
    }
    if (!values.testDate) {
      setError('Test date is required.')
      return
    }

    const totalScore = Number(values.totalScore)
    if (values.totalScore.trim() === '' || !Number.isFinite(totalScore)) {
      setError('Total score must be a number.')
      return
    }

    const verbalScore = parseOptionalScore(values.verbalScore)
    const quantScore = parseOptionalScore(values.quantScore)
    const writingScore = parseOptionalScore(values.writingScore)
    if (
      Number.isNaN(verbalScore) ||
      Number.isNaN(quantScore) ||
      Number.isNaN(writingScore)
    ) {
      setError('Section scores must be valid numbers.')
      return
    }

    if (values.expiryDate && values.expiryDate <= values.testDate) {
      setError('Expiry date must be after the test date.')
      return
    }

    const payload: StandardizedTestPayload = {
      testType: values.testType,
      totalScore,
      verbalScore:
        values.testType === 'SAT' || values.testType === 'GRE'
          ? verbalScore
          : null,
      quantScore:
        values.testType === 'SAT' || values.testType === 'GRE'
          ? quantScore
          : null,
      writingScore: values.testType === 'GRE' ? writingScore : null,
      testDate: values.testDate,
      expiryDate: emptyToNull(values.expiryDate),
    }

    setIsSaving(true)
    try {
      const updated = form.id
        ? await updateStandardizedTest(form.id, payload)
        : await addStandardizedTest(payload)
      onChanged(updated)
      setForm(null)
    } catch (saveError) {
      setError(
        getApiErrorMessage(saveError, 'Unable to save this standardized test.'),
      )
    } finally {
      setIsSaving(false)
    }
  }

  async function handleDelete(id: string) {
    setError(null)
    setIsDeleting(true)
    try {
      await deleteStandardizedTest(id)
      setDeletingId(null)
      await onReload()
    } catch (deleteError) {
      setError(
        getApiErrorMessage(
          deleteError,
          'Unable to delete this standardized test.',
        ),
      )
    } finally {
      setIsDeleting(false)
    }
  }

  const activeType = form?.values.testType ?? ''
  const selectedMeta = STANDARDIZED_TEST_OPTIONS.find(
    (option) => option.value === activeType,
  )

  return (
    <Card>
      <CardHeader>
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-start gap-3">
            <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-xl">
              <ExamIcon weight="duotone" className="size-6" />
            </span>
            <div className="space-y-1">
              <CardTitle>Academic entrance tests</CardTitle>
              <CardDescription>
                SAT, GRE, GMAT Focus, or ACT scores with section breakdowns.
                Validity automatically defaults to 5 years.
              </CardDescription>
            </div>
          </div>
          {form ? null : (
            <Button variant="outline" size="sm" onClick={startCreate}>
              <PlusIcon className="size-4" />
              Add
            </Button>
          )}
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        {error ? <Alert variant="destructive">{error}</Alert> : null}

        {form ? (
          <form
            className="bg-sand-50 space-y-5 rounded-xl border border-border/70 p-5"
            onSubmit={handleSubmit}
            noValidate
          >
            <div className="grid gap-5 sm:grid-cols-2">
              <FormField id="standardizedTestType" label="Test type">
                <Select
                  id="standardizedTestType"
                  value={form.values.testType}
                  onChange={(event) =>
                    updateValue(
                      'testType',
                      event.target.value as StandardizedTestType | '',
                    )
                  }
                >
                  <option value="">Select a test</option>
                  {STANDARDIZED_TEST_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </Select>
                {selectedMeta ? (
                  <p className="caption-5 text-muted-foreground mt-1">
                    {selectedMeta.rangeHint}
                  </p>
                ) : null}
              </FormField>

              <FormField id="standardizedTotalScore" label="Total / composite score">
                <Input
                  id="standardizedTotalScore"
                  type="number"
                  step="1"
                  inputMode="decimal"
                  placeholder={
                    activeType === 'SAT'
                      ? '1480'
                      : activeType === 'GRE'
                        ? '325'
                        : activeType === 'GMAT'
                          ? '695'
                          : activeType === 'ACT'
                            ? '33'
                            : 'Enter total score'
                  }
                  value={form.values.totalScore}
                  onChange={(event) =>
                    updateValue('totalScore', event.target.value)
                  }
                />
              </FormField>

              {activeType === 'SAT' || activeType === 'GRE' ? (
                <>
                  <FormField
                    id="standardizedVerbalScore"
                    label={
                      activeType === 'SAT'
                        ? 'Reading & Writing (200–800)'
                        : 'Verbal Reasoning (130–170)'
                    }
                  >
                    <Input
                      id="standardizedVerbalScore"
                      type="number"
                      step={activeType === 'SAT' ? '10' : '1'}
                      inputMode="numeric"
                      placeholder={activeType === 'SAT' ? '710' : '158'}
                      value={form.values.verbalScore}
                      onChange={(event) =>
                        updateValue('verbalScore', event.target.value)
                      }
                    />
                  </FormField>

                  <FormField
                    id="standardizedQuantScore"
                    label={
                      activeType === 'SAT'
                        ? 'Math (200–800)'
                        : 'Quantitative Reasoning (130–170)'
                    }
                  >
                    <Input
                      id="standardizedQuantScore"
                      type="number"
                      step={activeType === 'SAT' ? '10' : '1'}
                      inputMode="numeric"
                      placeholder={activeType === 'SAT' ? '770' : '167'}
                      value={form.values.quantScore}
                      onChange={(event) =>
                        updateValue('quantScore', event.target.value)
                      }
                    />
                  </FormField>
                </>
              ) : null}

              {activeType === 'GRE' ? (
                <FormField
                  id="standardizedWritingScore"
                  label="Analytical Writing (0.0–6.0, optional)"
                >
                  <Input
                    id="standardizedWritingScore"
                    type="number"
                    min="0"
                    max="6"
                    step="0.5"
                    inputMode="decimal"
                    placeholder="4.5"
                    value={form.values.writingScore}
                    onChange={(event) =>
                      updateValue('writingScore', event.target.value)
                    }
                  />
                </FormField>
              ) : null}

              <FormField id="standardizedTestDate" label="Test date">
                <Input
                  id="standardizedTestDate"
                  type="date"
                  value={form.values.testDate}
                  onChange={(event) =>
                    updateValue('testDate', event.target.value)
                  }
                />
              </FormField>

              <FormField
                id="standardizedTestExpiry"
                label="Expiry date (optional · auto +5 yrs)"
              >
                <Input
                  id="standardizedTestExpiry"
                  type="date"
                  value={form.values.expiryDate}
                  onChange={(event) =>
                    updateValue('expiryDate', event.target.value)
                  }
                />
              </FormField>
            </div>

            <div className="flex justify-end gap-2">
              <Button
                type="button"
                variant="outline"
                onClick={() => {
                  setForm(null)
                  setError(null)
                }}
                disabled={isSaving}
              >
                Cancel
              </Button>
              <Button type="submit" disabled={isSaving}>
                {isSaving ? (
                  <>
                    <CircleNotchIcon className="size-4 animate-spin" />
                    Saving
                  </>
                ) : (
                  'Save score'
                )}
              </Button>
            </div>
          </form>
        ) : null}

        {tests.length === 0 && !form ? (
          <EmptyState
            icon={<ExamIcon weight="duotone" />}
            title="No SAT / GRE / GMAT scores added yet"
            description="Optional for programs that ask for quantitative or verbal aptitude scores. Add section breakdowns to keep them ready for applications and SOPs."
            action={
              <Button variant="outline" size="sm" onClick={startCreate}>
                <PlusIcon className="size-4" />
                Add SAT / GRE score
              </Button>
            }
          />
        ) : null}

        <ul className="space-y-3">
          {tests.map((test) => {
            const subscores = formatSubscores(test)
            return (
              <li
                key={test.id}
                className="bg-card rounded-xl border border-border/80 p-4 transition-colors duration-300 ease-brand hover:border-brand-200"
              >
                <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                  <div className="flex min-w-0 items-start gap-3">
                    <span className="bg-sand-100 text-brand-600 flex size-9 shrink-0 items-center justify-center rounded-lg">
                      <ExamIcon className="size-5" />
                    </span>
                    <div className="min-w-0 space-y-1">
                      <p className="body-1">
                        {standardizedTestLabel(test.testType)}
                      </p>
                      {subscores ? (
                        <p className="caption-3 text-foreground/80 tabular-nums">
                          {subscores}
                        </p>
                      ) : null}
                      <p className="caption-2 text-muted-foreground">
                        Taken {formatMonthYear(test.testDate)}
                        {test.expiryDate
                          ? ` · valid until ${formatMonthYear(test.expiryDate)}`
                          : ''}
                      </p>
                    </div>
                  </div>

                  <div className="flex items-center gap-1 sm:shrink-0">
                    <Badge tone="brand" className="mr-1 tabular-nums">
                      Total {test.totalScore}
                    </Badge>
                    <Button
                      variant="ghost"
                      size="icon-sm"
                      aria-label="Edit standardized test"
                      onClick={() => startEdit(test)}
                    >
                      <PencilSimpleIcon className="size-4" />
                    </Button>
                    <Button
                      variant="ghost"
                      size="icon-sm"
                      aria-label="Delete standardized test"
                      onClick={() => setDeletingId(test.id)}
                    >
                      <TrashIcon className="size-4" />
                    </Button>
                  </div>
                </div>

                {deletingId === test.id ? (
                  <div className="bg-destructive/5 mt-3 flex flex-col gap-2 rounded-lg border border-destructive/20 p-3 sm:flex-row sm:items-center sm:justify-between">
                    <p className="body-5">Delete this test score?</p>
                    <div className="flex gap-2">
                      <Button
                        variant="destructive"
                        size="sm"
                        onClick={() => handleDelete(test.id)}
                        disabled={isDeleting}
                      >
                        {isDeleting ? (
                          <CircleNotchIcon className="size-4 animate-spin" />
                        ) : null}
                        Delete
                      </Button>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => setDeletingId(null)}
                        disabled={isDeleting}
                      >
                        Cancel
                      </Button>
                    </div>
                  </div>
                ) : null}
              </li>
            )
          })}
        </ul>
      </CardContent>
    </Card>
  )
}
