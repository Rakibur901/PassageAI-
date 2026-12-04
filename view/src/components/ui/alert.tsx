import {
  CheckCircleIcon,
  InfoIcon,
  WarningCircleIcon,
} from '@phosphor-icons/react'
import * as React from 'react'

import { cn } from '@/lib/utils'

type AlertVariant = 'default' | 'success' | 'destructive'

const icons = {
  default: InfoIcon,
  success: CheckCircleIcon,
  destructive: WarningCircleIcon,
} satisfies Record<AlertVariant, React.ComponentType<{ className?: string }>>

const styles: Record<AlertVariant, string> = {
  default: 'border-brand-200 bg-brand-50 text-brand-700',
  success: 'border-success/30 bg-success-soft text-success',
  destructive: 'border-destructive/30 bg-destructive/5 text-destructive',
}

/**
 * Inline message. Calm and specific copy, an icon that matches the tone, and
 * no layout shift: it renders in place of the content it describes.
 */
function Alert({
  className,
  variant = 'default',
  children,
  ...props
}: React.ComponentProps<'div'> & {
  variant?: AlertVariant
}) {
  const Icon = icons[variant]

  return (
    <div
      data-slot="alert"
      role="alert"
      className={cn(
        'flex w-full items-start gap-2.5 rounded-lg border px-4 py-3 text-sm',
        styles[variant],
        className,
      )}
      {...props}
    >
      <Icon aria-hidden className="mt-0.5 size-4 shrink-0" />
      <div className="min-w-0 flex-1">{children}</div>
    </div>
  )
}

export { Alert }
