import {
  CircleNotchIcon,
  EnvelopeSimpleIcon,
  PaperPlaneTiltIcon,
} from '@phosphor-icons/react'
import { useEffect, useState } from 'react'

import { getApiErrorMessage } from '@/api/errors'
import {
  getDigestPreference,
  sendDigestNow,
  updateDigestPreference,
} from '@/api/reminders'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import { useAuth } from '@/hooks/useAuth'
import type { DigestPreference } from '@/types/reminder'

function formatTimestamp(value: string): string {
  return new Date(value).toLocaleString(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  })
}

export function WeeklyDigestCard() {
  const { user } = useAuth()
  const [preference, setPreference] = useState<DigestPreference | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    getDigestPreference()
      .then((data) => {
        if (active) {
          setPreference(data)
        }
      })
      .catch(() => {
        // Keep the rest of the reminders page usable if digest preferences fail to load.
      })
      .finally(() => {
        if (active) {
          setLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [])

  async function handleToggle() {
    if (!preference) {
      return
    }
    setSaving(true)
    setError(null)
    setNotice(null)
    try {
      const updated = await updateDigestPreference(!preference.enabled)
      setPreference(updated)
      setNotice(
        updated.enabled
          ? 'Weekly email digests are now enabled (Mondays at 09:00 UTC).'
          : 'Weekly email digests have been turned off.',
      )
    } catch (toggleError: unknown) {
      setError(
        getApiErrorMessage(
          toggleError,
          'Unable to update your email digest setting.',
        ),
      )
    } finally {
      setSaving(false)
    }
  }

  async function handleSendNow() {
    setSending(true)
    setError(null)
    setNotice(null)
    try {
      const result = await sendDigestNow()
      setPreference((current) =>
        current ? { ...current, lastSentAt: result.sentAt } : current,
      )
      setNotice(result.message)
    } catch (sendError: unknown) {
      setError(
        getApiErrorMessage(sendError, 'Unable to send your digest email right now.'),
      )
    } finally {
      setSending(false)
    }
  }

  if (loading || !preference) {
    return null
  }

  return (
    <Card>
      <CardHeader className="gap-3">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="flex items-start gap-3">
            <span className="bg-brand-50 text-brand-600 flex size-10 shrink-0 items-center justify-center rounded-lg">
              <EnvelopeSimpleIcon
                weight="duotone"
                className="size-5"
                aria-hidden
              />
            </span>
            <div className="space-y-1">
              <CardTitle>Weekly email digest</CardTitle>
              <CardDescription>
                Opt in to a Monday morning summary of unfinished tasks (next 14
                days) and shortlisted scholarships closing within 30 days.
              </CardDescription>
            </div>
          </div>
          <Badge tone={preference.enabled ? 'success' : 'neutral'}>
            {preference.enabled ? 'Enabled' : 'Off'}
          </Badge>
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        {error ? <Alert variant="destructive">{error}</Alert> : null}
        {notice ? <Alert variant="success">{notice}</Alert> : null}

        <div className="flex flex-wrap items-center justify-between gap-3 text-sm">
          <div className="text-muted-foreground space-y-0.5">
            <p className="caption-2">
              Delivered to{' '}
              <span className="text-foreground font-medium">
                {user?.email ?? 'your account email'}
              </span>
              {preference.emailConfigured ? '.' : ' (dev log mode).'}
            </p>
            {preference.lastSentAt ? (
              <p className="caption-4">
                Last sent: {formatTimestamp(preference.lastSentAt)}
              </p>
            ) : null}
          </div>

          <div className="flex flex-wrap gap-2">
            <Button
              type="button"
              variant={preference.enabled ? 'outline' : 'default'}
              size="sm"
              disabled={saving || sending}
              onClick={handleToggle}
            >
              {saving ? (
                <CircleNotchIcon className="size-4 animate-spin" aria-hidden />
              ) : null}
              {preference.enabled ? 'Turn off digest' : 'Enable weekly digest'}
            </Button>

            <Button
              type="button"
              variant="outline"
              size="sm"
              disabled={sending || saving}
              onClick={handleSendNow}
            >
              {sending ? (
                <CircleNotchIcon className="size-4 animate-spin" aria-hidden />
              ) : (
                <PaperPlaneTiltIcon className="size-4" aria-hidden />
              )}
              Send digest now
            </Button>
          </div>
        </div>
      </CardContent>
    </Card>
  )
}
