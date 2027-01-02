import {
  BookmarkSimpleIcon,
  BuildingsIcon,
  MagnifyingGlassIcon,
  MapPinIcon,
  XIcon,
} from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'

import { getMyProfile } from '@/api/applicants'
import { getApiErrorMessage } from '@/api/errors'
import { useAuth } from '@/hooks/useAuth'
import {
  addUniversityToShortlist,
  compareUniversities,
  getUniversity,
  getUniversityFilters,
  getUniversityShortlist,
  removeUniversityFromShortlist,
  searchUniversities,
} from '@/api/universities'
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
import { UniversityCard } from '@/components/universities/UniversityCard'
import { UniversityCompareTable } from '@/components/universities/UniversityCompareTable'
import { computeUniversityFit, type FitBand } from '@/lib/fit-score'
import { formatDate, formatMoney } from '@/lib/format'
import {
  DEGREE_LEVEL_OPTIONS,
  degreeLevelLabel,
} from '@/lib/profile-options'
import type { ApplicantProfile, DegreeLevel } from '@/types/applicant'
import type { PageResponse } from '@/types/search'
import type {
  UniversityDetail,
  UniversityFilters,
  UniversityProgram,
  UniversitySummary,
} from '@/types/university'

const PAGE_SIZE = 12
const MAX_COMPARE = 4

const CURRENCY_OPTIONS = [
  'USD',
  'GBP',
  'CAD',
  'EUR',
  'AUD',
  'CHF',
  'SEK',
  'SGD',
  'JPY',
  'KRW',
  'MYR',
  'NZD',
] as const

interface AppliedFilters {
  q?: string
  country?: string
  city?: string
  program?: string
  degreeLevel?: DegreeLevel
  maxTuition?: number
  currency?: string
}

const EMPTY_FILTERS: UniversityFilters = {
  countries: [],
  cities: [],
  programFields: [],
}

function hasAnyFilter(filters: AppliedFilters): boolean {
  return Object.values(filters).some(Boolean)
}

function durationLabel(months: number): string {
  if (months % 12 === 0) {
    const years = months / 12
    return years === 1 ? '1 year' : `${years} years`
  }
  return `${months} months`
}

function EligibilityBadge({ eligible }: { eligible: boolean | null }) {
  if (eligible === true) {
    return <Badge tone="success">Eligible</Badge>
  }
  if (eligible === false) {
    return <Badge tone="warning">Not eligible</Badge>
  }
  return <Badge tone="neutral">Add profile details</Badge>
}

function ProgramRow({ program }: { program: UniversityProgram }) {
  return (
    <li className="border-border/70 space-y-2 rounded-lg border p-3">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div className="min-w-0 space-y-0.5">
          <p className="title-3">{program.name}</p>
          <p className="caption-2 text-muted-foreground">
            {degreeLevelLabel(program.degreeLevel)} · {program.field} ·{' '}
            {durationLabel(program.durationMonths)}
          </p>
        </div>
        <EligibilityBadge eligible={program.eligible} />
      </div>

      <div className="flex flex-wrap gap-1.5">
        <Badge tone="neutral">
          {formatMoney(program.tuitionPerYear, program.currency)} / year
        </Badge>
        {program.minGpa !== null ? (
          <Badge tone="neutral">Min GPA {program.minGpa}</Badge>
        ) : null}
        {program.minLanguageScore !== null ? (
          <Badge tone="neutral">
            Min English {program.minLanguageScore}
          </Badge>
        ) : null}
        {program.intake ? (
          <Badge tone="neutral">{program.intake}</Badge>
        ) : null}
      </div>

      {program.applicationDeadline ? (
        <p className="caption-3 text-muted-foreground">
          Apply by {formatDate(program.applicationDeadline)}
        </p>
      ) : null}

      {program.eligibilityGaps.length > 0 ? (
        <ul className="caption-2 text-muted-foreground list-disc space-y-0.5 pl-4">
          {program.eligibilityGaps.map((gap) => (
            <li key={gap}>{gap}</li>
          ))}
        </ul>
      ) : null}
    </li>
  )
}

export function UniversityPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const isApplicant = user?.role === 'APPLICANT'

  const [filterOptions, setFilterOptions] =
    useState<UniversityFilters>(EMPTY_FILTERS)

  const [keyword, setKeyword] = useState('')
  const [country, setCountry] = useState('')
  const [city, setCity] = useState('')
  const [program, setProgram] = useState('')
  const [degreeLevel, setDegreeLevel] = useState<DegreeLevel | ''>('')
  const [maxTuition, setMaxTuition] = useState('')
  const [currency, setCurrency] = useState('')
  const [formError, setFormError] = useState<string | null>(null)

  const [applied, setApplied] = useState<AppliedFilters>({})
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<UniversitySummary> | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  const [shortlist, setShortlist] = useState<UniversitySummary[]>([])
  const [shortlistOpen, setShortlistOpen] = useState(false)
  const [shortlistLoading, setShortlistLoading] = useState(false)
  const [shortlistError, setShortlistError] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  const [detailId, setDetailId] = useState<string | null>(null)
  const [detail, setDetail] = useState<UniversityDetail | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState<string | null>(null)

  const [compareIds, setCompareIds] = useState<string[]>([])
  const [compareOpen, setCompareOpen] = useState(false)
  const [compareRows, setCompareRows] = useState<UniversityDetail[] | null>(null)
  const [compareError, setCompareError] = useState<string | null>(null)
  const [profile, setProfile] = useState<ApplicantProfile | null>(null)
  const [bandFilter, setBandFilter] = useState<'ALL' | FitBand>('ALL')

  useEffect(() => {
    let active = true

    getUniversityFilters()
      .then((options) => {
        if (active) {
          setFilterOptions(options)
        }
      })
      .catch(() => {
        // The search still works without the suggested options.
      })

    if (isApplicant) {
      getUniversityShortlist()
        .then((items) => {
          if (active) {
            setShortlist(items)
          }
        })
        .catch(() => {
          // The shortlist stays empty until the API or profile is ready.
        })

      getMyProfile()
        .then((loaded) => {
          if (active) {
            setProfile(loaded)
          }
        })
        .catch(() => {
          // Fit badges stay hidden until a profile is saved.
        })
    } else {
      setProfile(null)
    }

    return () => {
      active = false
    }
  }, [isApplicant])

  useEffect(() => {
    let active = true
    setIsLoading(true)
    setError(null)

    searchUniversities({ ...applied, page, size: PAGE_SIZE })
      .then((result) => {
        if (active) {
          setData(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load universities.'),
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
    if (!detailId) {
      setDetail(null)
      setDetailError(null)
      return
    }

    let active = true
    setDetail(null)
    setDetailError(null)
    setDetailLoading(true)

    getUniversity(detailId)
      .then((result) => {
        if (active) {
          setDetail(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setDetailError(
            getApiErrorMessage(loadError, 'Unable to load this university.'),
          )
        }
      })
      .finally(() => {
        if (active) {
          setDetailLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [detailId])

  useEffect(() => {
    if (!compareOpen) {
      return
    }

    let active = true
    setCompareRows(null)
    setCompareError(null)

    compareUniversities(compareIds)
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

  async function refreshShortlist() {
    try {
      setShortlist(await getUniversityShortlist())
    } catch {
      // Keep the previous list; the next action will report the real error.
    }
  }

  async function openShortlist() {
    if (!user) {
      navigate('/login')
      return
    }
    setShortlistOpen(true)
    setShortlistLoading(true)
    setShortlistError(null)
    try {
      setShortlist(await getUniversityShortlist())
    } catch (loadError: unknown) {
      setShortlistError(
        getApiErrorMessage(loadError, 'Unable to load your shortlist.'),
      )
    } finally {
      setShortlistLoading(false)
    }
  }

  async function toggleShortlist(universityId: string) {
    if (!user) {
      navigate('/login')
      return
    }
    setActionError(null)
    const isSaved = shortlist.some((item) => item.id === universityId)
    try {
      if (isSaved) {
        await removeUniversityFromShortlist(universityId)
      } else {
        await addUniversityToShortlist(universityId)
      }
      await refreshShortlist()
    } catch (toggleError: unknown) {
      setActionError(
        getApiErrorMessage(toggleError, 'Unable to update your shortlist.'),
      )
    }
  }

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const trimmedTuition = maxTuition.trim()
    const tuition = trimmedTuition === '' ? undefined : Number(trimmedTuition)

    if (tuition !== undefined && (!Number.isFinite(tuition) || tuition < 0)) {
      setFormError('Enter a tuition limit of 0 or more.')
      return
    }
    if (tuition !== undefined && !currency) {
      setFormError('Choose a currency for the tuition limit.')
      return
    }

    setFormError(null)
    setPage(0)
    setApplied({
      q: keyword.trim() || undefined,
      country: country || undefined,
      city: city || undefined,
      program: program || undefined,
      degreeLevel: degreeLevel || undefined,
      maxTuition: tuition,
      currency: tuition !== undefined ? currency : undefined,
    })
  }

  function clearFilters() {
    setKeyword('')
    setCountry('')
    setCity('')
    setProgram('')
    setDegreeLevel('')
    setMaxTuition('')
    setCurrency('')
    setFormError(null)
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

  const results = data?.content ?? []
  const compareLimitReached = compareIds.length >= MAX_COMPARE
  const filtersActive = hasAnyFilter(applied)
  const isShortlisted = (id: string) =>
    shortlist.some((item) => item.id === id)
  const detailTitle =
    detail?.name ??
    results.find((item) => item.id === detailId)?.name ??
    shortlist.find((item) => item.id === detailId)?.name ??
    'University'

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Universities</p>
          <h1 className="heading-4 text-balance">
            Find a university that fits your profile
          </h1>
          <p className="body-3 text-muted-foreground">
            Search by country, city, field and tuition. Open a university to see
            every programme, what it needs and where you stand.
          </p>
        </header>

        <Card>
          <CardContent className="pt-6">
            <form className="space-y-4" onSubmit={applyFilters}>
              <div className="space-y-1.5">
                <Label htmlFor="university-keyword">Keyword</Label>
                <div className="relative">
                  <MagnifyingGlassIcon
                    aria-hidden
                    className="text-muted-foreground pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2"
                  />
                  <Input
                    id="university-keyword"
                    value={keyword}
                    onChange={(event) => setKeyword(event.target.value)}
                    placeholder="University, city or country"
                    className="pl-9"
                  />
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <div className="space-y-1.5">
                  <Label htmlFor="university-country">Country</Label>
                  <Select
                    id="university-country"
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
                  <Label htmlFor="university-city">City</Label>
                  <Select
                    id="university-city"
                    value={city}
                    onChange={(event) => setCity(event.target.value)}
                  >
                    <option value="">Any city</option>
                    {filterOptions.cities.map((option) => (
                      <option key={option} value={option}>
                        {option}
                      </option>
                    ))}
                  </Select>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="university-program">Field</Label>
                  <Select
                    id="university-program"
                    value={program}
                    onChange={(event) => setProgram(event.target.value)}
                  >
                    <option value="">Any field</option>
                    {filterOptions.programFields.map((option) => (
                      <option key={option} value={option}>
                        {option}
                      </option>
                    ))}
                  </Select>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="university-degree">Degree level</Label>
                  <Select
                    id="university-degree"
                    value={degreeLevel}
                    onChange={(event) =>
                      setDegreeLevel(event.target.value as DegreeLevel | '')
                    }
                  >
                    <option value="">Any level</option>
                    {DEGREE_LEVEL_OPTIONS.map((option) => (
                      <option key={option.value} value={option.value}>
                        {option.label}
                      </option>
                    ))}
                  </Select>
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2 lg:max-w-md">
                <div className="space-y-1.5">
                  <Label htmlFor="university-tuition">Max tuition / year</Label>
                  <Input
                    id="university-tuition"
                    type="number"
                    min={0}
                    inputMode="numeric"
                    value={maxTuition}
                    onChange={(event) => setMaxTuition(event.target.value)}
                    placeholder="e.g. 30000"
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="university-currency">Currency</Label>
                  <Select
                    id="university-currency"
                    value={currency}
                    onChange={(event) => setCurrency(event.target.value)}
                  >
                    <option value="">Choose currency</option>
                    {CURRENCY_OPTIONS.map((option) => (
                      <option key={option} value={option}>
                        {option}
                      </option>
                    ))}
                  </Select>
                </div>
              </div>

              {formError ? (
                <p className="caption-2 text-destructive" role="alert">
                  {formError}
                </p>
              ) : null}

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
                <Button
                  type="button"
                  variant="outline"
                  onClick={openShortlist}
                >
                  <BookmarkSimpleIcon weight="fill" className="size-4" />
                  Shortlist ({shortlist.length})
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>

        {actionError ? (
          <Alert variant="destructive">{actionError}</Alert>
        ) : null}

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
                  <Skeleton className="h-6 w-44" />
                  <Skeleton className="h-4 w-28" />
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

        {!error && !isLoading && results.length === 0 ? (
          <EmptyState
            icon={<BuildingsIcon />}
            title={
              filtersActive
                ? 'No universities match those filters'
                : 'No universities yet'
            }
            description={
              filtersActive
                ? 'Try another country or field, raise the tuition limit, or clear one filter. Filters are combined.'
                : 'An admin needs to add universities before they can be searched.'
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
            <div className="flex flex-wrap items-center justify-between gap-3">
              <p className="caption-2 text-muted-foreground">
                {data ? `${data.totalItems} universities` : null}
                {filtersActive ? ' match your filters' : ' in the catalog'}
              </p>

              <div className="flex flex-wrap items-center gap-2">
                {profile && (profile.targetCountry || profile.yearlyBudget || profile.targetField) ? (
                  <div
                    role="group"
                    aria-label="Filter by admission band"
                    className="flex items-center gap-1"
                  >
                    {(['ALL', 'SAFE', 'TARGET', 'REACH'] as const).map((band) => {
                      const active = bandFilter === band
                      const label =
                        band === 'ALL'
                          ? 'All bands'
                          : band === 'SAFE'
                            ? 'Safe'
                            : band === 'TARGET'
                              ? 'Target'
                              : 'Reach'
                      return (
                        <button
                          key={band}
                          type="button"
                          onClick={() => setBandFilter(band)}
                          aria-pressed={active}
                          className={
                            active
                              ? 'bg-primary text-primary-foreground rounded-full px-2.5 py-1 text-xs font-semibold'
                              : 'bg-card text-muted-foreground hover:text-foreground border-border/80 rounded-full border px-2.5 py-1 text-xs font-medium'
                          }
                        >
                          {label}
                        </button>
                      )
                    })}
                  </div>
                ) : null}
                {data && data.totalPages > 1 ? (
                  <p className="caption-2 text-muted-foreground">
                    Page {data.page + 1} of {data.totalPages}
                  </p>
                ) : null}
              </div>
            </div>

            {(() => {
              const decorated = results.map((university) => ({
                university,
                fit: computeUniversityFit(profile, university),
              }))
              const visible =
                bandFilter === 'ALL'
                  ? decorated
                  : decorated.filter((item) => item.fit?.band === bandFilter)

              if (visible.length === 0) {
                return (
                  <EmptyState
                    icon={<BuildingsIcon />}
                    title={`No ${bandFilter.toLowerCase()} matches on this page`}
                    description="Try switching back to All bands or moving to the next page."
                    action={
                      <Button variant="outline" size="sm" onClick={() => setBandFilter('ALL')}>
                        Show all bands
                      </Button>
                    }
                  />
                )
              }

              return (
                <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                  {visible.map(({ university, fit }) => (
                    <UniversityCard
                      key={university.id}
                      university={university}
                      fit={fit}
                      isSelected={compareIds.includes(university.id)}
                      compareDisabled={
                        compareLimitReached && !compareIds.includes(university.id)
                      }
                      isShortlisted={isShortlisted(university.id)}
                      onToggleCompare={() => toggleCompare(university.id)}
                      onToggleShortlist={() => toggleShortlist(university.id)}
                      onOpen={() => setDetailId(university.id)}
                    />
                  ))}
                </div>
              )
            })()}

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

      {detailId ? (
        <Dialog
          title={detailTitle}
          eyebrow={
            detail
              ? `${detail.city}, ${detail.country}${
                  detail.ranking !== null ? ` · Ranked #${detail.ranking}` : ''
                }`
              : undefined
          }
          onClose={() => setDetailId(null)}
          className="max-w-3xl"
          footer={
            detail ? (
              <>
                {detail.website ? (
                  <Button variant="ghost" asChild>
                    <a href={detail.website} target="_blank" rel="noreferrer">
                      Visit website
                    </a>
                  </Button>
                ) : null}
                <Button
                  variant="outline"
                  onClick={() => toggleShortlist(detail.id)}
                >
                  <BookmarkSimpleIcon
                    weight={isShortlisted(detail.id) ? 'fill' : 'regular'}
                    className="size-4"
                  />
                  {isShortlisted(detail.id)
                    ? 'Remove from shortlist'
                    : 'Save to shortlist'}
                </Button>
                <Button variant="outline" onClick={() => setDetailId(null)}>
                  Close
                </Button>
              </>
            ) : (
              <Button variant="outline" onClick={() => setDetailId(null)}>
                Close
              </Button>
            )
          }
        >
          {detailError ? (
            <Alert variant="destructive">{detailError}</Alert>
          ) : detailLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-4 w-full" />
              <Skeleton className="h-4 w-3/4" />
              <Skeleton className="h-20 w-full" />
              <Skeleton className="h-20 w-full" />
            </div>
          ) : detail ? (
            <div className="space-y-5">
              <p className="body-3 text-muted-foreground">
                {detail.description ?? 'No description has been added yet.'}
              </p>

              <dl className="grid grid-cols-2 gap-3 sm:grid-cols-3">
                <div className="bg-sand-50 rounded-lg p-3">
                  <dt className="caption-4 text-muted-foreground">Programmes</dt>
                  <dd className="title-3 mt-0.5">{detail.programCount}</dd>
                </div>
                <div className="bg-sand-50 rounded-lg p-3">
                  <dt className="caption-4 text-muted-foreground">
                    From tuition
                  </dt>
                  <dd className="title-3 mt-0.5">
                    {formatMoney(
                      detail.minTuitionPerYear,
                      detail.tuitionCurrency,
                    )}
                  </dd>
                </div>
                <div className="bg-sand-50 rounded-lg p-3">
                  <dt className="caption-4 text-muted-foreground">Ranking</dt>
                  <dd className="title-3 mt-0.5">
                    {detail.ranking === null ? 'Not ranked' : `#${detail.ranking}`}
                  </dd>
                </div>
              </dl>

              <div className="space-y-2">
                <p className="title-4 flex items-center gap-2">
                  <MapPinIcon className="size-4" aria-hidden />
                  Programmes
                </p>
                {detail.programs.length > 0 ? (
                  <ul className="space-y-2">
                    {detail.programs.map((program) => (
                      <ProgramRow key={program.id} program={program} />
                    ))}
                  </ul>
                ) : (
                  <p className="caption-2 text-muted-foreground">
                    This university has no programmes listed yet.
                  </p>
                )}
              </div>
            </div>
          ) : null}
        </Dialog>
      ) : null}

      {compareOpen ? (
        <Dialog
          title="Compare universities"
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
            <UniversityCompareTable universities={compareRows} />
          ) : (
            <div className="space-y-3">
              <Skeleton className="h-8 w-full" />
              <Skeleton className="h-8 w-full" />
              <Skeleton className="h-8 w-full" />
            </div>
          )}
        </Dialog>
      ) : null}

      {shortlistOpen ? (
        <Dialog
          title="Your shortlist"
          description="Saved universities are private to your account."
          onClose={() => setShortlistOpen(false)}
          footer={
            <Button variant="outline" onClick={() => setShortlistOpen(false)}>
              Close
            </Button>
          }
        >
          {shortlistError ? (
            <Alert variant="destructive">{shortlistError}</Alert>
          ) : shortlistLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-16 w-full" />
              <Skeleton className="h-16 w-full" />
            </div>
          ) : shortlist.length === 0 ? (
            <EmptyState
              icon={<BookmarkSimpleIcon />}
              title="Nothing saved yet"
              description="Use the bookmark on a university card to keep it here for later."
            />
          ) : (
            <ul className="space-y-2">
              {shortlist.map((university) => (
                <li
                  key={university.id}
                  className="border-border/70 flex flex-wrap items-center justify-between gap-3 rounded-lg border p-3"
                >
                  <div className="min-w-0 space-y-0.5">
                    <p className="title-3">{university.name}</p>
                    <p className="caption-2 text-muted-foreground">
                      {university.city}, {university.country} ·{' '}
                      {university.programCount}{' '}
                      {university.programCount === 1
                        ? 'programme'
                        : 'programmes'}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => {
                        setShortlistOpen(false)
                        setDetailId(university.id)
                      }}
                    >
                      View
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => toggleShortlist(university.id)}
                    >
                      Remove
                    </Button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Dialog>
      ) : null}
    </main>
  )
}
