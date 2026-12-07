import type { ReactNode } from 'react'

import { Badge } from '@/components/ui/badge'
import { formatSalary } from '@/lib/format'
import { degreeLevelLabel } from '@/lib/profile-options'
import type { Occupation } from '@/types/occupation'

const DEMAND_TONE: Record<
  Occupation['demandLevel'],
  'success' | 'brand' | 'neutral'
> = {
  HIGH: 'success',
  MEDIUM: 'brand',
  LOW: 'neutral',
}

interface Row {
  label: string
  render: (occupation: Occupation) => ReactNode
}

const rows: Row[] = [
  { label: 'Country', render: (item) => item.country },
  { label: 'Code', render: (item) => item.code ?? '—' },
  {
    label: 'Demand',
    render: (item) => (
      <Badge tone={DEMAND_TONE[item.demandLevel]}>{item.demandLevel}</Badge>
    ),
  },
  {
    label: 'Average salary',
    render: (item) => formatSalary(item.averageSalary, item.currency),
  },
  {
    label: 'Minimum qualification',
    render: (item) => degreeLevelLabel(item.minQualification),
  },
  {
    label: 'Required skills',
    render: (item) =>
      item.requiredSkills.length > 0 ? item.requiredSkills.join(', ') : '—',
  },
]

export function OccupationCompareTable({
  occupations,
}: {
  occupations: Occupation[]
}) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[520px] border-collapse text-left">
        <thead>
          <tr>
            <th
              scope="col"
              className="caption-3 text-muted-foreground bg-sand-50 sticky left-0 w-40 px-3 py-3"
            >
              Metric
            </th>
            {occupations.map((occupation) => (
              <th
                key={occupation.id}
                scope="col"
                className="title-4 bg-sand-50 min-w-40 px-3 py-3"
              >
                {occupation.title}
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
              {occupations.map((occupation) => (
                <td
                  key={occupation.id}
                  className="body-5 px-3 py-3 align-top"
                >
                  {row.render(occupation)}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
