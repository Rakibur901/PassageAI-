import { useEffect, useState } from 'react'

import { getUsageStats } from '@/api/admin'
import { getApiErrorMessage } from '@/api/errors'
import { BarList } from '@/components/admin/BarList'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { applicationStatusLabel } from '@/lib/application-options'
import { VERIFICATION_STATUSES } from '@/lib/reference-options'
import type { ApplicationStatus } from '@/types/application'
import type { UsageStats } from '@/types/reference'
import type { VerificationStatus } from '@/types/verification'

function UsageTile({
  label,
  value,
  caption,
}: {
  label: string
  value: number
  caption: string
}) {
  return (
    <div className="bg-card rounded-xl border border-border/80 p-5">
      <p className="caption-3 text-muted-foreground">{label}</p>
      <p className="heading-5 mt-1">{value.toLocaleString()}</p>
      <p className="caption-5 text-muted-foreground mt-1">{caption}</p>
    </div>
  )
}

/** Platform usage at the top of the admin dashboard (F22). */
export function UsageOverview() {
  const [stats, setStats] = useState<UsageStats | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let active = true

    getUsageStats()
      .then((result) => {
        if (active) {
          setStats(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load platform usage.'),
          )
        }
      })

    return () => {
      active = false
    }
  }, [reload])

  if (error) {
    return (
      <div className="space-y-3">
        <Alert variant="destructive">{error}</Alert>
        <Button
          variant="outline"
          onClick={() => {
            setError(null)
            setReload((key) => key + 1)
          }}
        >
          Try again
        </Button>
      </div>
    )
  }

  if (!stats) {
    return (
      <div className="space-y-4" aria-busy>
        <Skeleton className="h-28 rounded-xl" />
        <Skeleton className="h-72 rounded-xl" />
      </div>
    )
  }

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <UsageTile
          label="Users"
          value={stats.totalUsers}
          caption="All accounts, admins included"
        />
        <UsageTile
          label="Active users"
          value={stats.activeUsers}
          caption={`Signed in during the last ${stats.activeWindowDays} days`}
        />
        <UsageTile
          label="Applications"
          value={stats.totalApplications}
          caption="Created by applicants"
        />
        <UsageTile
          label="Documents"
          value={stats.documentsUploaded}
          caption="Uploaded and still stored"
        />
      </div>

      <div className="grid gap-4 lg:grid-cols-2 lg:items-start">
        <BarList
          title="Applications by status"
          description="Number of applications in each step"
          rows={(
            Object.entries(stats.applicationsByStatus) as [
              ApplicationStatus,
              number,
            ][]
          ).map(([status, value]) => ({
            label: applicationStatusLabel(status),
            value,
          }))}
        />
        <BarList
          title="Reference data checks"
          description="Number of records in each verification state"
          rows={(
            Object.entries(stats.referenceRecordsByVerification) as [
              VerificationStatus,
              number,
            ][]
          ).map(([status, value]) => ({
            label: VERIFICATION_STATUSES[status].label,
            value,
          }))}
        />
      </div>
    </div>
  )
}
