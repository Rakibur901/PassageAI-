import {
  ArrowRightIcon,
  BookmarkSimpleIcon,
  MapPinIcon,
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
import { formatMoney } from '@/lib/format'
import type { UniversitySummary } from '@/types/university'

interface UniversityCardProps {
  university: UniversitySummary
  isSelected: boolean
  compareDisabled: boolean
  isShortlisted: boolean
  onToggleCompare: () => void
  onToggleShortlist: () => void
  onOpen: () => void
}

export function UniversityCard({
  university,
  isSelected,
  compareDisabled,
  isShortlisted,
  onToggleCompare,
  onToggleShortlist,
  onOpen,
}: UniversityCardProps) {
  return (
    <Card className="justify-between">
      <CardHeader>
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 space-y-1">
            <CardTitle className="text-balance">{university.name}</CardTitle>
            <CardDescription className="flex items-center gap-1.5">
              <MapPinIcon className="size-3.5 shrink-0" aria-hidden />
              {university.city}, {university.country}
            </CardDescription>
          </div>
          {university.ranking !== null ? (
            <Badge tone="brand">#{university.ranking}</Badge>
          ) : null}
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        <p className="body-6 text-muted-foreground line-clamp-2">
          {university.description ?? 'No description has been added yet.'}
        </p>

        <dl className="grid grid-cols-2 gap-3 border-t border-border/70 pt-3">
          <div className="space-y-0.5">
            <dt className="caption-4 text-muted-foreground">Programmes</dt>
            <dd className="title-4">
              {university.programCount === 1
                ? '1 programme'
                : `${university.programCount} programmes`}
            </dd>
          </div>
          <div className="space-y-0.5">
            <dt className="caption-4 text-muted-foreground">From</dt>
            <dd className="title-4">
              {formatMoney(
                university.minTuitionPerYear,
                university.tuitionCurrency,
              )}
              {university.minTuitionPerYear !== null ? ' / year' : null}
            </dd>
          </div>
        </dl>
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
                ? `Remove ${university.name} from your shortlist`
                : `Add ${university.name} to your shortlist`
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
