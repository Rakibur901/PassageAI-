import {
  ArrowLeftIcon,
  ArrowRightIcon,
  CheckCircleIcon,
  CircleNotchIcon,
  CurrencyCircleDollarIcon,
  GlobeHemisphereWestIcon,
  GraduationCapIcon,
  MagicWandIcon,
  SparkleIcon,
  XIcon,
} from '@phosphor-icons/react'
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'

import { saveMyProfile } from '@/api/applicants'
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
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { DEGREE_LEVEL_OPTIONS } from '@/lib/profile-options'
import { cn } from '@/lib/utils'
import type { ApplicantProfile, DegreeLevel } from '@/types/applicant'

interface OnboardingWizardProps {
  profile: ApplicantProfile | null
  defaultName: string
  onCompleted: (updated: ApplicantProfile) => void
  onDismiss: () => void
}

const POPULAR_COUNTRIES = [
  'Germany',
  'United Kingdom',
  'United States',
  'Canada',
  'Australia',
  'Netherlands',
  'Sweden',
  'Finland',
  'Switzerland',
  'Ireland',
  'Singapore',
  'Japan',
  'South Korea',
  'Malaysia',
  'New Zealand',
  'France',
  'Italy',
] as const

const CURRENCIES = ['USD', 'EUR', 'GBP', 'CAD', 'AUD', 'JPY', 'SGD', 'MYR', 'BDT'] as const

const INTAKE_SUGGESTIONS = [
  'Fall 2027',
  'Spring 2028',
  'Fall 2028',
] as const

export function OnboardingWizard({
  profile,
  defaultName,
  onCompleted,
  onDismiss,
}: OnboardingWizardProps) {
  const [step, setStep] = useState<1 | 2 | 3>(1)
  const [fullName, setFullName] = useState(profile?.fullName ?? defaultName)
  const [targetCountry, setTargetCountry] = useState(profile?.targetCountry ?? 'Germany')
  const [targetDegreeLevel, setTargetDegreeLevel] = useState<DegreeLevel>(
    profile?.targetDegreeLevel ?? 'MASTER',
  )
  const [intendedIntake, setIntendedIntake] = useState(
    profile?.intendedIntake ?? 'Fall 2027',
  )
  const [targetField, setTargetField] = useState(profile?.targetField ?? '')
  const [yearlyBudget, setYearlyBudget] = useState(
    profile?.yearlyBudget != null ? String(profile.yearlyBudget) : '',
  )
  const [budgetCurrency, setBudgetCurrency] = useState(
    profile?.budgetCurrency ?? 'USD',
  )
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [savedProfile, setSavedProfile] = useState<ApplicantProfile | null>(null)

  function handleNextFromStep1() {
    setError(null)
    if (!fullName.trim()) {
      setError('Please enter your full name so we can personalize your drafts.')
      return
    }
    if (!targetCountry.trim()) {
      setError('Please pick a target country.')
      return
    }
    setStep(2)
  }

  async function handleSave(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)

    const budgetRaw = yearlyBudget.trim()
    const parsedBudget = budgetRaw === '' ? null : Number(budgetRaw)
    if (parsedBudget !== null && (!Number.isFinite(parsedBudget) || parsedBudget < 0)) {
      setError('Yearly budget must be a valid positive number (or leave blank).')
      return
    }

    setSaving(true)
    try {
      const updated = await saveMyProfile({
        fullName: fullName.trim(),
        dateOfBirth: profile?.dateOfBirth ?? null,
        nationality: profile?.nationality ?? null,
        countryOfResidence: profile?.countryOfResidence ?? null,
        phone: profile?.phone ?? null,
        targetCountry: targetCountry.trim(),
        targetDegreeLevel,
        targetField: targetField.trim() || null,
        intendedIntake: intendedIntake.trim() || null,
        yearlyBudget: parsedBudget,
        budgetCurrency: parsedBudget !== null ? budgetCurrency : profile?.budgetCurrency ?? null,
      })
      setSavedProfile(updated)
      onCompleted(updated)
      setStep(3)
    } catch (saveError) {
      setError(getApiErrorMessage(saveError, 'Could not save your setup right now.'))
    } finally {
      setSaving(false)
    }
  }

  return (
    <Card className="border-brand-300/80 bg-card relative overflow-hidden shadow-[0_14px_38px_-20px_rgb(15_23_42/0.18)]">
      <CardHeader className="pb-4">
        <div className="flex items-start justify-between gap-4">
          <div className="space-y-1">
            <Badge tone="brand">
              <SparkleIcon weight="fill" className="size-3" />
              Quick Start Setup · Step {step} of 3
            </Badge>
            <CardTitle className="heading-5 mt-2">
              {step === 1
                ? 'Where do you want to study?'
                : step === 2
                  ? 'Field of study & budget'
                  : 'Your personalized workspace is ready'}
            </CardTitle>
            <CardDescription>
              {step === 1
                ? 'Pick your target destination so PassageAI immediately filters universities, scholarships, and visa checklists for you.'
                : step === 2
                  ? 'Add an approximate budget to unlock Safe / Target / Reach affordability tags. You can skip or change this anytime.'
                  : `Saved for ${savedProfile?.targetCountry ?? targetCountry}. Jump straight into your matches or add scores on your profile.`}
            </CardDescription>
          </div>
          <Button
            type="button"
            variant="ghost"
            size="icon-sm"
            aria-label="Dismiss quick setup"
            onClick={onDismiss}
          >
            <XIcon className="size-4" />
          </Button>
        </div>

        {/* Stepper dots */}
        <div className="mt-4 flex items-center gap-2" aria-hidden>
          {[1, 2, 3].map((index) => (
            <span
              key={index}
              className={cn(
                'h-1.5 flex-1 rounded-full transition-colors',
                step >= index ? 'bg-brand-600' : 'bg-muted',
              )}
            />
          ))}
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        {error ? <Alert variant="destructive">{error}</Alert> : null}

        {step === 1 ? (
          <div className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <FormField label="Full name *" id="onboard-name">
                <Input
                  id="onboard-name"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  placeholder="e.g. Ayesha Rahman"
                />
              </FormField>

              <FormField label="Target country *" id="onboard-country">
                <Select
                  id="onboard-country"
                  value={targetCountry}
                  onChange={(e) => setTargetCountry(e.target.value)}
                >
                  {POPULAR_COUNTRIES.map((country) => (
                    <option key={country} value={country}>
                      {country}
                    </option>
                  ))}
                </Select>
              </FormField>

              <FormField label="Target degree" id="onboard-degree">
                <Select
                  id="onboard-degree"
                  value={targetDegreeLevel}
                  onChange={(e) => setTargetDegreeLevel(e.target.value as DegreeLevel)}
                >
                  {DEGREE_LEVEL_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </Select>
              </FormField>

              <FormField label="Intended intake" id="onboard-intake">
                <Input
                  id="onboard-intake"
                  list="intake-suggestions"
                  value={intendedIntake}
                  onChange={(e) => setIntendedIntake(e.target.value)}
                  placeholder="Fall 2027"
                />
                <datalist id="intake-suggestions">
                  {INTAKE_SUGGESTIONS.map((item) => (
                    <option key={item} value={item} />
                  ))}
                </datalist>
              </FormField>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 pt-2">
              <Button type="button" variant="ghost" size="sm" onClick={onDismiss}>
                Skip for now
              </Button>
              <Button type="button" onClick={handleNextFromStep1}>
                Continue
                <ArrowRightIcon className="size-4" aria-hidden />
              </Button>
            </div>
          </div>
        ) : null}

        {step === 2 ? (
          <form onSubmit={handleSave} className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <FormField label="Target field / major" id="onboard-field">
                <Input
                  id="onboard-field"
                  value={targetField}
                  onChange={(e) => setTargetField(e.target.value)}
                  placeholder="e.g. Computer Science, MBA"
                />
              </FormField>

              <div className="grid grid-cols-[1fr_104px] gap-2">
                <FormField label="Yearly tuition budget" id="onboard-budget">
                  <Input
                    id="onboard-budget"
                    type="number"
                    min="0"
                    step="100"
                    value={yearlyBudget}
                    onChange={(e) => setYearlyBudget(e.target.value)}
                    placeholder="15000 (0 = free)"
                  />
                </FormField>

                <FormField label="Currency" id="onboard-currency">
                  <Select
                    id="onboard-currency"
                    value={budgetCurrency}
                    onChange={(e) => setBudgetCurrency(e.target.value)}
                  >
                    {CURRENCIES.map((code) => (
                      <option key={code} value={code}>
                        {code}
                      </option>
                    ))}
                  </Select>
                </FormField>
              </div>
            </div>

            <div className="bg-sand-50/80 border-border/70 flex flex-wrap items-center justify-between gap-2 rounded-xl border px-3.5 py-2.5 text-xs">
              <span className="text-muted-foreground">
                Have an IELTS, TOEFL, SAT, or GRE score sheet? Auto-fill it locally on your Profile page (zero upload).
              </span>
              <Link to="/profile" className="text-brand-600 font-semibold hover:underline">
                Add scores later
              </Link>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 pt-2">
              <Button
                type="button"
                variant="outline"
                onClick={() => {
                  setError(null)
                  setStep(1)
                }}
              >
                <ArrowLeftIcon className="size-4" aria-hidden />
                Back
              </Button>
              <Button type="submit" disabled={saving}>
                {saving ? (
                  <CircleNotchIcon className="size-4 animate-spin" aria-hidden />
                ) : (
                  <CheckCircleIcon weight="fill" className="size-4" aria-hidden />
                )}
                {saving ? 'Saving setup…' : 'Finish & unlock matches'}
              </Button>
            </div>
          </form>
        ) : null}

        {step === 3 ? (
          <div className="space-y-4">
            <div className="grid gap-3 sm:grid-cols-3">
              <Link
                to="/universities"
                className="card-interactive group flex flex-col gap-2 p-4"
              >
                <GraduationCapIcon weight="duotone" className="text-brand-600 size-6" />
                <p className="title-3">View Safe / Target / Reach</p>
                <p className="caption-2 text-muted-foreground">
                  Browse universities matched to {savedProfile?.targetCountry ?? targetCountry}.
                </p>
              </Link>

              <Link
                to="/scholarships"
                className="card-interactive group flex flex-col gap-2 p-4"
              >
                <CurrencyCircleDollarIcon weight="duotone" className="text-success size-6" />
                <p className="title-3">Matching scholarships</p>
                <p className="caption-2 text-muted-foreground">
                  See open funding and deadlines for your target degree.
                </p>
              </Link>

              <Link
                to="/document-generator"
                className="card-interactive group flex flex-col gap-2 p-4"
              >
                <MagicWandIcon weight="duotone" className="text-indigo-600 size-6" />
                <p className="title-3">Draft SOP with AI</p>
                <p className="caption-2 text-muted-foreground">
                  Stream your first Statement of Purpose tailored to your goal.
                </p>
              </Link>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border/70 pt-3">
              <span className="caption-3 text-muted-foreground inline-flex items-center gap-1.5">
                <GlobeHemisphereWestIcon weight="duotone" className="size-4" />
                Profile completeness updated to {savedProfile?.completionPercent ?? profile?.completionPercent ?? 0}%
              </span>
              <Button type="button" size="sm" variant="outline" onClick={onDismiss}>
                Go to dashboard
              </Button>
            </div>
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}
