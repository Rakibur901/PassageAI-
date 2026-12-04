import {
  CircleNotchIcon,
  PencilSimpleIcon,
  PlusIcon,
  TranslateIcon,
  TrashIcon,
} from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'

import {
  addLanguageTest,
  deleteLanguageTest,
  updateLanguageTest,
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
  LANGUAGE_TEST_OPTIONS,
  languageTestLabel,
} from '@/lib/profile-options'
import type {
  ApplicantProfile,
  LanguageTest,
  LanguageTestPayload,
  LanguageTestType,
} from '@/types/applicant'

interface LanguageTestSectionProps {
  profile: ApplicantProfile
  onChanged: (profile: ApplicantProfile) => void
  onReload: () => Promise<void>
}

interface LanguageTestFormValues {
  testType: LanguageTestType | ''
  overallScore: string
  testDate: string
  expiryDate: string
}

const EMPTY_FORM: LanguageTestFormValues = {
  testType: '',
  overallScore: '',
  testDate: '',
  expiryDate: '',
}

export function LanguageTestSection({
  profile,
  onChanged,
  onReload,
}: LanguageTestSectionProps) {
  const [form, setForm] = useState<{
    id: string | null
    values: LanguageTestFormValues
  } | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [isSaving, setIsSaving] = useState(false)
  const [deletingId, setDeletingId] = useState<string | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)

  function updateValue<K extends keyof LanguageTestFormValues>(
    field: K,
    value: LanguageTestFormValues[K],
  ) {
    setForm((current) =>
      current
        ? { ...current, values: { ...current.values, [field]: value } }
        : current,
    )
  }

  function startCreate() {
    setError(null)
    setDeletingId(null)
    setForm({ id: null, values: EMPTY_FORM })
  }

  function startEdit(languageTest: LanguageTest) {
    setError(null)
    setDeletingId(null)
    setForm({ id: languageTest.id, values: toFormValues(languageTest) })
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!form) {
      return
    }
    setError(null)

    const { values } = form
    if (values.testType === '') {
      setError('Test type is required.')
      return
    }
    if (!values.testDate) {
      setError('Test date is required.')
      return
    }

    const overallScore = Number(values.overallScore)
    if (values.overallScore.trim() === '' || !Number.isFinite(overallScore)) {
      setError('Overall score must be a number.')
      return
    }
    if (overallScore < 0) {
      setError('Overall score cannot be negative.')
      return
    }
    if (values.expiryDate && values.expiryDate <= values.testDate) {
      setError('Expiry date must be after the test date.')
      return
    }

    const payload: LanguageTestPayload = {
      testType: values.testType,
      overallScore,
      testDate: values.testDate,
      expiryDate: emptyToNull(values.expiryDate),
    }

    setIsSaving(true)
    try {
      const updated = form.id
        ? await updateLanguageTest(form.id, payload)
        : await addLanguageTest(payload)
      onChanged(updated)
      setForm(null)
    } catch (saveError) {
      setError(
        getApiErrorMessage(saveError, 'Unable to save this language test.'),
      )
    } finally {
      setIsSaving(false)
    }
  }

  async function handleDelete(id: string) {
    setError(null)
    setIsDeleting(true)
    try {
      await deleteLanguageTest(id)
      setDeletingId(null)
      await onReload()
    } catch (deleteError) {
      setError(
        getApiErrorMessage(deleteError, 'Unable to delete this language test.'),
      )
    } finally {
      setIsDeleting(false)
    }
  }

  return (
    <Card>
      <CardHeader>
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-start gap-3">
            <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-xl">
              <TranslateIcon weight="duotone" className="size-6" />
            </span>
            <div className="space-y-1">
              <CardTitle>Language tests</CardTitle>
              <CardDescription>
                Test results that support your applications.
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
              <FormField id="languageTestType" label="Test type">
                <Select
                  id="languageTestType"
                  value={form.values.testType}
                  onChange={(event) =>
                    updateValue(
                      'testType',
                      event.target.value as LanguageTestType | '',
                    )
                  }
                >
                  <option value="">Select a test</option>
                  {LANGUAGE_TEST_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </Select>
              </FormField>

              <FormField id="languageTestScore" label="Overall score">
                <Input
                  id="languageTestScore"
                  type="number"
                  min="0"
                  step="0.5"
                  inputMode="decimal"
                  placeholder="7.5"
                  value={form.values.overallScore}
                  onChange={(event) =>
                    updateValue('overallScore', event.target.value)
                  }
                />
              </FormField>

              <FormField id="languageTestDate" label="Test date">
                <Input
                  id="languageTestDate"
                  type="date"
                  value={form.values.testDate}
                  onChange={(event) =>
                    updateValue('testDate', event.target.value)
                  }
                />
              </FormField>

              <FormField id="languageTestExpiry" label="Expiry date">
                <Input
                  id="languageTestExpiry"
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
                  'Save test'
                )}
              </Button>
            </div>
          </form>
        ) : null}

        {profile.languageTests.length === 0 && !form ? (
          <EmptyState
            icon={<TranslateIcon weight="duotone" />}
            title="No language tests added yet"
            description="Most universities ask for IELTS, TOEFL, PTE or Duolingo scores. Add yours once and reuse them."
            action={
              <Button variant="outline" size="sm" onClick={startCreate}>
                <PlusIcon className="size-4" />
                Add language test
              </Button>
            }
          />
        ) : null}

        <ul className="space-y-3">
          {profile.languageTests.map((languageTest) => (
            <li
              key={languageTest.id}
              className="bg-card rounded-xl border border-border/80 p-4 transition-colors duration-300 ease-brand hover:border-brand-200"
            >
              <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                <div className="flex min-w-0 items-start gap-3">
                  <span className="bg-sand-100 text-brand-600 flex size-9 shrink-0 items-center justify-center rounded-lg">
                    <TranslateIcon className="size-5" />
                  </span>
                  <div className="min-w-0 space-y-1">
                    <p className="body-1">
                      {languageTestLabel(languageTest.testType)}
                    </p>
                    <p className="caption-2 text-muted-foreground">
                      Taken {formatMonthYear(languageTest.testDate)}
                      {languageTest.expiryDate
                        ? ` · valid until ${formatMonthYear(languageTest.expiryDate)}`
                        : ''}
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-1 sm:shrink-0">
                  <Badge tone="brand" className="mr-1 tabular-nums">
                    Score {languageTest.overallScore}
                  </Badge>
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    aria-label="Edit language test"
                    onClick={() => startEdit(languageTest)}
                  >
                    <PencilSimpleIcon className="size-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    aria-label="Delete language test"
                    onClick={() => setDeletingId(languageTest.id)}
                  >
                    <TrashIcon className="size-4" />
                  </Button>
                </div>
              </div>

              {deletingId === languageTest.id ? (
                <div className="bg-destructive/5 mt-3 flex flex-col gap-2 rounded-lg border border-destructive/20 p-3 sm:flex-row sm:items-center sm:justify-between">
                  <p className="body-5">Delete this language test?</p>
                  <div className="flex gap-2">
                    <Button
                      variant="destructive"
                      size="sm"
                      onClick={() => handleDelete(languageTest.id)}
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
          ))}
        </ul>
      </CardContent>
    </Card>
  )
}

function toFormValues(languageTest: LanguageTest): LanguageTestFormValues {
  return {
    testType: languageTest.testType,
    overallScore: String(languageTest.overallScore),
    testDate: languageTest.testDate,
    expiryDate: languageTest.expiryDate ?? '',
  }
}
