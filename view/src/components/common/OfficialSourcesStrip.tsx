import { ArrowSquareOutIcon, ShieldCheckIcon } from '@phosphor-icons/react'
import { useState } from 'react'

import { Button } from '@/components/ui/button'
import { OFFICIAL_COUNTRY_SOURCES } from '@/lib/official-sources'

export function OfficialSourcesStrip({
  label = 'Grounded in official government visa & scholarship frameworks for 17 countries.',
}: {
  label?: string
}) {
  const [expanded, setExpanded] = useState(false)

  return (
    <div className="bg-card rounded-xl border border-border/80 p-3.5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2 text-sm">
          <ShieldCheckIcon
            weight="duotone"
            className="text-success size-4 shrink-0"
            aria-hidden
          />
          <span className="caption-2 text-muted-foreground">{label}</span>
        </div>
        <Button
          type="button"
          variant="ghost"
          size="sm"
          aria-expanded={expanded}
          onClick={() => setExpanded((open) => !open)}
        >
          {expanded ? 'Hide official portals' : 'Verify official portals'}
        </Button>
      </div>

      {expanded ? (
        <ul className="mt-3 grid gap-2 border-t border-border/70 pt-3 sm:grid-cols-2 lg:grid-cols-3">
          {OFFICIAL_COUNTRY_SOURCES.map((source) => (
            <li
              key={source.country}
              className="bg-sand-50/70 flex items-center justify-between gap-2 rounded-lg border border-border/60 px-3 py-2"
            >
              <div className="min-w-0">
                <p className="title-5 truncate">{source.country}</p>
                <p className="caption-5 text-muted-foreground truncate">
                  {source.visaName} · {source.authority}
                </p>
              </div>
              <div className="flex shrink-0 items-center gap-2">
                <a
                  href={source.portalUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="text-brand-600 hover:text-brand-700 inline-flex items-center gap-0.5 text-xs font-medium underline-offset-2 hover:underline"
                >
                  Visa
                  <ArrowSquareOutIcon className="size-3" aria-hidden />
                </a>
                <a
                  href={source.scholarshipUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="text-muted-foreground hover:text-foreground inline-flex items-center gap-0.5 text-xs font-medium underline-offset-2 hover:underline"
                >
                  Grant
                  <ArrowSquareOutIcon className="size-3" aria-hidden />
                </a>
              </div>
            </li>
          ))}
        </ul>
      ) : null}
    </div>
  )
}
