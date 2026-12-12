import {
  BuildingsIcon,
  CalendarBlankIcon,
  ChatCircleTextIcon,
  CheckCircleIcon,
  FingerprintIcon,
  FirstAidIcon,
  MapPinIcon,
  PencilSimpleIcon,
  TranslateIcon,
  XCircleIcon,
} from '@phosphor-icons/react'

import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import {
  appointmentStatusLabel,
  appointmentStatusTone,
  appointmentTypeLabel,
} from '@/lib/appointment-options'
import { formatDateTime } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { AppointmentRecord, AppointmentType } from '@/types/appointment'

const TYPE_ICONS: Record<AppointmentType, typeof CalendarBlankIcon> = {
  EMBASSY: BuildingsIcon,
  BIOMETRICS: FingerprintIcon,
  LANGUAGE_TEST: TranslateIcon,
  MEDICAL: FirstAidIcon,
  UNIVERSITY_INTERVIEW: ChatCircleTextIcon,
  OTHER: CalendarBlankIcon,
}

interface AppointmentCardProps {
  appointment: AppointmentRecord
  busy: boolean
  onEdit: () => void
  onComplete: () => void
  onCancel: () => void
}

/** One appointment row with the actions that only apply while scheduled. */
export function AppointmentCard({
  appointment,
  busy,
  onEdit,
  onComplete,
  onCancel,
}: AppointmentCardProps) {
  const Icon = TYPE_ICONS[appointment.type]
  const scheduled = appointment.status === 'SCHEDULED'

  return (
    <Card className={cn(busy && 'opacity-70')}>
      <CardContent className="space-y-4">
        <div className="flex items-start gap-3">
          <span className="bg-brand-50 text-brand-600 flex size-9 shrink-0 items-center justify-center rounded-lg">
            <Icon className="size-5" aria-hidden />
          </span>

          <div className="min-w-0 flex-1 space-y-1">
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div className="min-w-0">
                <p className="title-3 truncate">{appointment.title}</p>
                <p className="caption-2 text-muted-foreground">
                  {appointmentTypeLabel(appointment.type)}
                </p>
              </div>
              <Badge tone={appointmentStatusTone(appointment.status)}>
                {appointmentStatusLabel(appointment.status)}
              </Badge>
            </div>

            <div className="flex flex-wrap items-center gap-x-4 gap-y-1 pt-1">
              <span className="caption-1 text-foreground inline-flex items-center gap-1.5">
                <CalendarBlankIcon className="size-4" aria-hidden />
                <time dateTime={appointment.scheduledAt}>
                  {formatDateTime(appointment.scheduledAt)}
                </time>
              </span>
              {appointment.location ? (
                <span className="caption-2 text-muted-foreground inline-flex items-center gap-1.5">
                  <MapPinIcon className="size-4" aria-hidden />
                  {appointment.location}
                </span>
              ) : null}
            </div>
          </div>
        </div>

        {appointment.notes ? (
          <p className="body-6 text-muted-foreground border-border/70 border-t pt-3">
            {appointment.notes}
          </p>
        ) : null}

        {scheduled ? (
          <div className="flex flex-wrap items-center justify-between gap-3 border-border/70 border-t pt-3">
            <p className="caption-2 text-muted-foreground">
              Reminder {formatDateTime(appointment.reminderAt)}
            </p>
            <div className="flex flex-wrap gap-2">
              <Button
                variant="outline"
                size="sm"
                disabled={busy}
                onClick={onEdit}
              >
                <PencilSimpleIcon className="size-4" aria-hidden />
                Reschedule
              </Button>
              <Button
                variant="secondary"
                size="sm"
                disabled={busy}
                onClick={onComplete}
              >
                <CheckCircleIcon className="size-4" aria-hidden />
                Mark completed
              </Button>
              <Button
                variant="ghost"
                size="sm"
                disabled={busy}
                onClick={onCancel}
              >
                <XCircleIcon className="size-4" aria-hidden />
                Cancel
              </Button>
            </div>
          </div>
        ) : null}
      </CardContent>
    </Card>
  )
}
