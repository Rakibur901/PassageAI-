import type { ReactNode } from 'react'

import { formatMoney } from '@/lib/format'
import type { UniversityDetail } from '@/types/university'

function programmesLabel(count: number): string {
  return count === 1 ? '1 programme' : `${count} programmes`
}

interface Row {
  label: string
  render: (university: UniversityDetail) => ReactNode
}

const rows: Row[] = [
  { label: 'Country', render: (university) => university.country },
  { label: 'City', render: (university) => university.city },
  {
    label: 'Ranking',
    render: (university) =>
      university.ranking === null ? 'Not ranked' : `#${university.ranking}`,
  },
  {
    label: 'Programmes',
    render: (university) => programmesLabel(university.programCount),
  },
  {
    label: 'From tuition',
    render: (university) =>
      `${formatMoney(
        university.minTuitionPerYear,
        university.tuitionCurrency,
      )}${university.minTuitionPerYear !== null ? ' / year' : ''}`,
  },
  {
    label: 'Website',
    render: (university) =>
      university.website ? (
        <a
          href={university.website}
          target="_blank"
          rel="noreferrer"
          className="text-brand-700 underline underline-offset-2"
        >
          Visit site
        </a>
      ) : (
        '—'
      ),
  },
]

export function UniversityCompareTable({
  universities,
}: {
  universities: UniversityDetail[]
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
            {universities.map((university) => (
              <th
                key={university.id}
                scope="col"
                className="title-4 bg-sand-50 min-w-40 px-3 py-3"
              >
                {university.name}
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
              {universities.map((university) => (
                <td
                  key={university.id}
                  className="body-5 px-3 py-3 align-top"
                >
                  {row.render(university)}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
