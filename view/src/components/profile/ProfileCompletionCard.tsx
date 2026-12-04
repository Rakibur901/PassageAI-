import {
  CheckCircleIcon,
  CircleIcon,
  GraduationCapIcon,
  TranslateIcon,
  UserCircleIcon,
  BriefcaseIcon,
} from '@phosphor-icons/react'

import { Badge } from '@/components/ui/badge'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import { Progress } from '@/components/ui/progress'
import { cn } from '@/lib/utils'
import type { ApplicantProfile } from '@/types/applicant'

interface ProfileCompletionCardProps {
  profile: ApplicantProfile | null
}

const PERSONAL_FIELDS = 10

function filledPersonalFields(profile: ApplicantProfile | null): number {
  if (!profile) {
    return 0
  }
  const checks = [
    Boolean(profile.fullName),
    Boolean(profile.dateOfBirth),
    Boolean(profile.nationality),
    Boolean(profile.countryOfResidence),
    Boolean(profile.phone),
    Boolean(profile.targetCountry),
    Boolean(profile.targetDegreeLevel),
    Boolean(profile.targetField),
    Boolean(profile.intendedIntake),
    profile.yearlyBudget !== null,
  ]
  return checks.filter(Boolean).length
}

interface ChecklistRowProps {
  icon: React.ComponentType<{ className?: string }>
  label: string
  detail: string
  done: boolean
}

function ChecklistRow({ icon: Icon, label, detail, done }: ChecklistRowProps) {
  return (
    <li className="flex items-center gap-3 py-2.5">
      <span
        className={cn(
          'flex size-8 shrink-0 items-center justify-center rounded-lg',
          done ? 'bg-brand-50 text-brand-600' : 'bg-muted text-muted-foreground',
        )}
      >
        <Icon className="size-4" />
      </span>
      <div className="min-w-0 flex-1">
        <p className="title-4 text-foreground">{label}</p>
        <p className="caption-5 text-muted-foreground">{detail}</p>
      </div>
      {done ? (
        <CheckCircleIcon
          weight="fill"
          aria-label="Done"
          className="text-success size-5 shrink-0"
        />
      ) : (
        <CircleIcon
          aria-label="Not done"
          className="text-muted-foreground/60 size-5 shrink-0"
        />
      )}
    </li>
  )
}

export function ProfileCompletionCard({ profile }: ProfileCompletionCardProps) {
  const percent = Math.min(100, Math.max(0, profile?.completionPercent ?? 0))
  const complete = profile?.complete ?? false
  const personal = filledPersonalFields(profile)

  return (
    <Card>
      <CardHeader>
        <div className="flex items-start justify-between gap-3">
          <div className="space-y-1">
            <CardTitle>Profile completion</CardTitle>
            <CardDescription>
              {complete
                ? 'Every section is filled in.'
                : 'Fill in more sections to strengthen your profile.'}
            </CardDescription>
          </div>
          <Badge tone={complete ? 'success' : 'brand'}>
            {complete ? 'Complete' : 'In progress'}
          </Badge>
        </div>
      </CardHeader>

      <CardContent className="space-y-5">
        <div className="flex items-end justify-between gap-3">
          <span className="heading-3 tabular-nums">{percent}%</span>
          <span className="caption-2 text-muted-foreground">of 100%</span>
        </div>

        <Progress value={percent} aria-label="Profile completion" />

        <ul className="divide-border/60 divide-y">
          <ChecklistRow
            icon={UserCircleIcon}
            label="Personal details"
            detail={`${personal} of ${PERSONAL_FIELDS} fields`}
            done={personal === PERSONAL_FIELDS}
          />
          <ChecklistRow
            icon={GraduationCapIcon}
            label="Education"
            detail={
              profile && profile.educations.length > 0
                ? `${profile.educations.length} entr${profile.educations.length === 1 ? 'y' : 'ies'}`
                : 'Not added yet'
            }
            done={Boolean(profile && profile.educations.length > 0)}
          />
          <ChecklistRow
            icon={BriefcaseIcon}
            label="Work experience"
            detail={
              profile && profile.workExperiences.length > 0
                ? `${profile.workExperiences.length} entr${profile.workExperiences.length === 1 ? 'y' : 'ies'}`
                : 'Not added yet'
            }
            done={Boolean(profile && profile.workExperiences.length > 0)}
          />
          <ChecklistRow
            icon={TranslateIcon}
            label="Language tests"
            detail={
              profile && profile.languageTests.length > 0
                ? `${profile.languageTests.length} entr${profile.languageTests.length === 1 ? 'y' : 'ies'}`
                : 'Not added yet'
            }
            done={Boolean(profile && profile.languageTests.length > 0)}
          />
        </ul>
      </CardContent>
    </Card>
  )
}
