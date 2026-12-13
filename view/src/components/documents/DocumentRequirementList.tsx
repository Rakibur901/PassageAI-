import { CheckCircleIcon, MinusCircleIcon, XCircleIcon } from '@phosphor-icons/react'

import { documentTypeLabel } from '@/lib/document-options'
import { cn } from '@/lib/utils'
import type { RequiredDocumentStatus } from '@/types/document'

/**
 * One row per required document type for the selected application (F10). The
 * backend decides `satisfied`; this component only presents it and the reason.
 */
export function DocumentRequirementList({
  requirements,
}: {
  requirements: RequiredDocumentStatus[]
}) {
  return (
    <ul className="space-y-2">
      {requirements.map((requirement) => {
        const Tone = requirement.satisfied ? CheckCircleIcon : MinusCircleIcon
        return (
          <li
            key={requirement.type}
            className={cn(
              'flex items-start gap-3 rounded-xl border p-4',
              requirement.satisfied
                ? 'border-success/30 bg-success-soft/60'
                : 'border-border/80 bg-card',
            )}
          >
            <span
              className={cn(
                'mt-0.5 flex size-6 shrink-0 items-center justify-center rounded-full',
                requirement.satisfied
                  ? 'text-success'
                  : 'text-muted-foreground',
              )}
            >
              <Tone className="size-5" weight="fill" aria-hidden />
            </span>
            <div className="min-w-0 flex-1 space-y-0.5">
              <div className="flex flex-wrap items-center gap-2">
                <p className="title-4">{documentTypeLabel(requirement.type)}</p>
                {requirement.satisfied && requirement.fileName ? (
                  <span className="caption-3 text-muted-foreground truncate">
                    {requirement.fileName}
                  </span>
                ) : null}
              </div>
              <p className="caption-2 text-muted-foreground">{requirement.note}</p>
            </div>
          </li>
        )
      })}
    </ul>
  )
}

/** Shown when the destination country has no `VisaRequirement` row yet. */
export function NoRequirementHint({ country }: { country: string | null }) {
  return (
    <div className="bg-sand-50 flex items-start gap-3 rounded-xl border border-dashed border-border/70 p-4">
      <span className="text-muted-foreground mt-0.5 flex size-6 shrink-0 items-center justify-center">
        <XCircleIcon className="size-5" aria-hidden />
      </span>
      <div className="space-y-1">
        <p className="title-4">No visa requirement on file</p>
        <p className="caption-2 text-muted-foreground">
          {country ? `Passage AI has no document list for ${country} yet.` : 'This application has no destination country.'}{' '}
          Your documents are still checked one by one below.
        </p>
      </div>
    </div>
  )
}
