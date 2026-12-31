import type { TaskRecord } from '@/types/application'
import type { AppointmentRecord } from '@/types/appointment'

function escapeIcsText(value: string): string {
  return value
    .replace(/\\/g, '\\\\')
    .replace(/\r?\n/g, '\\n')
    .replace(/,/g, '\\,')
    .replace(/;/g, '\\;')
}

function formatUtcStamp(date: Date): string {
  return date.toISOString().replace(/[-:]/g, '').replace(/\.\d{3}Z$/, 'Z')
}

function formatDateOnly(isoDate: string): string {
  return isoDate.slice(0, 10).replace(/-/g, '')
}

function nextDayDateOnly(isoDate: string): string {
  const [year, month, day] = isoDate.slice(0, 10).split('-').map(Number)
  const d = new Date(Date.UTC(year ?? 2026, (month ?? 1) - 1, (day ?? 1) + 1))
  const y = d.getUTCFullYear()
  const m = String(d.getUTCMonth() + 1).padStart(2, '0')
  const dy = String(d.getUTCDate()).padStart(2, '0')
  return `${y}${m}${dy}`
}

function slugify(value: string): string {
  return (
    value
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '')
      .slice(0, 48) || 'passageai-calendar'
  )
}

function downloadIcs(filename: string, lines: string[]) {
  const content = lines.join('\r\n') + '\r\n'
  const blob = new Blob([content], { type: 'text/calendar;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = filename.endsWith('.ics') ? filename : `${filename}.ics`
  document.body.appendChild(anchor)
  anchor.click()
  anchor.remove()
  URL.revokeObjectURL(url)
}

function calendarHeader(calName: string): string[] {
  return [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//PassageAI//Study Abroad Planner//EN',
    'CALSCALE:GREGORIAN',
    'METHOD:PUBLISH',
    `X-WR-CALNAME:${escapeIcsText(calName)}`,
  ]
}

export function exportTasksToIcs(
  applicationLabel: string,
  tasks: TaskRecord[],
): void {
  const stamp = formatUtcStamp(new Date())
  const lines = calendarHeader(`PassageAI — ${applicationLabel}`)

  for (const task of tasks) {
    if (task.status === 'DONE') {
      continue
    }
    const start = formatDateOnly(task.dueDate)
    const end = nextDayDateOnly(task.dueDate)
    lines.push(
      'BEGIN:VEVENT',
      `UID:task-${task.id}@passageai.app`,
      `DTSTAMP:${stamp}`,
      `DTSTART;VALUE=DATE:${start}`,
      `DTEND;VALUE=DATE:${end}`,
      `SUMMARY:${escapeIcsText(`${task.title} (${applicationLabel})`)}`,
      `DESCRIPTION:${escapeIcsText(
        [task.description, `Category: ${task.category}`, `Priority: ${task.priority}`]
          .filter(Boolean)
          .join('\n'),
      )}`,
      'BEGIN:VALARM',
      'ACTION:DISPLAY',
      `DESCRIPTION:${escapeIcsText(`Reminder: ${task.title}`)}`,
      'TRIGGER:-P2D',
      'END:VALARM',
      'END:VEVENT',
    )
  }

  lines.push('END:VCALENDAR')
  downloadIcs(`passageai-tasks-${slugify(applicationLabel)}.ics`, lines)
}

export function exportAppointmentsToIcs(
  applicationLabel: string,
  appointments: AppointmentRecord[],
): void {
  const stamp = formatUtcStamp(new Date())
  const lines = calendarHeader(`PassageAI Appointments — ${applicationLabel}`)

  for (const appt of appointments) {
    if (appt.status === 'CANCELLED') {
      continue
    }
    const startDate = new Date(appt.scheduledAt)
    const endDate = new Date(startDate.getTime() + 60 * 60 * 1000)
    lines.push(
      'BEGIN:VEVENT',
      `UID:appt-${appt.id}@passageai.app`,
      `DTSTAMP:${stamp}`,
      `DTSTART:${formatUtcStamp(startDate)}`,
      `DTEND:${formatUtcStamp(endDate)}`,
      `SUMMARY:${escapeIcsText(`${appt.title} — ${appt.universityName}`)}`,
      ...(appt.location ? [`LOCATION:${escapeIcsText(appt.location)}`] : []),
      `DESCRIPTION:${escapeIcsText(
        [appt.programName, appt.notes].filter(Boolean).join('\n'),
      )}`,
      'BEGIN:VALARM',
      'ACTION:DISPLAY',
      `DESCRIPTION:${escapeIcsText(`Upcoming: ${appt.title}`)}`,
      'TRIGGER:-P1D',
      'END:VALARM',
      'END:VEVENT',
    )
  }

  lines.push('END:VCALENDAR')
  downloadIcs(`passageai-appointments-${slugify(applicationLabel)}.ics`, lines)
}
