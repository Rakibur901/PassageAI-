import { ArrowRightIcon } from '@phosphor-icons/react'

import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import { formatSalary } from '@/lib/format'
import { degreeLevelLabel } from '@/lib/profile-options'
import type { Occupation } from '@/types/occupation'

const DEMAND_TONE: Record<
  Occupation['demandLevel'],
  'success' | 'brand' | 'neutral'
> = {
  HIGH: 'success',
  MEDIUM: 'brand',
  LOW: 'neutral',
}

const DEMAND_LABEL: Record<Occupation['demandLevel'], string> = {
  HIGH: 'High demand',
  MEDIUM: 'Medium demand',
  LOW: 'Lower demand',
}

interface OccupationCardProps {
  occupation: Occupation
  isSelected: boolean
  compareDisabled: boolean
  onToggleCompare: () => void
  onOpen: () => void
}

export function OccupationCard({
  occupation,
  isSelected,
  compareDisabled,
  onToggleCompare,
  onOpen,
}: OccupationCardProps) {
  const skills = occupation.requiredSkills
  const visibleSkills = skills.slice(0, 4)
  const hiddenCount = skills.length - visibleSkills.length

  return (
    <Card className="justify-between">
      <CardHeader>
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 space-y-1">
            <CardTitle className="text-balance">{occupation.title}</CardTitle>
            <CardDescription>
              {occupation.country}
              {occupation.code ? ` · ${occupation.code}` : ''}
            </CardDescription>
          </div>
          <Badge tone={DEMAND_TONE[occupation.demandLevel]}>
            {DEMAND_LABEL[occupation.demandLevel]}
          </Badge>
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        <p className="body-6 text-muted-foreground line-clamp-2">
          {occupation.description ?? 'No description has been added yet.'}
        </p>

        {visibleSkills.length > 0 ? (
          <div className="flex flex-wrap gap-1.5">
            {visibleSkills.map((skill) => (
              <Badge key={skill} tone="neutral">
                {skill}
              </Badge>
            ))}
            {hiddenCount > 0 ? (
              <Badge tone="neutral">+{hiddenCount} more</Badge>
            ) : null}
          </div>
        ) : null}

        <dl className="grid grid-cols-2 gap-3 border-t border-border/70 pt-3">
          <div className="space-y-0.5">
            <dt className="caption-4 text-muted-foreground">Average salary</dt>
            <dd className="title-4">
              {formatSalary(occupation.averageSalary, occupation.currency)}
            </dd>
          </div>
          <div className="space-y-0.5">
            <dt className="caption-4 text-muted-foreground">
              Minimum qualification
            </dt>
            <dd className="title-4">
              {degreeLevelLabel(occupation.minQualification)}
            </dd>
          </div>
        </dl>
      </CardContent>

      <CardFooter className="flex-wrap justify-between gap-2">
        <label className="flex items-center gap-2 text-sm">
          <input
            type="checkbox"
            checked={isSelected}
            disabled={compareDisabled}
            onChange={onToggleCompare}
            className="accent-brand-600 size-4"
          />
          Compare
        </label>
        <Button variant="outline" size="sm" onClick={onOpen}>
          Details
          <ArrowRightIcon className="size-4" aria-hidden />
        </Button>
      </CardFooter>
    </Card>
  )
}
