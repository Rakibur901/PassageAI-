export function formatMonthYear(value: string): string {
  const [year, month] = value.split('-')
  const date = new Date(Number(year), Number(month) - 1, 1)
  return date.toLocaleDateString(undefined, { month: 'short', year: 'numeric' })
}

export function formatDateRange(start: string, end: string | null): string {
  return `${formatMonthYear(start)} – ${end ? formatMonthYear(end) : 'Present'}`
}

/** Salary shown with its currency; falls back gracefully on bad codes. */
export function formatSalary(
  amount: number | null,
  currency: string | null,
): string {
  if (amount === null) {
    return 'Not reported'
  }
  if (!currency) {
    return amount.toLocaleString(undefined, { maximumFractionDigits: 0 })
  }
  try {
    return new Intl.NumberFormat(undefined, {
      style: 'currency',
      currency,
      maximumFractionDigits: 0,
    }).format(amount)
  } catch {
    return `${currency} ${amount.toLocaleString(undefined, { maximumFractionDigits: 0 })}`
  }
}
