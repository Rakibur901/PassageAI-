import {
  ArrowRightIcon,
  CheckCircleIcon,
  SparkleIcon,
} from '@phosphor-icons/react'
import { Link } from 'react-router-dom'

import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import type { ApplicantProfile } from '@/types/applicant'

interface NextBestActionCardProps {
  profile: ApplicantProfile | null
  applicationCount: number
  documentCount: number
  loading: boolean
  onOpenWizard?: () => void
}

interface ActionPlan {
  badge: string
  title: string
  description: string
  ctaLabel: string
  to?: string
  useWizard?: boolean
  stepIndex: number
}

const MILESTONES = [
  'Profile',
  'Shortlist',
  'Documents',
  'Readiness',
  'Interview',
] as const

function computeNextAction(
  profile: ApplicantProfile | null,
  applicationCount: number,
  documentCount: number,
): ActionPlan {
  if (!profile || !profile.targetCountry) {
    return {
      badge: 'Step 1 of 5',
      title: 'Set your destination, degree, and budget in 60 seconds',
      description:
        'A quick setup unlocks Safe / Target / Reach university matches, scholarship filters, and tailored AI writing.',
      ctaLabel: 'Launch quick setup',
      useWizard: true,
      stepIndex: 0,
    }
  }

  const hasLanguage = (profile.languageTests?.length ?? 0) > 0
  const hasEducation = (profile.educations?.length ?? 0) > 0
  if (!hasEducation || !hasLanguage || profile.completionPercent < 70) {
    return {
      badge: 'Boost your match accuracy',
      title: !hasLanguage
        ? 'Add your IELTS / TOEFL / PTE score (or auto-fill via OCR)'
        : !hasEducation
          ? 'Add your latest degree and GPA'
          : 'Complete the remaining profile details',
      description:
        'Your GPA and test scores power eligibility checks, readiness points, and accurate Safe / Target / Reach bands.',
      ctaLabel: 'Update profile',
      to: '/profile',
      stepIndex: 0,
    }
  }

  if (applicationCount === 0) {
    return {
      badge: 'Step 2 of 5',
      title: `Shortlist programs in ${profile.targetCountry}`,
      description:
        'Filter universities by Safe, Target, and Reach bands, compare up to 4 side by side, and start your first application.',
      ctaLabel: 'Explore universities',
      to: '/universities',
      stepIndex: 1,
    }
  }

  if (documentCount === 0) {
    return {
      badge: 'Step 3 of 5',
      title: 'Track your required documents privately',
      description:
        'Confirm document readiness in your zero-upload checklist without sending sensitive files like passports or NIDs.',
      ctaLabel: 'Open documents',
      to: '/documents',
      stepIndex: 2,
    }
  }

  return {
    badge: 'Stay submission-ready',
    title: 'Review your readiness score & practise a mock visa interview',
    description:
      'Your profile, shortlist, and document checklist are active. Run a live visa interview with speech analytics or draft your SOP.',
    ctaLabel: 'Check readiness',
    to: '/readiness',
    stepIndex: 3,
  }
}

export function NextBestActionCard({
  profile,
  applicationCount,
  documentCount,
  loading,
  onOpenWizard,
}: NextBestActionCardProps) {
  if (loading) {
    return null
  }

  const plan = computeNextAction(profile, applicationCount, documentCount)
  const completedSteps = [
    Boolean(profile && profile.targetCountry && profile.completionPercent >= 70),
    applicationCount > 0,
    documentCount > 0,
    Boolean(profile && applicationCount > 0 && documentCount > 0),
    false,
  ]

  return (
    <div className="bg-brand-50/60 border-brand-200/80 dark:bg-brand-950/20 rounded-2xl border p-5 sm:p-6">
      <div className="flex flex-col gap-5 lg:flex-row lg:items-center lg:justify-between">
        <div className="max-w-2xl space-y-2">
          <div className="flex flex-wrap items-center gap-2">
            <Badge tone="brand">
              <SparkleIcon weight="fill" className="size-3" />
              Next best action · {plan.badge}
            </Badge>
          </div>
          <h2 className="title-1 text-foreground">{plan.title}</h2>
          <p className="body-6 text-muted-foreground">{plan.description}</p>
        </div>

        <div className="flex shrink-0 flex-wrap items-center gap-2.5">
          {plan.useWizard && onOpenWizard ? (
            <Button onClick={onOpenWizard}>
              {plan.ctaLabel}
              <ArrowRightIcon className="size-4" aria-hidden />
            </Button>
          ) : plan.to ? (
            <Button asChild>
              <Link to={plan.to}>
                {plan.ctaLabel}
                <ArrowRightIcon className="size-4" aria-hidden />
              </Link>
            </Button>
          ) : null}
          {profile && !plan.useWizard && onOpenWizard ? (
            <Button variant="ghost" size="sm" onClick={onOpenWizard}>
              Quick edit goal
            </Button>
          ) : null}
        </div>
      </div>

      {/* 5-stage progress strip */}
      <ol
        aria-label="Study-abroad journey milestones"
        className="mt-5 grid grid-cols-2 gap-2 border-t border-brand-200/60 pt-4 sm:grid-cols-5"
      >
        {MILESTONES.map((label, index) => {
          const done = completedSteps[index]
          const active = !done && index === plan.stepIndex
          return (
            <li
              key={label}
              className={cn(
                'flex items-center gap-2 rounded-lg px-2.5 py-1.5 text-xs font-medium',
                done
                  ? 'bg-success-soft text-success'
                  : active
                    ? 'bg-card text-brand-700 border-brand-300 border shadow-2xs'
                    : 'text-muted-foreground',
              )}
            >
              {done ? (
                <CheckCircleIcon weight="fill" className="size-3.5 shrink-0" />
              ) : (
                <span
                  className={cn(
                    'flex size-4 shrink-0 items-center justify-center rounded-full text-[10px] font-bold',
                    active
                      ? 'bg-brand-600 text-white'
                      : 'bg-muted text-muted-foreground',
                  )}
                >
                  {index + 1}
                </span>
              )}
              <span className="truncate">{label}</span>
            </li>
          )
        })}
      </ol>
    </div>
  )
}
