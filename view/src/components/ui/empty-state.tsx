import type { ReactNode } from 'react'

import { cn } from '@/lib/utils'

interface EmptyStateProps {
  icon?: ReactNode
  title: string
  description: string
  action?: ReactNode
  className?: string
}

/**
 * Composed empty view, never a blank panel (DESIGN.md, B9). Explains what is
 * missing and offers the next step.
 */
export function EmptyState({
  icon,
  title,
  description,
  action,
  className,
}: EmptyStateProps) {
  return (
    <div
      className={cn(
        'border-border/70 bg-sand-50 flex flex-col items-start gap-3 rounded-lg border border-dashed p-6 sm:flex-row sm:items-center sm:justify-between',
        className,
      )}
    >
      <div className="flex items-start gap-3">
        {icon ? (
          <span className="bg-brand-50 text-brand-600 flex size-9 shrink-0 items-center justify-center rounded-lg [&_svg]:size-5">
            {icon}
          </span>
        ) : null}
        <div className="space-y-1">
          <p className="title-4 text-foreground">{title}</p>
          <p className="caption-2 text-muted-foreground max-w-prose">
            {description}
          </p>
        </div>
      </div>
      {action ? <div className="shrink-0">{action}</div> : null}
    </div>
  )
}
