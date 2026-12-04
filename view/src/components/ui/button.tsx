import { Slot } from '@radix-ui/react-slot'
import { cva, type VariantProps } from 'class-variance-authority'
import * as React from 'react'

import { cn } from '@/lib/utils'

/**
 * Button. Text uses the Button styles from DESIGN.md and the single brand
 * motion curve. Main buttons carry 8px vertical and 12px horizontal padding.
 */
const buttonVariants = cva(
  [
    'inline-flex shrink-0 items-center justify-center gap-2 whitespace-nowrap rounded-lg',
    'font-semibold transition-[background-color,color,box-shadow,transform] duration-300 ease-(--ease-brand)',
    'active:scale-[0.98] disabled:pointer-events-none disabled:opacity-50',
    'outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background',
    "[&_svg]:pointer-events-none [&_svg:not([class*='size-'])]:size-4 [&_svg]:shrink-0",
  ],
  {
    variants: {
      variant: {
        default:
          'bg-primary text-primary-foreground shadow-sm hover:bg-brand-700 hover:shadow-md',
        destructive:
          'bg-destructive text-white shadow-sm hover:brightness-95',
        outline:
          'border border-border bg-card text-foreground shadow-xs hover:border-brand-200 hover:bg-brand-50 hover:text-brand-700',
        secondary:
          'bg-secondary text-secondary-foreground hover:bg-sand-200',
        ghost: 'text-foreground hover:bg-brand-50 hover:text-brand-700',
        link: 'text-primary underline-offset-4 hover:underline',
      },
      size: {
        sm: 'h-8 px-2.5 text-sm',
        default: 'h-10 px-3 py-2 text-sm',
        lg: 'h-12 px-5 text-base',
        icon: 'size-10',
        'icon-sm': 'size-8',
      },
    },
    defaultVariants: {
      variant: 'default',
      size: 'default',
    },
  },
)

function Button({
  className,
  variant,
  size,
  asChild = false,
  ...props
}: React.ComponentProps<'button'> &
  VariantProps<typeof buttonVariants> & {
    asChild?: boolean
  }) {
  const Comp = asChild ? Slot : 'button'

  return (
    <Comp
      data-slot="button"
      className={cn(buttonVariants({ variant, size, className }))}
      {...props}
    />
  )
}

export { Button, buttonVariants }
