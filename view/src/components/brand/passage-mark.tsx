import { cn } from '@/lib/utils'

interface PassageMarkProps {
  className?: string
}

/**
 * The Passage AI mark: a route from one node to another, curving upward. Drawn
 * with currentColor so it inherits the tile or text colour it sits in.
 */
export function PassageMark({ className }: PassageMarkProps) {
  return (
    <span
      aria-hidden
      className={cn(
        'bg-gradient-to-br from-indigo-600 via-brand-600 to-sky-600 text-white shadow-sm shadow-indigo-600/25 inline-flex shrink-0 items-center justify-center rounded-xl',
        className,
      )}
    >
      <svg viewBox="0 0 24 24" fill="none" className="size-[62%]">
        <path
          d="M6.5 18c0-5.2 11-5.4 11-10.5"
          stroke="currentColor"
          strokeWidth="2.6"
          strokeLinecap="round"
        />
        <circle cx="6.5" cy="18" r="2.1" fill="currentColor" />
        <circle cx="17.5" cy="7.2" r="2.1" fill="currentColor" />
      </svg>
    </span>
  )
}
