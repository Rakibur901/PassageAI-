import {
  CheckCircleIcon,
  InfoIcon,
  WarningCircleIcon,
  XIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'

import { cn } from '@/lib/utils'

export type ToastTone = 'success' | 'info' | 'error'

export interface ToastInput {
  message: string
  detail?: string
  tone?: ToastTone
}

interface ToastItem extends ToastInput {
  id: number
  tone: ToastTone
}

const TOAST_EVENT = 'PassageAI:toast'
const AUTO_DISMISS_MS = 3_600
const MAX_VISIBLE = 4

let nextToastId = 1

/** Trigger a floating pop-up notification anywhere in the app. */
export function showToast(input: ToastInput): void {
  if (typeof window === 'undefined') {
    return
  }
  window.dispatchEvent(new CustomEvent<ToastInput>(TOAST_EVENT, { detail: input }))
}

function ToastIcon({ tone }: { tone: ToastTone }) {
  if (tone === 'error') {
    return <WarningCircleIcon weight="fill" className="text-destructive size-5 shrink-0" aria-hidden />
  }
  if (tone === 'info') {
    return <InfoIcon weight="fill" className="text-brand-600 size-5 shrink-0" aria-hidden />
  }
  return <CheckCircleIcon weight="fill" className="text-success size-5 shrink-0" aria-hidden />
}

export function ToastViewport() {
  const [toasts, setToasts] = useState<ToastItem[]>([])

  useEffect(() => {
    const timers = new Map<number, number>()

    function dismiss(id: number) {
      const timer = timers.get(id)
      if (timer !== undefined) {
        window.clearTimeout(timer)
        timers.delete(id)
      }
      setToasts((current) => current.filter((item) => item.id !== id))
    }

    function handleToast(event: Event) {
      const detail = (event as CustomEvent<ToastInput>).detail
      if (!detail?.message) {
        return
      }
      const id = nextToastId++
      const item: ToastItem = {
        id,
        message: detail.message,
        detail: detail.detail,
        tone: detail.tone ?? 'success',
      }

      setToasts((current) => [...current.slice(-(MAX_VISIBLE - 1)), item])
      const timer = window.setTimeout(() => dismiss(id), AUTO_DISMISS_MS)
      timers.set(id, timer)
    }

    window.addEventListener(TOAST_EVENT, handleToast)
    return () => {
      window.removeEventListener(TOAST_EVENT, handleToast)
      timers.forEach((timer) => window.clearTimeout(timer))
      timers.clear()
    }
  }, [])

  if (toasts.length === 0) {
    return null
  }

  return (
    <div
      aria-live="polite"
      aria-label="Notifications"
      className="pointer-events-none fixed top-20 right-4 z-50 flex w-[min(22rem,calc(100vw-2rem))] flex-col gap-2 print:hidden"
    >
      {toasts.map((toast) => (
        <div
          key={toast.id}
          role="status"
          className={cn(
            'pointer-events-auto bg-card/95 flex items-start gap-2.5 rounded-xl border p-3.5 shadow-lg backdrop-blur-md transition-all duration-200',
            toast.tone === 'error'
              ? 'border-destructive/40'
              : toast.tone === 'info'
                ? 'border-brand-200/80'
                : 'border-success/35',
          )}
        >
          <ToastIcon tone={toast.tone} />
          <div className="min-w-0 flex-1 space-y-0.5">
            <p className="title-5">{toast.message}</p>
            {toast.detail ? (
              <p className="caption-5 text-muted-foreground">{toast.detail}</p>
            ) : null}
          </div>
          <button
            type="button"
            aria-label="Dismiss notification"
            onClick={() =>
              setToasts((current) => current.filter((item) => item.id !== toast.id))
            }
            className="text-muted-foreground hover:text-foreground -mt-0.5 -mr-1 rounded-md p-1 transition-colors"
          >
            <XIcon className="size-3.5" aria-hidden />
          </button>
        </div>
      ))}
    </div>
  )
}
