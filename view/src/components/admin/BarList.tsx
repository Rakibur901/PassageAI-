interface BarListProps {
  title: string
  description: string
  rows: { label: string; value: number }[]
}

/**
 * Horizontal bars for one measure. One series, so one colour and no legend.
 * Every row prints its value, which also makes it readable without the bars.
 */
export function BarList({ title, description, rows }: BarListProps) {
  const highest = Math.max(1, ...rows.map((row) => row.value))
  const total = rows.reduce((sum, row) => sum + row.value, 0)

  return (
    <figure className="bg-card rounded-xl border border-border/80 p-5">
      <figcaption className="space-y-1">
        <p className="title-3">{title}</p>
        <p className="caption-2 text-muted-foreground">{description}</p>
      </figcaption>
      <ul className="mt-4 space-y-1">
        {rows.map((row) => (
          <li
            key={row.label}
            title={`${row.label}: ${row.value} of ${total} (${total === 0 ? 0 : Math.round((row.value / total) * 100)}%)`}
            className="hover:bg-muted grid grid-cols-[7.5rem_1fr_2.5rem] items-center gap-3 rounded-md px-1 py-1.5"
          >
            <span className="caption-2">{row.label}</span>
            <span className="border-border h-3 border-l" aria-hidden>
              <span
                className="bg-brand-600 block h-full rounded-r-[4px]"
                style={{ width: `${(row.value / highest) * 100}%` }}
              />
            </span>
            <span className="title-4 text-right tabular-nums">{row.value}</span>
          </li>
        ))}
      </ul>
    </figure>
  )
}
