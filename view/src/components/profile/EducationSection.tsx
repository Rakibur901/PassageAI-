import {
  CircleNotchIcon,
  GraduationCapIcon,
  PencilSimpleIcon,
  PlusIcon,
  TrashIcon,
} from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'

import {
  addEducation,
  deleteEducation,
  updateEducation,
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
import { emptyToNull, parseOptionalNumber } from '@/lib/form'
import { formatDateRange } from '@/lib/format'
import { DEGREE_LEVEL_OPTIONS, degreeLevelLabel } from '@/lib/profile-options'
import type {
  ApplicantProfile,
  DegreeLevel,
  Education,
  EducationPayload,
} from '@/types/applicant'

interface EducationSectionProps {
  profile: ApplicantProfile
  onChanged: (profile: ApplicantProfile) => void
  onReload: () => Promise<void>
}

interface EducationFormValues {
  institution: string
  degreeLevel: DegreeLevel | ''
  fieldOfStudy: string
  country: string
  startDate: string
  endDate: string
  gpa: string
  gradingScale: string
}

const EMPTY_FORM: EducationFormValues = {
  institution: '',
  degreeLevel: '',
  fieldOfStudy: '',
  country: '',
  startDate: '',
  endDate: '',
  gpa: '',
  gradingScale: '',
}

export function EducationSection({
  profile,
  onChanged,
  onReload,
}: EducationSectionProps) {
  const [form, setForm] = useState<{
    id: string | null
    values: EducationFormValues
  } | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [isSaving, setIsSaving] = useState(false)
  const [deletingId, setDeletingId] = useState<string | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)

  function updateValue<K extends keyof EducationFormValues>(
    field: K,
    value: EducationFormValues[K],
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

  function startEdit(education: Education) {
    setError(null)
    setDeletingId(null)
    setForm({ id: education.id, values: toFormValues(education) })
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!form) {
      return
    }
    setError(null)

    const { values } = form
    if (
      !values.institution.trim() ||
      !values.fieldOfStudy.trim() ||
      !values.startDate
    ) {
      setError('Institution, field of study and start date are required.')
      return
    }
    if (values.degreeLevel === '') {
      setError('Degree level is required.')
      return
    }
    if (values.endDate && values.endDate < values.startDate) {
      setError('End date cannot be before the start date.')
      return
    }

    const gpa = parseOptionalNumber(values.gpa)
    const gradingScale = parseOptionalNumber(values.gradingScale)
    if (Number.isNaN(gpa) || Number.isNaN(gradingScale)) {
      setError('GPA and grading scale must be numbers.')
      return
    }
    if ((gpa === null) !== (gradingScale === null)) {
      setError('GPA and grading scale must be provided together.')
      return
    }

    const payload: EducationPayload = {
      institution: values.institution.trim(),
      degreeLevel: values.degreeLevel,
      fieldOfStudy: values.fieldOfStudy.trim(),
      country: emptyToNull(values.country),
      startDate: values.startDate,
      endDate: emptyToNull(values.endDate),
      gpa,
      gradingScale,
    }

    setIsSaving(true)
    try {
      const updated = form.id
        ? await updateEducation(form.id, payload)
        : await addEducation(payload)
      onChanged(updated)
      setForm(null)
    } catch (saveError) {
      setError(
        getApiErrorMessage(saveError, 'Unable to save this education entry.'),
      )
    } finally {
      setIsSaving(false)
    }
  }

  async function handleDelete(id: string) {
    setError(null)
    setIsDeleting(true)
    try {
      await deleteEducation(id)
      setDeletingId(null)
      await onReload()
    } catch (deleteError) {
      setError(
        getApiErrorMessage(deleteError, 'Unable to delete this education entry.'),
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
              <GraduationCapIcon weight="duotone" className="size-6" />
            </span>
            <div className="space-y-1">
              <CardTitle>Education</CardTitle>
              <CardDescription>
                Degrees and diplomas you completed or are still studying.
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
              <FormField id="educationInstitution" label="Institution">
                <Input
                  id="educationInstitution"
                  placeholder="BRAC University"
                  value={form.values.institution}
                  onChange={(event) =>
                    updateValue('institution', event.target.value)
                  }
                />
              </FormField>

              <FormField id="educationDegreeLevel" label="Degree level">
                <Select
                  id="educationDegreeLevel"
                  value={form.values.degreeLevel}
                  onChange={(event) =>
                    updateValue(
                      'degreeLevel',
                      event.target.value as DegreeLevel | '',
                    )
                  }
                >
                  <option value="">Select a degree level</option>
                  {DEGREE_LEVEL_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </Select>
              </FormField>

              <FormField id="educationFieldOfStudy" label="Field of study">
                <Input
                  id="educationFieldOfStudy"
                  placeholder="Computer Science"
                  value={form.values.fieldOfStudy}
                  onChange={(event) =>
                    updateValue('fieldOfStudy', event.target.value)
                  }
                />
              </FormField>

              <FormField id="educationCountry" label="Country">
                <Input
                  id="educationCountry"
                  placeholder="Bangladesh"
                  value={form.values.country}
                  onChange={(event) =>
                    updateValue('country', event.target.value)
                  }
                />
              </FormField>

              <FormField id="educationStartDate" label="Start date">
                <Input
                  id="educationStartDate"
                  type="date"
                  value={form.values.startDate}
                  onChange={(event) =>
                    updateValue('startDate', event.target.value)
                  }
                />
              </FormField>

              <FormField id="educationEndDate" label="End date">
                <Input
                  id="educationEndDate"
                  type="date"
                  value={form.values.endDate}
                  onChange={(event) =>
                    updateValue('endDate', event.target.value)
                  }
                />
              </FormField>

              <FormField id="educationGpa" label="GPA">
                <Input
                  id="educationGpa"
                  type="number"
                  min="0"
                  step="0.01"
                  inputMode="decimal"
                  placeholder="3.75"
                  value={form.values.gpa}
                  onChange={(event) => updateValue('gpa', event.target.value)}
                />
              </FormField>

              <FormField id="educationGradingScale" label="Grading scale">
                <Input
                  id="educationGradingScale"
                  type="number"
                  min="0"
                  step="0.01"
                  inputMode="decimal"
                  placeholder="4.00"
                  value={form.values.gradingScale}
                  onChange={(event) =>
                    updateValue('gradingScale', event.target.value)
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
                  'Save education'
                )}
              </Button>
            </div>
          </form>
        ) : null}

        {profile.educations.length === 0 && !form ? (
          <EmptyState
            icon={<GraduationCapIcon weight="duotone" />}
            title="No education added yet"
            description="Add your degrees and diplomas so scholarships and universities can be matched against your background."
            action={
              <Button variant="outline" size="sm" onClick={startCreate}>
                <PlusIcon className="size-4" />
                Add education
              </Button>
            }
          />
        ) : null}

        <ul className="space-y-3">
          {profile.educations.map((education) => (
            <li
              key={education.id}
              className="bg-card rounded-xl border border-border/80 p-4 transition-colors duration-300 ease-brand hover:border-brand-200"
            >
              <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                <div className="flex min-w-0 items-start gap-3">
                  <span className="bg-sand-100 text-brand-600 flex size-9 shrink-0 items-center justify-center rounded-lg">
                    <GraduationCapIcon className="size-5" />
                  </span>
                  <div className="min-w-0 space-y-1">
                    <p className="body-1 truncate">{education.institution}</p>
                    <p className="caption-2 text-muted-foreground">
                      {degreeLevelLabel(education.degreeLevel)} ·{' '}
                      {education.fieldOfStudy}
                      {education.country ? ` · ${education.country}` : ''}
                    </p>
                    <p className="caption-2 text-muted-foreground">
                      {formatDateRange(education.startDate, education.endDate)}
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-1 sm:shrink-0">
                  {education.gpa != null && education.gradingScale != null ? (
                    <Badge tone="neutral" className="mr-1">
                      GPA {education.gpa}/{education.gradingScale}
                    </Badge>
                  ) : null}
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    aria-label="Edit education"
                    onClick={() => startEdit(education)}
                  >
                    <PencilSimpleIcon className="size-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    aria-label="Delete education"
                    onClick={() => setDeletingId(education.id)}
                  >
                    <TrashIcon className="size-4" />
                  </Button>
                </div>
              </div>

              {deletingId === education.id ? (
                <div className="bg-destructive/5 mt-3 flex flex-col gap-2 rounded-lg border border-destructive/20 p-3 sm:flex-row sm:items-center sm:justify-between">
                  <p className="body-5">Delete this education entry?</p>
                  <div className="flex gap-2">
                    <Button
                      variant="destructive"
                      size="sm"
                      onClick={() => handleDelete(education.id)}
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

function toFormValues(education: Education): EducationFormValues {
  return {
    institution: education.institution,
    degreeLevel: education.degreeLevel,
    fieldOfStudy: education.fieldOfStudy,
    country: education.country ?? '',
    startDate: education.startDate,
    endDate: education.endDate ?? '',
    gpa: education.gpa != null ? String(education.gpa) : '',
    gradingScale:
      education.gradingScale != null ? String(education.gradingScale) : '',
  }
}
