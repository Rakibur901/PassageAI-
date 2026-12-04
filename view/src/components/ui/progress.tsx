import * as React from 'react'

import { cn } from '@/lib/utils'

interface ProgressProps extends React.ComponentProps<'div'> {
  /** Whole number between 0 and 100. */
  value: number
}

/** Completion bar. Animated with transform only, so it stays cheap. */
function Progress({ value, className, ...props }: ProgressProps) {
  const clamped = Math.min(100, Math.max(0, Math.round(value)))

  return (
    <div
      data-slot="progress"
      role="progressbar"
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={clamped}
      className={cn('bg-sand-200 h-2 w-full overflow-hidden rounded-full', className)}
      {...props}
    >
      <div
        className="bg-primary h-full origin-left rounded-full transition-transform duration-500 ease-brand"
        style={{ transform: `scaleX(${clamped / 100})` }}
      />
    </div>
  )
}

export { Progress }
