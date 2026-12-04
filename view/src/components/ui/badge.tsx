import { cva, type VariantProps } from 'class-variance-authority'
import * as React from 'react'

import { cn } from '@/lib/utils'

/** Small status label. Caption 3 typography, pill shape. */
const badgeVariants = cva(
  'inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 font-semibold whitespace-nowrap',
  {
    variants: {
      tone: {
        brand: 'bg-brand-50 text-brand-700 ring-1 ring-brand-200',
        neutral: 'bg-muted text-muted-foreground ring-1 ring-border',
        success: 'bg-success-soft text-success ring-1 ring-success/30',
        warning: 'bg-destructive/5 text-destructive ring-1 ring-destructive/30',
      },
      size: {
        sm: 'text-xs',
        md: 'px-3 py-1 text-sm',
      },
    },
    defaultVariants: {
      tone: 'brand',
      size: 'sm',
    },
  },
)

function Badge({
  className,
  tone,
  size,
  ...props
}: React.ComponentProps<'span'> & VariantProps<typeof badgeVariants>) {
  return (
    <span
      data-slot="badge"
      className={cn(badgeVariants({ tone, size }), className)}
      {...props}
    />
  )
}

export { Badge, badgeVariants }
