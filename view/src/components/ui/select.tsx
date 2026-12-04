import { CaretDownIcon } from '@phosphor-icons/react'
import * as React from 'react'

import { cn } from '@/lib/utils'

/** Native select with a styled caret. Keeps mobile pickers intact. */
function Select({
  className,
  children,
  ...props
}: React.ComponentProps<'select'>) {
  return (
    <div className="relative">
      <select
        data-slot="select"
        className={cn(
          'border-input flex h-10 w-full min-w-0 appearance-none rounded-lg border bg-card px-3 py-2 pr-9 text-sm shadow-xs transition-[color,box-shadow,border-color] duration-300 ease-brand outline-none',
          'hover:border-brand-200',
          'focus-visible:border-brand-500 focus-visible:ring-2 focus-visible:ring-brand-500/20',
          'aria-invalid:border-destructive aria-invalid:ring-destructive/15 aria-invalid:ring-2',
          'disabled:pointer-events-none disabled:cursor-not-allowed disabled:opacity-50',
          className,
        )}
        {...props}
      >
        {children}
      </select>
      <CaretDownIcon
        aria-hidden
        weight="bold"
        className="text-muted-foreground pointer-events-none absolute top-1/2 right-3 size-4 -translate-y-1/2"
      />
    </div>
  )
}

export { Select }
