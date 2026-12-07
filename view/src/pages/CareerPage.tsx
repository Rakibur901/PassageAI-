import {
  BriefcaseIcon,
  MagnifyingGlassIcon,
  XIcon,
} from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'

import {
  compareOccupations,
  getOccupationFilters,
  searchOccupations,
} from '@/api/occupations'
import { getApiErrorMessage } from '@/api/errors'
import { OccupationCard } from '@/components/careers/OccupationCard'
import { OccupationCompareTable } from '@/components/careers/OccupationCompareTable'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  Card,
  CardContent,
  CardHeader,
} from '@/components/ui/card'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState } from '@/components/ui/empty-state'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { formatSalary } from '@/lib/format'
import {
  DEGREE_LEVEL_OPTIONS,
  degreeLevelLabel,
} from '@/lib/profile-options'
import { cn } from '@/lib/utils'
import type { DegreeLevel } from '@/types/applicant'
import type {
  DemandLevel,
  Occupation,
  OccupationFilters,
} from '@/types/occupation'
import type { PageResponse } from '@/types/search'

const PAGE_SIZE = 12
const MAX_COMPARE = 4

const DEMAND_OPTIONS: ReadonlyArray<{ value: DemandLevel; label: string }> = [
  { value: 'HIGH', label: 'High demand' },
  { value: 'MEDIUM', label: 'Medium demand' },
  { value: 'LOW', label: 'Lower demand' },
]

const DEMAND_TONE: Record<
  DemandLevel,
  'success' | 'brand' | 'neutral'
> = {
  HIGH: 'success',
  MEDIUM: 'brand',
  LOW: 'neutral',
}

interface AppliedFilters {
  q?: string
  skill?: string
  country?: string
  qualification?: DegreeLevel
  demandLevel?: DemandLevel
}

const EMPTY_FILTERS: OccupationFilters = { skills: [], countries: [] }

function hasAnyFilter(filters: AppliedFilters): boolean {
  return Object.values(filters).some(Boolean)
}

export function CareerPage() {
  const [filterOptions, setFilterOptions] =
    useState<OccupationFilters>(EMPTY_FILTERS)

  const [keyword, setKeyword] = useState('')
  const [skill, setSkill] = useState('')
  const [country, setCountry] = useState('')
  const [qualification, setQualification] = useState<DegreeLevel | ''>('')
  const [demandLevel, setDemandLevel] = useState<DemandLevel | ''>('')

  const [applied, setApplied] = useState<AppliedFilters>({})
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<Occupation> | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  const [detail, setDetail] = useState<Occupation | null>(null)
  const [compareIds, setCompareIds] = useState<string[]>([])
  const [compareOpen, setCompareOpen] = useState(false)
  const [compareRows, setCompareRows] = useState<Occupation[] | null>(null)
  const [compareError, setCompareError] = useState<string | null>(null)

  useEffect(() => {
    let active = true

    getOccupationFilters()
      .then((options) => {
        if (active) {
          setFilterOptions(options)
        }
      })
      .catch(() => {
        // Filters still work without the suggested options.
      })

    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    let active = true
    setIsLoading(true)
    setError(null)

    searchOccupations({ ...applied, page, size: PAGE_SIZE })
      .then((result) => {
        if (active) {
          setData(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load occupations.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setIsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [applied, page, reloadKey])

  useEffect(() => {
    if (!compareOpen) {
      return
    }

    let active = true
    setCompareRows(null)
    setCompareError(null)

    compareOccupations(compareIds)
      .then((result) => {
        if (active) {
          setCompareRows(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setCompareError(
            getApiErrorMessage(loadError, 'Unable to build the comparison.'),
          )
        }
      })

    return () => {
      active = false
    }
  }, [compareOpen, compareIds])

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPage(0)
    setApplied({
      q: keyword.trim() || undefined,
      skill: skill || undefined,
      country: country || undefined,
      qualification: qualification || undefined,
      demandLevel: demandLevel || undefined,
    })
  }

  function clearFilters() {
    setKeyword('')
    setSkill('')
    setCountry('')
    setQualification('')
    setDemandLevel('')
    setApplied({})
    setPage(0)
  }

  function toggleCompare(id: string) {
    setCompareIds((current) => {
      if (current.includes(id)) {
        return current.filter((item) => item !== id)
      }
      if (current.length >= MAX_COMPARE) {
        return current
      }
      return [...current, id]
    })
  }

  const compareLimitReached = compareIds.length >= MAX_COMPARE
  const results = data?.content ?? []
  const showFilteredEmpty = !isLoading && results.length === 0
  const filtersActive = hasAnyFilter(applied)

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Careers</p>
          <h1 className="heading-4 text-balance">
            Find where your degree can take you
          </h1>
          <p className="body-3 text-muted-foreground">
            Search occupations by country, skill, demand and the qualification
            they ask for. Compare up to four side by side.
          </p>
        </header>

        <Card>
          <CardContent className="pt-6">
            <form className="space-y-4" onSubmit={applyFilters}>
              <div className="space-y-1.5">
                <Label htmlFor="career-keyword">Keyword</Label>
                <div className="relative">
                  <MagnifyingGlassIcon
                    aria-hidden
                    className="text-muted-foreground pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2"
                  />
                  <Input
                    id="career-keyword"
                    value={keyword}
                    onChange={(event) => setKeyword(event.target.value)}
                    placeholder="Job title, description or SOC code"
                    className="pl-9"
                  />
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <div className="space-y-1.5">
                  <Label htmlFor="career-skill">Skill</Label>
                  <Select
                    id="career-skill"
                    value={skill}
                    onChange={(event) => setSkill(event.target.value)}
                  >
                    <option value="">Any skill</option>
                    {filterOptions.skills.map((option) => (
                      <option key={option} value={option}>
                        {option}
                      </option>
                    ))}
                  </Select>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="career-country">Country</Label>
                  <Select
                    id="career-country"
                    value={country}
                    onChange={(event) => setCountry(event.target.value)}
                  >
                    <option value="">Any country</option>
                    {filterOptions.countries.map((option) => (
                      <option key={option} value={option}>
                        {option}
                      </option>
                    ))}
                  </Select>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="career-qualification">
                    Highest qualification
                  </Label>
                  <Select
                    id="career-qualification"
                    value={qualification}
                    onChange={(event) =>
                      setQualification(event.target.value as DegreeLevel | '')
                    }
                  >
                    <option value="">Any qualification</option>
                    {DEGREE_LEVEL_OPTIONS.map((option) => (
                      <option key={option.value} value={option.value}>
                        {option.label}
                      </option>
                    ))}
                  </Select>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="career-demand">Demand</Label>
                  <Select
                    id="career-demand"
                    value={demandLevel}
                    onChange={(event) =>
                      setDemandLevel(event.target.value as DemandLevel | '')
                    }
                  >
                    <option value="">Any demand</option>
                    {DEMAND_OPTIONS.map((option) => (
                      <option key={option.value} value={option.value}>
                        {option.label}
                      </option>
                    ))}
                  </Select>
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-2">
                <Button type="submit">
                  <MagnifyingGlassIcon className="size-4" aria-hidden />
                  Search
                </Button>
                {filtersActive ? (
                  <Button type="button" variant="ghost" onClick={clearFilters}>
                    <XIcon className="size-4" aria-hidden />
                    Clear filters
                  </Button>
                ) : null}
              </div>
            </form>
          </CardContent>
        </Card>

        {compareIds.length > 0 ? (
          <div className="bg-card sticky bottom-4 z-20 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-border/80 px-4 py-3 shadow-[0_8px_30px_-12px_rgb(23_20_60/0.35)]">
            <p className="body-5">
              <span className="font-semibold">{compareIds.length}</span> selected
              <span className="text-muted-foreground">
                {' '}
                · pick up to {MAX_COMPARE}
              </span>
            </p>
            <div className="flex items-center gap-2">
              <Button
                type="button"
                variant="ghost"
                size="sm"
                onClick={() => setCompareIds([])}
              >
                Clear
              </Button>
              <Button
                type="button"
                size="sm"
                disabled={compareIds.length < 2}
                onClick={() => setCompareOpen(true)}
              >
                Compare {compareIds.length}
              </Button>
            </div>
          </div>
        ) : null}

        {error ? (
          <div className="space-y-3">
            <Alert variant="destructive">{error}</Alert>
            <Button
              variant="outline"
              onClick={() => setReloadKey((key) => key + 1)}
            >
              Try again
            </Button>
          </div>
        ) : null}

        {!error && isLoading ? (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {Array.from({ length: 6 }).map((_, index) => (
              <Card key={index}>
                <CardHeader>
                  <Skeleton className="h-6 w-40" />
                  <Skeleton className="h-4 w-24" />
                </CardHeader>
                <CardContent className="space-y-3">
                  <Skeleton className="h-4 w-full" />
                  <Skeleton className="h-4 w-3/4" />
                  <Skeleton className="h-8 w-40" />
                </CardContent>
              </Card>
            ))}
          </div>
        ) : null}

        {!error && !isLoading && showFilteredEmpty ? (
          <EmptyState
            icon={<BriefcaseIcon />}
            title={
              filtersActive
                ? 'No occupations match those filters'
                : 'No occupations yet'
            }
            description={
              filtersActive
                ? 'Try a broader skill, another country, or a lower qualification. Filters are combined, so clearing one may be enough.'
                : 'An admin needs to add occupations before careers can be searched.'
            }
            action={
              filtersActive ? (
                <Button variant="outline" onClick={clearFilters}>
                  Clear filters
                </Button>
              ) : undefined
            }
          />
        ) : null}

        {!error && !isLoading && results.length > 0 ? (
          <>
            <div className="flex flex-wrap items-center justify-between gap-2">
              <p className="caption-2 text-muted-foreground">
                {data ? `${data.totalItems} occupations` : null}
                {filtersActive ? ' match your filters' : ' in the catalog'}
              </p>
              {data && data.totalPages > 1 ? (
                <p className="caption-2 text-muted-foreground">
                  Page {data.page + 1} of {data.totalPages}
                </p>
              ) : null}
            </div>

            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {results.map((occupation) => (
                <OccupationCard
                  key={occupation.id}
                  occupation={occupation}
                  isSelected={compareIds.includes(occupation.id)}
                  compareDisabled={
                    compareLimitReached &&
                    !compareIds.includes(occupation.id)
                  }
                  onToggleCompare={() => toggleCompare(occupation.id)}
                  onOpen={() => setDetail(occupation)}
                />
              ))}
            </div>

            {data && data.totalPages > 1 ? (
              <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border/70 pt-4">
                <p className="caption-2 text-muted-foreground">
                  Showing {data.page * data.size + 1}–
                  {Math.min((data.page + 1) * data.size, data.totalItems)} of{' '}
                  {data.totalItems}
                </p>
                <div className="flex items-center gap-2">
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={data.first}
                    onClick={() => setPage((current) => current - 1)}
                  >
                    Previous
                  </Button>
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={data.last}
                    onClick={() => setPage((current) => current + 1)}
                  >
                    Next
                  </Button>
                </div>
              </div>
            ) : null}
          </>
        ) : null}
      </section>

      {detail ? (
        <Dialog
          title={detail.title}
          eyebrow={`${detail.country}${detail.code ? ` · ${detail.code}` : ''}`}
          onClose={() => setDetail(null)}
          footer={
            <Button variant="outline" onClick={() => setDetail(null)}>
              Close
            </Button>
          }
        >
          <div className="space-y-5">
            <div className="flex flex-wrap items-center gap-2">
              <Badge tone={DEMAND_TONE[detail.demandLevel]}>
                {DEMAND_OPTIONS.find(
                  (option) => option.value === detail.demandLevel,
                )?.label ?? detail.demandLevel}
              </Badge>
              <Badge tone="neutral">
                {degreeLevelLabel(detail.minQualification)} or above
              </Badge>
            </div>

            <p className="body-3 text-muted-foreground">
              {detail.description ?? 'No description has been added yet.'}
            </p>

            <dl className="grid gap-4 sm:grid-cols-2">
              <div className="bg-sand-50 rounded-lg p-3">
                <dt className="caption-4 text-muted-foreground">
                  Average salary
                </dt>
                <dd className="title-3 mt-0.5">
                  {formatSalary(detail.averageSalary, detail.currency)}
                </dd>
              </div>
              <div className="bg-sand-50 rounded-lg p-3">
                <dt className="caption-4 text-muted-foreground">
                  Minimum qualification
                </dt>
                <dd className="title-3 mt-0.5">
                  {degreeLevelLabel(detail.minQualification)}
                </dd>
              </div>
            </dl>

            <div className="space-y-2">
              <p className="title-4">Required skills</p>
              {detail.requiredSkills.length > 0 ? (
                <div className="flex flex-wrap gap-1.5">
                  {detail.requiredSkills.map((item) => (
                    <Badge key={item} tone="brand">
                      {item}
                    </Badge>
                  ))}
                </div>
              ) : (
                <p className="caption-2 text-muted-foreground">
                  No specific skills were listed.
                </p>
              )}
            </div>

            <Button
              variant="outline"
              size="sm"
              className={cn(
                compareIds.includes(detail.id) && 'border-brand-200 bg-brand-50',
              )}
              disabled={
                compareLimitReached && !compareIds.includes(detail.id)
              }
              onClick={() => toggleCompare(detail.id)}
            >
              {compareIds.includes(detail.id)
                ? 'Remove from comparison'
                : 'Add to comparison'}
            </Button>
          </div>
        </Dialog>
      ) : null}

      {compareOpen ? (
        <Dialog
          title="Compare occupations"
          description={`${compareIds.length} selected`}
          onClose={() => setCompareOpen(false)}
          className="max-w-4xl"
          footer={
            <Button variant="outline" onClick={() => setCompareOpen(false)}>
              Close
            </Button>
          }
        >
          {compareError ? (
            <Alert variant="destructive">{compareError}</Alert>
          ) : compareRows ? (
            <OccupationCompareTable occupations={compareRows} />
          ) : (
            <div className="space-y-3">
              <Skeleton className="h-8 w-full" />
              <Skeleton className="h-8 w-full" />
              <Skeleton className="h-8 w-full" />
            </div>
          )}
        </Dialog>
      ) : null}
    </main>
  )
}
