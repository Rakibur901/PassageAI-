import * as React from 'react'

import { cn } from '@/lib/utils'

/**
 * Skeleton placeholder. Shape it like the block it replaces so the page does
 * not jump when real content arrives (DESIGN.md, B9).
 */
function Skeleton({ className, ...props }: React.ComponentProps<'div'>) {
  return (
    <div
      data-slot="skeleton"
      aria-hidden
      className={cn('skeleton', className)}
      {...props}
    />
  )
}

export { Skeleton }
