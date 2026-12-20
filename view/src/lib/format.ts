export function formatMonthYear(value: string): string {
  const [year, month] = value.split('-')
  const date = new Date(Number(year), Number(month) - 1, 1)
  return date.toLocaleDateString(undefined, { month: 'short', year: 'numeric' })
}

export function formatDateRange(start: string, end: string | null): string {
  return `${formatMonthYear(start)} – ${end ? formatMonthYear(end) : 'Present'}`
}

/** Calendar date from an ISO `yyyy-mm-dd` value, without timezone drift. */
export function formatDate(value: string): string {
  const [year, month, day] = value.split('-').map(Number)
  return new Date(year, month - 1, day).toLocaleDateString(undefined, {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  })
}

/** File size in the largest sensible unit, e.g. `248 KB` or `3.4 MB`. */export function formatFileSize(bytes: number): string {
  if (bytes < 1024) {
    return `${bytes} B`
  }
  const units = ['KB', 'MB', 'GB']
  let value = bytes / 1024
  let unitIndex = 0
  while (value >= 1024 && unitIndex < units.length - 1) {
    value /= 1024
    unitIndex += 1
  }
  const rounded = value >= 10 ? Math.round(value) : Math.round(value * 10) / 10
  return `${rounded} ${units[unitIndex]}`
}

/** Salary shown with its currency; falls back gracefully on bad codes. */
export function formatSalary(
  amount: number | null,
  currency: string | null,
): string {
  return formatMoney(amount, currency)
}

/** Any money amount (salary, tuition, budget) with its currency. */
export function formatMoney(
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

/** Money with cents, used where estimates need exact decimal amounts. */
export function formatMoneyPrecise(
  amount: number | null,
  currency: string | null,
): string {
  if (amount === null) {
    return 'Not reported'
  }
  const options: Intl.NumberFormatOptions = {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }
  if (!currency) {
    return amount.toLocaleString(undefined, options)
  }
  try {
    return new Intl.NumberFormat(undefined, {
      style: 'currency',
      currency,
      ...options,
    }).format(amount)
  } catch {
    return `${currency} ${amount.toLocaleString(undefined, options)}`
  }
}

/** Local date and time for an ISO instant, e.g. `Tue, 12 Jan 2027, 10:30`. */
export function formatDateTime(instant: string): string {
  return new Date(instant).toLocaleString(undefined, {
    weekday: 'short',
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

/**
 * ISO instant → the `yyyy-mm-ddThh:mm` value a `datetime-local` input expects,
 * in the browser's own timezone.
 */
export function toDateTimeInput(instant: string): string {
  const date = new Date(instant)
  const pad = (value: number) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`
}

/** `datetime-local` input value → ISO instant for the backend. */
export function fromDateTimeInput(value: string): string {
  return new Date(value).toISOString()
}
