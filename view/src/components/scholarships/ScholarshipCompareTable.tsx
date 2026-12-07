import type { ReactNode } from 'react'

import { formatDate, formatMoney } from '@/lib/format'
import { degreeLevelLabel, fundingTypeLabel } from '@/lib/profile-options'
import type { Scholarship } from '@/types/scholarship'

interface Row {
  label: string
  render: (scholarship: Scholarship) => ReactNode
}

const rows: Row[] = [
  { label: 'Provider', render: (scholarship) => scholarship.provider },
  { label: 'Country', render: (scholarship) => scholarship.country },
  {
    label: 'University',
    render: (scholarship) => scholarship.universityName ?? 'Open nationally',
  },
  {
    label: 'Funding',
    render: (scholarship) => fundingTypeLabel(scholarship.fundingType),
  },
  {
    label: 'Award',
    render: (scholarship) =>
      formatMoney(scholarship.amount, scholarship.currency),
  },
  {
    label: 'Degree level',
    render: (scholarship) => degreeLevelLabel(scholarship.degreeLevel),
  },
  {
    label: 'Deadline',
    render: (scholarship) => (
      <span className="space-y-0.5">
        <span className="block">{formatDate(scholarship.deadline)}</span>
        {!scholarship.open ? (
          <span className="caption-3 text-muted-foreground">Closed</span>
        ) : scholarship.closingSoon ? (
          <span className="caption-3 text-destructive">
            Closes in {scholarship.daysUntilDeadline}{' '}
            {scholarship.daysUntilDeadline === 1 ? 'day' : 'days'}
          </span>
        ) : null}
      </span>
    ),
  },
  {
    label: 'Eligibility',
    render: (scholarship) => scholarship.eligibility ?? '—',
  },
  {
    label: 'Apply',
    render: (scholarship) =>
      scholarship.link ? (
        <a
          href={scholarship.link}
          target="_blank"
          rel="noreferrer"
          className="text-brand-700 underline underline-offset-2"
        >
          Application page
        </a>
      ) : (
        '—'
      ),
  },
]

export function ScholarshipCompareTable({
  scholarships,
}: {
  scholarships: Scholarship[]
}) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[560px] border-collapse text-left">
        <thead>
          <tr>
            <th
              scope="col"
              className="caption-3 text-muted-foreground bg-sand-50 sticky left-0 w-36 px-3 py-3"
            >
              Metric
            </th>
            {scholarships.map((scholarship) => (
              <th
                key={scholarship.id}
                scope="col"
                className="title-4 bg-sand-50 min-w-44 px-3 py-3"
              >
                {scholarship.name}
                <span className="caption-3 text-muted-foreground block font-normal">
                  {scholarship.provider}
                </span>
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.label} className="border-t border-border/70">
              <th
                scope="row"
                className="caption-2 text-muted-foreground sticky left-0 bg-card px-3 py-3 font-normal"
              >
                {row.label}
              </th>
              {scholarships.map((scholarship) => (
                <td
                  key={scholarship.id}
                  className="body-5 px-3 py-3 align-top"
                >
                  {row.render(scholarship)}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
