import * as React from 'react'

import { cn } from '@/lib/utils'

/** Textarea. Mirrors Input so the two never drift apart. */
function Textarea({ className, ...props }: React.ComponentProps<'textarea'>) {
  return (
    <textarea
      data-slot="textarea"
      className={cn(
        'border-input placeholder:text-muted-foreground flex min-h-24 w-full rounded-lg border bg-card px-3 py-2 text-sm shadow-xs transition-[color,box-shadow,border-color] duration-300 ease-brand outline-none',
        'hover:border-brand-200',
        'focus-visible:border-brand-500 focus-visible:ring-2 focus-visible:ring-brand-500/20',
        'aria-invalid:border-destructive aria-invalid:ring-destructive/15 aria-invalid:ring-2',
        'disabled:cursor-not-allowed disabled:opacity-50',
        className,
      )}
      {...props}
    />
  )
}

export { Textarea }
