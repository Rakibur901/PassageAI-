import { Link } from 'react-router-dom'

import { PassageMark } from '@/components/brand/passage-mark'
import { cn } from '@/lib/utils'

interface LogoProps {
  to?: string
  className?: string
  markClassName?: string
}

/** Brand lockup: the mark plus the Passage AI wordmark. */
export function Logo({ to = '/', className, markClassName }: LogoProps) {
  return (
    <Link
      to={to}
      className={cn(
        'group inline-flex items-center gap-2.5 rounded-lg',
        'outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
        className,
      )}
    >
      <PassageMark
        className={cn(
          'size-8 transition-transform duration-300 ease-brand group-hover:-rotate-6',
          markClassName,
        )}
      />
      <span className="heading-6 text-foreground">
        Passage<span className="text-primary">AI</span>
      </span>
    </Link>
  )
}
