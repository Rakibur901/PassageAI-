import { XIcon } from '@phosphor-icons/react'
import {
  useEffect,
  useId,
  useRef,
  type ReactNode,
} from 'react'

import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'

interface DialogProps {
  title: string
  eyebrow?: string
  description?: string
  onClose: () => void
  children: ReactNode
  footer?: ReactNode
  className?: string
}

/**
 * Shared modal used by the search pages. Keeps Escape, backdrop close, focus
 * return and scroll lock in one place (DESIGN.md §9).
 */
export function Dialog({
  title,
  eyebrow,
  description,
  onClose,
  children,
  footer,
  className,
}: DialogProps) {
  const titleId = useId()
  const closeRef = useRef<HTMLButtonElement>(null)
  const restoreRef = useRef<HTMLElement | null>(null)
  const onCloseRef = useRef(onClose)

  useEffect(() => {
    onCloseRef.current = onClose
  })

  useEffect(() => {
    restoreRef.current =
      document.activeElement instanceof HTMLElement
        ? document.activeElement
        : null
    closeRef.current?.focus()

    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        onCloseRef.current()
      }
    }

    window.addEventListener('keydown', handleKeyDown)
    return () => {
      document.body.style.overflow = previousOverflow
      window.removeEventListener('keydown', handleKeyDown)
      restoreRef.current?.focus()
    }
  }, [])

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-foreground/30 backdrop-blur-sm sm:items-center sm:p-6"
      onMouseDown={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        className={cn(
          'bg-card max-h-[92svh] w-full max-w-2xl overflow-y-auto rounded-t-2xl border border-border shadow-2xl sm:rounded-2xl',
          className,
        )}
        onMouseDown={(event) => event.stopPropagation()}
      >
        <div className="bg-card sticky top-0 z-10 flex items-start justify-between gap-4 border-b border-border/70 px-6 py-4">
          <div className="space-y-1">
            {eyebrow ? (
              <p className="caption-3 text-brand-600">{eyebrow}</p>
            ) : null}
            <h2 id={titleId} className="title-1">
              {title}
            </h2>
            {description ? (
              <p className="caption-2 text-muted-foreground">{description}</p>
            ) : null}
          </div>
          <Button
            ref={closeRef}
            type="button"
            variant="ghost"
            size="icon-sm"
            onClick={onClose}
            aria-label="Close dialog"
          >
            <XIcon className="size-4" />
          </Button>
        </div>

        <div className="px-6 py-5">{children}</div>

        {footer ? (
          <div className="bg-card sticky bottom-0 flex flex-wrap items-center justify-end gap-2 border-t border-border/70 px-6 py-4">
            {footer}
          </div>
        ) : null}
      </div>
    </div>
  )
}
