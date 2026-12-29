import {
  ArrowRightIcon,
  GlobeIcon,
  MapPinIcon,
} from '@phosphor-icons/react'

import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
} from '@/components/ui/card'
import type { HospitalSummary } from '@/types/hospital'

interface HospitalCardProps {
  hospital: HospitalSummary
  onOpen: () => void
}

export function HospitalCard({ hospital, onOpen }: HospitalCardProps) {
  return (
    <Card className="min-w-0 justify-between">
      <CardHeader>
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 space-y-1">
            <CardTitle className="text-balance break-words">{hospital.name}</CardTitle>
            <CardDescription className="flex items-center gap-1.5">
              <MapPinIcon className="size-3.5 shrink-0" aria-hidden />
              {hospital.city}, {hospital.country}
            </CardDescription>
          </div>
          <Badge tone="brand">
            {hospital.departmentCount}{' '}
            {hospital.departmentCount === 1 ? 'department' : 'departments'}
          </Badge>
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        <p className="body-6 text-muted-foreground">
          {hospital.address ?? 'No address has been added yet.'}
        </p>

        {hospital.website ? (
          <a
            href={hospital.website}
            target="_blank"
            rel="noreferrer"
            className="caption-2 text-brand-700 inline-flex items-center gap-1.5 underline underline-offset-2"
          >
            <GlobeIcon className="size-3.5" aria-hidden />
            Hospital website
          </a>
        ) : (
          <p className="caption-2 text-muted-foreground">
            No website has been added yet.
          </p>
        )}
      </CardContent>

      <CardFooter className="justify-end">
        <Button variant="outline" size="sm" onClick={onOpen}>
          Departments
          <ArrowRightIcon className="size-4" aria-hidden />
        </Button>
      </CardFooter>
    </Card>
  )
}
