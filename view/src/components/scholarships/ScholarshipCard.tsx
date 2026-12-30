import {
  ArrowRightIcon,
  BookmarkSimpleIcon,
  CalendarBlankIcon,
  MapPinIcon,
  SparkleIcon,
} from '@phosphor-icons/react'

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
import type { FitResult } from '@/lib/fit-score'
import { formatDate, formatMoney } from '@/lib/format'
import { fundingTypeLabel } from '@/lib/profile-options'
import type { Scholarship } from '@/types/scholarship'

interface ScholarshipCardProps {
  scholarship: Scholarship
  fit?: FitResult | null
  isSelected: boolean
  compareDisabled: boolean
  isShortlisted: boolean
  onToggleCompare: () => void
  onToggleShortlist: () => void
  onOpen: () => void
}

function deadlineHint(scholarship: Scholarship): string | null {
  if (!scholarship.open) {
    return `Closed on ${formatDate(scholarship.deadline)}`
  }
  if (scholarship.closingSoon) {
    return scholarship.daysUntilDeadline === 0
      ? 'Closes today'
      : `Closes in ${scholarship.daysUntilDeadline} ${
          scholarship.daysUntilDeadline === 1 ? 'day' : 'days'
        }`
  }
  return null
}

export function ScholarshipCard({
  scholarship,
  fit,
  isSelected,
  compareDisabled,
  isShortlisted,
  onToggleCompare,
  onToggleShortlist,
  onOpen,
}: ScholarshipCardProps) {
  const hint = deadlineHint(scholarship)

  return (
    <Card className="justify-between">
      <CardHeader>
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 space-y-1">
            <CardTitle className="text-balance">{scholarship.name}</CardTitle>
            <CardDescription className="line-clamp-1">
              {scholarship.provider}
            </CardDescription>
          </div>
          <Badge tone={scholarship.open ? 'brand' : 'neutral'}>
            {fundingTypeLabel(scholarship.fundingType)}
          </Badge>
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        {fit ? (
          <div className="flex flex-wrap items-center gap-1.5">
            <Badge tone={fit.tone}>
              <SparkleIcon weight="fill" className="size-3" />
              {fit.label}
            </Badge>
            {fit.reasons.slice(0, 2).map((reason) => (
              <span key={reason} className="caption-5 text-muted-foreground">
                · {reason}
              </span>
            ))}
          </div>
        ) : null}

        <p className="caption-2 text-muted-foreground flex items-center gap-1.5">
          <MapPinIcon className="size-3.5 shrink-0" aria-hidden />
          {scholarship.country}
          {scholarship.universityName
            ? ` · ${scholarship.universityName}`
            : ' · Open nationally'}
        </p>

        <dl className="grid grid-cols-2 gap-3 border-t border-border/70 pt-3">
          <div className="space-y-0.5">
            <dt className="caption-4 text-muted-foreground">Award</dt>
            <dd className="title-4">
              {formatMoney(scholarship.amount, scholarship.currency)}
            </dd>
          </div>
          <div className="space-y-0.5">
            <dt className="caption-4 text-muted-foreground">Deadline</dt>
            <dd className="title-4 flex items-center gap-1.5">
              <CalendarBlankIcon className="size-4" aria-hidden />
              {formatDate(scholarship.deadline)}
            </dd>
          </div>
        </dl>

        {scholarship.eligibility ? (
          <p className="body-6 text-muted-foreground line-clamp-2">
            {scholarship.eligibility}
          </p>
        ) : null}

        {hint ? (
          <Badge tone={scholarship.closingSoon ? 'warning' : 'neutral'}>
            {hint}
          </Badge>
        ) : null}
      </CardContent>

      <CardFooter className="flex-wrap justify-between gap-2">
        <div className="flex items-center gap-3">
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
          <Button
            type="button"
            variant="ghost"
            size="icon-sm"
            aria-label={
              isShortlisted
                ? `Remove ${scholarship.name} from your shortlist`
                : `Add ${scholarship.name} to your shortlist`
            }
            aria-pressed={isShortlisted}
            onClick={onToggleShortlist}
          >
            <BookmarkSimpleIcon
              weight={isShortlisted ? 'fill' : 'regular'}
              className={isShortlisted ? 'text-brand-600' : undefined}
            />
          </Button>
        </div>
        <Button variant="outline" size="sm" onClick={onOpen}>
          Details
          <ArrowRightIcon className="size-4" aria-hidden />
        </Button>
      </CardFooter>
    </Card>
  )
}
