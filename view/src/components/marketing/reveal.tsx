import type * as React from 'react'

import { useScrollReveal } from '@/hooks/useScrollReveal'
import { cn } from '@/lib/utils'

interface RevealProps extends React.ComponentProps<'div'> {
  /** Stagger in milliseconds, applied as transition delay. */
  delay?: number
}

/** Wraps a section so it rises and fades in once, on first view. */
export function Reveal({ className, delay = 0, style, ...props }: RevealProps) {
  const ref = useScrollReveal<HTMLDivElement>()

  return (
    <div
      ref={ref}
      className={cn('reveal', className)}
      style={{ transitionDelay: delay ? `${delay}ms` : undefined, ...style }}
      {...props}
    />
  )
}
