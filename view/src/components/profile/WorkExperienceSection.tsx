import {
  BriefcaseIcon,
  CircleNotchIcon,
  PencilSimpleIcon,
  PlusIcon,
  TrashIcon,
} from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'

import {
  addWorkExperience,
  deleteWorkExperience,
  updateWorkExperience,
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
import { Textarea } from '@/components/ui/textarea'
import { emptyToNull } from '@/lib/form'
import { formatDateRange } from '@/lib/format'
import type {
  ApplicantProfile,
  WorkExperience,
  WorkExperiencePayload,
} from '@/types/applicant'

interface WorkExperienceSectionProps {
  profile: ApplicantProfile
  onChanged: (profile: ApplicantProfile) => void
  onReload: () => Promise<void>
}

interface WorkFormValues {
  employer: string
  jobTitle: string
  startDate: string
  endDate: string
  current: boolean
  description: string
}

const EMPTY_FORM: WorkFormValues = {
  employer: '',
  jobTitle: '',
  startDate: '',
  endDate: '',
  current: false,
  description: '',
}

export function WorkExperienceSection({
  profile,
  onChanged,
  onReload,
}: WorkExperienceSectionProps) {
  const [form, setForm] = useState<{
    id: string | null
    values: WorkFormValues
  } | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [isSaving, setIsSaving] = useState(false)
  const [deletingId, setDeletingId] = useState<string | null>(null)
  const [isDeleting, setIsDeleting] = useState(false)

  function updateValue<K extends keyof WorkFormValues>(
    field: K,
    value: WorkFormValues[K],
  ) {
    setForm((current) =>
      current
        ? { ...current, values: { ...current.values, [field]: value } }
        : current,
    )
  }

  function updateCurrent(checked: boolean) {
    setForm((current) =>
      current
        ? {
            ...current,
            values: {
              ...current.values,
              current: checked,
              endDate: checked ? '' : current.values.endDate,
            },
          }
        : current,
    )
  }

  function startCreate() {
    setError(null)
    setDeletingId(null)
    setForm({ id: null, values: EMPTY_FORM })
  }

  function startEdit(workExperience: WorkExperience) {
    setError(null)
    setDeletingId(null)
    setForm({ id: workExperience.id, values: toFormValues(workExperience) })
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!form) {
      return
    }
    setError(null)

    const { values } = form
    if (!values.employer.trim() || !values.jobTitle.trim() || !values.startDate) {
      setError('Employer, job title and start date are required.')
      return
    }
    if (!values.current && !values.endDate) {
      setError('End date is required unless this is your current job.')
      return
    }
    if (!values.current && values.endDate < values.startDate) {
      setError('End date cannot be before the start date.')
      return
    }

    const payload: WorkExperiencePayload = {
      employer: values.employer.trim(),
      jobTitle: values.jobTitle.trim(),
      startDate: values.startDate,
      endDate: values.current ? null : emptyToNull(values.endDate),
      current: values.current,
      description: emptyToNull(values.description),
    }

    setIsSaving(true)
    try {
      const updated = form.id
        ? await updateWorkExperience(form.id, payload)
        : await addWorkExperience(payload)
      onChanged(updated)
      setForm(null)
    } catch (saveError) {
      setError(
        getApiErrorMessage(saveError, 'Unable to save this work experience.'),
      )
    } finally {
      setIsSaving(false)
    }
  }

  async function handleDelete(id: string) {
    setError(null)
    setIsDeleting(true)
    try {
      await deleteWorkExperience(id)
      setDeletingId(null)
      await onReload()
    } catch (deleteError) {
      setError(
        getApiErrorMessage(
          deleteError,
          'Unable to delete this work experience.',
        ),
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
              <BriefcaseIcon weight="duotone" className="size-6" />
            </span>
            <div className="space-y-1">
              <CardTitle>Work experience</CardTitle>
              <CardDescription>
                Roles you have held, including the one you are in now.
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
              <FormField id="workEmployer" label="Employer">
                <Input
                  id="workEmployer"
                  placeholder="Acme Ltd"
                  value={form.values.employer}
                  onChange={(event) =>
                    updateValue('employer', event.target.value)
                  }
                />
              </FormField>

              <FormField id="workJobTitle" label="Job title">
                <Input
                  id="workJobTitle"
                  placeholder="Software Engineer"
                  value={form.values.jobTitle}
                  onChange={(event) =>
                    updateValue('jobTitle', event.target.value)
                  }
                />
              </FormField>

              <FormField id="workStartDate" label="Start date">
                <Input
                  id="workStartDate"
                  type="date"
                  value={form.values.startDate}
                  onChange={(event) =>
                    updateValue('startDate', event.target.value)
                  }
                />
              </FormField>

              <FormField id="workEndDate" label="End date">
                <Input
                  id="workEndDate"
                  type="date"
                  value={form.values.endDate}
                  disabled={form.values.current}
                  onChange={(event) =>
                    updateValue('endDate', event.target.value)
                  }
                />
              </FormField>
            </div>

            <label className="flex cursor-pointer items-center gap-2.5 text-sm">
              <input
                type="checkbox"
                className="accent-primary size-4 rounded border-input"
                checked={form.values.current}
                onChange={(event) => updateCurrent(event.target.checked)}
              />
              <span className="body-5">I currently work here</span>
            </label>

            <FormField id="workDescription" label="Description">
              <Textarea
                id="workDescription"
                placeholder="What you did in this role"
                value={form.values.description}
                onChange={(event) =>
                  updateValue('description', event.target.value)
                }
              />
            </FormField>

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
                  'Save experience'
                )}
              </Button>
            </div>
          </form>
        ) : null}

        {profile.workExperiences.length === 0 && !form ? (
          <EmptyState
            icon={<BriefcaseIcon weight="duotone" />}
            title="No work experience added yet"
            description="Internships and part time roles count. They add context to your applications."
            action={
              <Button variant="outline" size="sm" onClick={startCreate}>
                <PlusIcon className="size-4" />
                Add experience
              </Button>
            }
          />
        ) : null}

        <ul className="space-y-3">
          {profile.workExperiences.map((workExperience) => (
            <li
              key={workExperience.id}
              className="bg-card rounded-xl border border-border/80 p-4 transition-colors duration-300 ease-brand hover:border-brand-200"
            >
              <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                <div className="flex min-w-0 items-start gap-3">
                  <span className="bg-sand-100 text-brand-600 flex size-9 shrink-0 items-center justify-center rounded-lg">
                    <BriefcaseIcon className="size-5" />
                  </span>
                  <div className="min-w-0 space-y-1">
                    <p className="body-1 truncate">{workExperience.jobTitle}</p>
                    <p className="caption-2 text-muted-foreground flex flex-wrap items-center gap-2">
                      {workExperience.employer}
                      {workExperience.current ? (
                        <Badge tone="success">Current</Badge>
                      ) : null}
                    </p>
                    <p className="caption-2 text-muted-foreground">
                      {formatDateRange(
                        workExperience.startDate,
                        workExperience.current
                          ? null
                          : workExperience.endDate,
                      )}
                    </p>
                    {workExperience.description ? (
                      <p className="caption-2 text-muted-foreground max-w-prose">
                        {workExperience.description}
                      </p>
                    ) : null}
                  </div>
                </div>

                <div className="flex items-center gap-1 sm:shrink-0">
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    aria-label="Edit work experience"
                    onClick={() => startEdit(workExperience)}
                  >
                    <PencilSimpleIcon className="size-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    aria-label="Delete work experience"
                    onClick={() => setDeletingId(workExperience.id)}
                  >
                    <TrashIcon className="size-4" />
                  </Button>
                </div>
              </div>

              {deletingId === workExperience.id ? (
                <div className="bg-destructive/5 mt-3 flex flex-col gap-2 rounded-lg border border-destructive/20 p-3 sm:flex-row sm:items-center sm:justify-between">
                  <p className="body-5">Delete this work experience?</p>
                  <div className="flex gap-2">
                    <Button
                      variant="destructive"
                      size="sm"
                      onClick={() => handleDelete(workExperience.id)}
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

function toFormValues(workExperience: WorkExperience): WorkFormValues {
  return {
    employer: workExperience.employer,
    jobTitle: workExperience.jobTitle,
    startDate: workExperience.startDate,
    endDate: workExperience.endDate ?? '',
    current: workExperience.current,
    description: workExperience.description ?? '',
  }
}
