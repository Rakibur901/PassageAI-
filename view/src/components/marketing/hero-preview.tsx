import {
  CalendarCheckIcon,
  CheckCircleIcon,
  FileTextIcon,
  GraduationCapIcon,
  TranslateIcon,
} from '@phosphor-icons/react'

import { Badge } from '@/components/ui/badge'
import { Progress } from '@/components/ui/progress'

/**
 * Product mock for the hero. Built from the real tokens so it reads as the
 * actual workspace rather than a picture of one.
 *
 * A percentage is only passed for signed-in visitors, with their real profile
 * completion. The public landing page shows a neutral header instead, so it
 * never pretends to display someone's profile.
 */
export function HeroPreview({
  profileCompletion,
}: {
  profileCompletion?: number | null
}) {
  const hasCompletion =
    typeof profileCompletion === 'number' && Number.isFinite(profileCompletion)
  const completion = hasCompletion
    ? Math.min(100, Math.max(0, Math.round(profileCompletion)))
    : 0

  return (
    <div className="relative mx-auto w-full max-w-lg">
      <div className="bg-card rounded-2xl border border-border/80 p-6 shadow-[0_24px_60px_-30px_rgb(23_20_60/0.35)]">
        <div className="flex items-start justify-between gap-4">
          {hasCompletion ? (
            <div className="space-y-1">
              <p className="title-4 text-muted-foreground">Profile completion</p>
              <p className="heading-4 text-foreground tabular-nums">
                {completion}%
              </p>
            </div>
          ) : (
            <div className="space-y-1">
              <p className="title-4 text-muted-foreground">A calm workspace</p>
              <p className="heading-5 text-foreground">Every step, one place</p>
            </div>
          )}
          {hasCompletion ? (
            <Badge tone="success">
              <CheckCircleIcon weight="fill" className="size-3.5" />
              On track
            </Badge>
          ) : (
            <Badge tone="neutral">Preview</Badge>
          )}
        </div>

        {hasCompletion ? <Progress value={completion} className="mt-4" /> : null}

        <div className="hairline my-5" />

        <ul className="space-y-3">
          <li className="flex items-center gap-3">
            <span className="bg-brand-50 text-brand-600 flex size-9 shrink-0 items-center justify-center rounded-lg">
              <GraduationCapIcon weight="duotone" className="size-5" />
            </span>
            <div className="min-w-0 flex-1">
              <p className="body-5 text-foreground truncate">
                BRAC University
              </p>
              <p className="caption-2 text-muted-foreground truncate">
                BSc Computer Science · 2022 to 2026
              </p>
            </div>
            <CheckCircleIcon
              weight="fill"
              aria-hidden
              className="text-success size-4 shrink-0"
            />
          </li>

          <li className="flex items-center gap-3">
            <span className="bg-brand-50 text-brand-600 flex size-9 shrink-0 items-center justify-center rounded-lg">
              <TranslateIcon weight="duotone" className="size-5" />
            </span>
            <div className="min-w-0 flex-1">
              <p className="body-5 text-foreground truncate">IELTS 7.5</p>
              <p className="caption-2 text-muted-foreground truncate">
                Valid until August 2027
              </p>
            </div>
            <CheckCircleIcon
              weight="fill"
              aria-hidden
              className="text-success size-4 shrink-0"
            />
          </li>

          <li className="flex items-center gap-3">
            <span className="bg-sand-100 text-muted-foreground flex size-9 shrink-0 items-center justify-center rounded-lg">
              <FileTextIcon weight="duotone" className="size-5" />
            </span>
            <div className="min-w-0 flex-1">
              <p className="body-5 text-foreground truncate">
                Statement of purpose
              </p>
              <p className="caption-2 text-muted-foreground truncate">
                Draft saved · needs review
              </p>
            </div>
          </li>
        </ul>
      </div>

      {/* Floating detail cards, desktop only so mobile stays clean. */}
      <div className="border-border/70 bg-card absolute -bottom-12 -left-6 hidden items-center gap-3 rounded-xl border p-3 shadow-lg sm:flex">
        <span className="bg-brand-50 text-brand-600 flex size-9 items-center justify-center rounded-lg">
          <CalendarCheckIcon weight="duotone" className="size-5" />
        </span>
        <div>
          <p className="caption-4 text-muted-foreground">Next deadline</p>
          <p className="body-5 text-foreground">Chevening · in 14 days</p>
        </div>
      </div>

      <div className="border-border/70 bg-card absolute -top-5 -right-4 hidden items-center gap-2 rounded-full border px-3 py-1.5 shadow-lg sm:flex">
        <span className="bg-success size-2 rounded-full" aria-hidden />
        <span className="caption-3 text-foreground">Draft ready</span>
      </div>
    </div>
  )
}
