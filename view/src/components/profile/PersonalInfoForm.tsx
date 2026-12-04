import { CircleNotchIcon, UserCircleIcon } from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'

import { saveMyProfile } from '@/api/applicants'
import { getApiErrorMessage, getApiFieldErrors } from '@/api/errors'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { emptyToNull, parseOptionalNumber } from '@/lib/form'
import { DEGREE_LEVEL_OPTIONS } from '@/lib/profile-options'
import type {
  ApplicantProfile,
  DegreeLevel,
  UpdateProfilePayload,
} from '@/types/applicant'

interface ProfileFormValues {
  fullName: string
  dateOfBirth: string
  nationality: string
  countryOfResidence: string
  phone: string
  targetCountry: string
  targetDegreeLevel: DegreeLevel | ''
  targetField: string
  intendedIntake: string
  yearlyBudget: string
  budgetCurrency: string
}

interface PersonalInfoFormProps {
  profile: ApplicantProfile | null
  onSaved: (profile: ApplicantProfile) => void
}

export function PersonalInfoForm({ profile, onSaved }: PersonalInfoFormProps) {
  const [values, setValues] = useState<ProfileFormValues>(() =>
    toFormValues(profile),
  )
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [error, setError] = useState<string | null>(null)
  const [saved, setSaved] = useState(false)
  const [isSubmitting, setIsSubmitting] = useState(false)

  // Let the confirmation fade out on its own so it never goes stale while the
  // user works in another section.
  useEffect(() => {
    if (!saved) {
      return
    }
    const timer = window.setTimeout(() => setSaved(false), 4000)
    return () => window.clearTimeout(timer)
  }, [saved])

  function update<K extends keyof ProfileFormValues>(
    field: K,
    value: ProfileFormValues[K],
  ) {
    setValues((current) => ({ ...current, [field]: value }))
    setSaved(false)
    setError(null)
    setFieldErrors((current) => {
      if (!(field in current)) {
        return current
      }
      const next = { ...current }
      delete next[field]
      return next
    })
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setSaved(false)
    setFieldErrors({})

    const payload = toPayload(values)
    if (!payload) {
      setError('Yearly budget must be a positive number.')
      return
    }
    if (payload.fullName === '') {
      setFieldErrors({ fullName: 'Full name is required' })
      return
    }

    setIsSubmitting(true)
    try {
      const updated = await saveMyProfile(payload)
      setValues(toFormValues(updated))
      onSaved(updated)
      setSaved(true)
    } catch (submitError) {
      setFieldErrors(getApiFieldErrors(submitError))
      setError(getApiErrorMessage(submitError, 'Unable to save your profile.'))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <Card>
      <CardHeader>
        <div className="flex items-start gap-3">
          <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-xl">
            <UserCircleIcon weight="duotone" className="size-6" />
          </span>
          <div className="space-y-1">
            <CardTitle>Personal information</CardTitle>
            <CardDescription>
              Only your full name is required. Everything else improves what
              the app can recommend later.
            </CardDescription>
          </div>
        </div>
      </CardHeader>

      <CardContent>
        <form className="space-y-6" onSubmit={handleSubmit} noValidate>
          {error ? <Alert variant="destructive">{error}</Alert> : null}
          {saved ? <Alert variant="success">Profile saved.</Alert> : null}

          <div className="grid gap-5 sm:grid-cols-2">
            <FormField id="fullName" label="Full name" error={fieldErrors.fullName}>
              <Input
                id="fullName"
                autoComplete="name"
                placeholder="Ayesha Rahman"
                value={values.fullName}
                onChange={(event) => update('fullName', event.target.value)}
                aria-invalid={Boolean(fieldErrors.fullName)}
              />
            </FormField>

            <FormField id="dateOfBirth" label="Date of birth">
              <Input
                id="dateOfBirth"
                type="date"
                value={values.dateOfBirth}
                onChange={(event) => update('dateOfBirth', event.target.value)}
              />
            </FormField>

            <FormField id="nationality" label="Nationality">
              <Input
                id="nationality"
                placeholder="Bangladeshi"
                value={values.nationality}
                onChange={(event) => update('nationality', event.target.value)}
              />
            </FormField>

            <FormField id="countryOfResidence" label="Country of residence">
              <Input
                id="countryOfResidence"
                placeholder="Bangladesh"
                value={values.countryOfResidence}
                onChange={(event) =>
                  update('countryOfResidence', event.target.value)
                }
              />
            </FormField>

            <FormField id="phone" label="Phone">
              <Input
                id="phone"
                type="tel"
                autoComplete="tel"
                placeholder="+880 1700 000000"
                value={values.phone}
                onChange={(event) => update('phone', event.target.value)}
              />
            </FormField>

            <FormField id="targetCountry" label="Target country">
              <Input
                id="targetCountry"
                placeholder="Germany"
                value={values.targetCountry}
                onChange={(event) => update('targetCountry', event.target.value)}
              />
            </FormField>

            <FormField id="targetDegreeLevel" label="Target degree level">
              <Select
                id="targetDegreeLevel"
                value={values.targetDegreeLevel}
                onChange={(event) =>
                  update(
                    'targetDegreeLevel',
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

            <FormField id="targetField" label="Target field">
              <Input
                id="targetField"
                placeholder="Computer Science"
                value={values.targetField}
                onChange={(event) => update('targetField', event.target.value)}
              />
            </FormField>

            <FormField id="intendedIntake" label="Intended intake">
              <Input
                id="intendedIntake"
                placeholder="Fall 2027"
                value={values.intendedIntake}
                onChange={(event) =>
                  update('intendedIntake', event.target.value)
                }
              />
            </FormField>

            <FormField id="yearlyBudget" label="Yearly budget">
              <div className="flex gap-2">
                <Input
                  id="yearlyBudget"
                  type="number"
                  min="0"
                  step="0.01"
                  inputMode="decimal"
                  placeholder="18000"
                  value={values.yearlyBudget}
                  onChange={(event) =>
                    update('yearlyBudget', event.target.value)
                  }
                />
                <Input
                  aria-label="Budget currency"
                  className="w-20 uppercase"
                  maxLength={3}
                  placeholder="USD"
                  value={values.budgetCurrency}
                  onChange={(event) =>
                    update('budgetCurrency', event.target.value)
                  }
                />
              </div>
            </FormField>
          </div>

          <div className="hairline" />

          <div className="flex justify-end">
            <Button type="submit" disabled={isSubmitting}>
              {isSubmitting ? (
                <>
                  <CircleNotchIcon className="size-4 animate-spin" />
                  Saving
                </>
              ) : (
                'Save profile'
              )}
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  )
}

function toFormValues(profile: ApplicantProfile | null): ProfileFormValues {
  return {
    fullName: profile?.fullName ?? '',
    dateOfBirth: profile?.dateOfBirth ?? '',
    nationality: profile?.nationality ?? '',
    countryOfResidence: profile?.countryOfResidence ?? '',
    phone: profile?.phone ?? '',
    targetCountry: profile?.targetCountry ?? '',
    targetDegreeLevel: profile?.targetDegreeLevel ?? '',
    targetField: profile?.targetField ?? '',
    intendedIntake: profile?.intendedIntake ?? '',
    yearlyBudget:
      profile?.yearlyBudget != null ? String(profile.yearlyBudget) : '',
    budgetCurrency: profile?.budgetCurrency ?? '',
  }
}

function toPayload(values: ProfileFormValues): UpdateProfilePayload | null {
  const yearlyBudget = parseOptionalNumber(values.yearlyBudget)
  if (
    Number.isNaN(yearlyBudget) ||
    (yearlyBudget !== null && yearlyBudget < 0)
  ) {
    return null
  }

  return {
    fullName: values.fullName.trim(),
    dateOfBirth: emptyToNull(values.dateOfBirth),
    nationality: emptyToNull(values.nationality),
    countryOfResidence: emptyToNull(values.countryOfResidence),
    phone: emptyToNull(values.phone),
    targetCountry: emptyToNull(values.targetCountry),
    targetDegreeLevel:
      values.targetDegreeLevel === '' ? null : values.targetDegreeLevel,
    targetField: emptyToNull(values.targetField),
    intendedIntake: emptyToNull(values.intendedIntake),
    yearlyBudget,
    budgetCurrency: emptyToNull(values.budgetCurrency)?.toUpperCase() ?? null,
  }
}
