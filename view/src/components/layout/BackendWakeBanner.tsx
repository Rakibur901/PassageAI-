import { CircleNotchIcon, XIcon } from '@phosphor-icons/react'
import { useEffect, useState } from 'react'

import { BACKEND_READY_EVENT, BACKEND_WAKING_EVENT } from '@/api/client'

/**
 * Subtle status bar shown when a free-tier Render instance is waking up or
 * when a safe GET request is automatically retrying. Automatically hides once
 * the API responds.
 */
export function BackendWakeBanner() {
  const [visible, setVisible] = useState(false)
  const [dismissed, setDismissed] = useState(false)

  useEffect(() => {
    function handleWaking() {
      setVisible(true)
    }

    function handleReady() {
      setVisible(false)
      setDismissed(false)
    }

    window.addEventListener(BACKEND_WAKING_EVENT, handleWaking)
    window.addEventListener(BACKEND_READY_EVENT, handleReady)
    return () => {
      window.removeEventListener(BACKEND_WAKING_EVENT, handleWaking)
      window.removeEventListener(BACKEND_READY_EVENT, handleReady)
    }
  }, [])

  if (!visible || dismissed) {
    return null
  }

  return (
    <div
      role="status"
      aria-live="polite"
      className="bg-brand-50 border-brand-200/80 text-foreground fixed right-4 bottom-4 z-50 flex max-w-sm items-start gap-3 rounded-xl border p-3.5 shadow-lg backdrop-blur-md print:hidden"
    >
      <CircleNotchIcon
        className="text-brand-600 mt-0.5 size-4 shrink-0 animate-spin"
        aria-hidden
      />
      <div className="min-w-0 flex-1 space-y-0.5">
        <p className="title-5">Waking up the server…</p>
        <p className="caption-5 text-muted-foreground">
          Free-tier cold starts can take a few seconds. Retrying automatically.
        </p>
      </div>
      <button
        type="button"
        onClick={() => setDismissed(true)}
        aria-label="Dismiss server notice"
        className="text-muted-foreground hover:text-foreground -mt-0.5 -mr-1 rounded-md p-1 transition-colors"
      >
        <XIcon className="size-3.5" aria-hidden />
      </button>
    </div>
  )
}
