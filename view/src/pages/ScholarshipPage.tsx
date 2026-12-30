import {
  BookmarkSimpleIcon,
  CalendarBlankIcon,
  MagnifyingGlassIcon,
  MapPinIcon,
  WalletIcon,
  XIcon,
} from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'

import { getMyProfile } from '@/api/applicants'
import { getApiErrorMessage } from '@/api/errors'
import { useAuth } from '@/hooks/useAuth'
import {
  addScholarshipToShortlist,
  compareScholarships,
  getScholarship,
  getScholarshipFilters,
  getScholarshipShortlist,
  removeScholarshipFromShortlist,
  searchScholarships,
} from '@/api/scholarships'
import { AppHeader } from '@/components/layout/AppHeader'
import { ScholarshipCard } from '@/components/scholarships/ScholarshipCard'
import { ScholarshipCompareTable } from '@/components/scholarships/ScholarshipCompareTable'
import { Alert } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader } from '@/components/ui/card'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState } from '@/components/ui/empty-state'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { computeScholarshipFit } from '@/lib/fit-score'
import { formatDate, formatMoney } from '@/lib/format'
import {
  DEGREE_LEVEL_OPTIONS,
  FUNDING_TYPE_OPTIONS,
  degreeLevelLabel,
  fundingTypeLabel,
} from '@/lib/profile-options'
import type { FundingType } from '@/lib/profile-options'
import type { ApplicantProfile, DegreeLevel } from '@/types/applicant'
import type { PageResponse } from '@/types/search'
import type {
  Scholarship,
  ScholarshipFilters,
} from '@/types/scholarship'

const PAGE_SIZE = 12
const MAX_COMPARE = 4

interface AppliedFilters {
  q?: string
  country?: string
  fundingType?: FundingType
  degreeLevel?: DegreeLevel
  deadlineBefore?: string
  openOnly?: boolean
}

const EMPTY_FILTERS: ScholarshipFilters = {
  countries: [],
  providers: [],
}

function hasAnyFilter(filters: AppliedFilters): boolean {
  return Object.values(filters).some(Boolean)
}

function deadlineLabel(scholarship: Scholarship): string {
  if (!scholarship.open) {
    return `Closed on ${formatDate(scholarship.deadline)}`
  }
  if (scholarship.closingSoon) {
    return scholarship.daysUntilDeadline === 0
      ? 'Closes today'
      : `Closes in ${scholarship.daysUntilDeadline} ${
          scholarship.daysUntilDeadline === 1 ? 'day' : 'days'
        }`
  }
  return `Apply by ${formatDate(scholarship.deadline)}`
}

export function ScholarshipPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const isApplicant = user?.role === 'APPLICANT'

  const [filterOptions, setFilterOptions] =
    useState<ScholarshipFilters>(EMPTY_FILTERS)

  const [keyword, setKeyword] = useState('')
  const [country, setCountry] = useState('')
  const [fundingType, setFundingType] = useState<FundingType | ''>('')
  const [degreeLevel, setDegreeLevel] = useState<DegreeLevel | ''>('')
  const [deadlineBefore, setDeadlineBefore] = useState('')
  const [openOnly, setOpenOnly] = useState(false)

  const [applied, setApplied] = useState<AppliedFilters>({})
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<Scholarship> | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  const [shortlist, setShortlist] = useState<Scholarship[]>([])
  const [shortlistOpen, setShortlistOpen] = useState(false)
  const [shortlistLoading, setShortlistLoading] = useState(false)
  const [shortlistError, setShortlistError] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  const [detailId, setDetailId] = useState<string | null>(null)
  const [detail, setDetail] = useState<Scholarship | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState<string | null>(null)

  const [compareIds, setCompareIds] = useState<string[]>([])
  const [compareOpen, setCompareOpen] = useState(false)
  const [compareRows, setCompareRows] = useState<Scholarship[] | null>(null)
  const [compareError, setCompareError] = useState<string | null>(null)
  const [profile, setProfile] = useState<ApplicantProfile | null>(null)

  useEffect(() => {
    let active = true

    getScholarshipFilters()
      .then((options) => {
        if (active) {
          setFilterOptions(options)
        }
      })
      .catch(() => {
        // The search still works without the suggested options.
      })

    if (isApplicant) {
      getScholarshipShortlist()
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

    searchScholarships({ ...applied, page, size: PAGE_SIZE })
      .then((result) => {
        if (active) {
          setData(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(
            getApiErrorMessage(loadError, 'Unable to load scholarships.'),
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

    getScholarship(detailId)
      .then((result) => {
        if (active) {
          setDetail(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setDetailError(
            getApiErrorMessage(loadError, 'Unable to load this scholarship.'),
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

    compareScholarships(compareIds)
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
      setShortlist(await getScholarshipShortlist())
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
      setShortlist(await getScholarshipShortlist())
    } catch (loadError: unknown) {
      setShortlistError(
        getApiErrorMessage(loadError, 'Unable to load your shortlist.'),
      )
    } finally {
      setShortlistLoading(false)
    }
  }

  async function toggleShortlist(scholarshipId: string) {
    if (!user) {
      navigate('/login')
      return
    }
    setActionError(null)
    const isSaved = shortlist.some((item) => item.id === scholarshipId)
    try {
      if (isSaved) {
        await removeScholarshipFromShortlist(scholarshipId)
      } else {
        await addScholarshipToShortlist(scholarshipId)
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
    setPage(0)
    setApplied({
      q: keyword.trim() || undefined,
      country: country || undefined,
      fundingType: fundingType || undefined,
      degreeLevel: degreeLevel || undefined,
      deadlineBefore: deadlineBefore || undefined,
      openOnly: openOnly || undefined,
    })
  }

  function clearFilters() {
    setKeyword('')
    setCountry('')
    setFundingType('')
    setDegreeLevel('')
    setDeadlineBefore('')
    setOpenOnly(false)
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

  function openCompare() {
    setDetailId(null)
    setCompareOpen(true)
  }

  const results = data?.content ?? []
  const compareLimitReached = compareIds.length >= MAX_COMPARE
  const filtersActive = hasAnyFilter(applied)
  const isShortlisted = (id: string) => shortlist.some((item) => item.id === id)
  const detailTitle =
    detail?.name ??
    results.find((item) => item.id === detailId)?.name ??
    shortlist.find((item) => item.id === detailId)?.name ??
    'Scholarship'

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Scholarships</p>
          <h1 className="heading-4 text-balance">
            Find funding that matches your plans
          </h1>
          <p className="body-3 text-muted-foreground">
            Search by provider, country, funding type and degree level. Check
            the deadline, read who can apply, and shortlist the awards worth
            your time.
          </p>
        </header>

        <Card>
          <CardContent className="pt-6">
            <form className="space-y-4" onSubmit={applyFilters}>
              <div className="space-y-1.5">
                <Label htmlFor="scholarship-keyword">Keyword</Label>
                <div className="relative">
                  <MagnifyingGlassIcon
                    aria-hidden
                    className="text-muted-foreground pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2"
                  />
                  <Input
                    id="scholarship-keyword"
                    value={keyword}
                    onChange={(event) => setKeyword(event.target.value)}
                    placeholder="Name, provider or eligibility"
                    className="pl-9"
                  />
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <div className="space-y-1.5">
                  <Label htmlFor="scholarship-country">Country</Label>
                  <Select
                    id="scholarship-country"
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
                  <Label htmlFor="scholarship-funding">Funding type</Label>
                  <Select
                    id="scholarship-funding"
                    value={fundingType}
                    onChange={(event) =>
                      setFundingType(event.target.value as FundingType | '')
                    }
                  >
                    <option value="">Any funding</option>
                    {FUNDING_TYPE_OPTIONS.map((option) => (
                      <option key={option.value} value={option.value}>
                        {option.label}
                      </option>
                    ))}
                  </Select>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="scholarship-degree">Degree level</Label>
                  <Select
                    id="scholarship-degree"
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

                <div className="space-y-1.5">
                  <Label htmlFor="scholarship-deadline">Apply by</Label>
                  <Input
                    id="scholarship-deadline"
                    type="date"
                    value={deadlineBefore}
                    onChange={(event) => setDeadlineBefore(event.target.value)}
                  />
                </div>
              </div>

              <label className="flex w-fit items-center gap-2 text-sm">
                <input
                  type="checkbox"
                  checked={openOnly}
                  onChange={(event) => setOpenOnly(event.target.checked)}
                  className="accent-brand-600 size-4"
                />
                Open only
              </label>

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
                <Button type="button" variant="outline" onClick={openShortlist}>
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
              <span className="font-semibold">{compareIds.length}</span>{' '}
              selected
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
                onClick={openCompare}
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
                  <Skeleton className="h-4 w-32" />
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
            icon={<WalletIcon />}
            title={
              filtersActive
                ? 'No scholarships match those filters'
                : 'No scholarships yet'
            }
            description={
              filtersActive
                ? 'Try another country, widen the deadline or clear the open-only switch.'
                : 'An admin needs to add scholarships before they can be searched.'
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
                {data ? `${data.totalItems} scholarships` : null}
                {filtersActive ? ' match your filters' : ' in the catalog'}
              </p>
              {data && data.totalPages > 1 ? (
                <p className="caption-2 text-muted-foreground">
                  Page {data.page + 1} of {data.totalPages}
                </p>
              ) : null}
            </div>

            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {results.map((scholarship) => (
                <ScholarshipCard
                  key={scholarship.id}
                  scholarship={scholarship}
                  fit={computeScholarshipFit(profile, scholarship)}
                  isSelected={compareIds.includes(scholarship.id)}
                  compareDisabled={
                    compareLimitReached &&
                    !compareIds.includes(scholarship.id)
                  }
                  isShortlisted={isShortlisted(scholarship.id)}
                  onToggleCompare={() => toggleCompare(scholarship.id)}
                  onToggleShortlist={() => toggleShortlist(scholarship.id)}
                  onOpen={() => setDetailId(scholarship.id)}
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

      {detailId ? (
        <Dialog
          title={detailTitle}
          eyebrow={
            detail
              ? `${detail.country} · ${
                  detail.universityName ?? 'Open nationally'
                }`
              : undefined
          }
          onClose={() => setDetailId(null)}
          className="max-w-3xl"
          footer={
            detail ? (
              <>
                {detail.link ? (
                  <Button variant="ghost" asChild>
                    <a href={detail.link} target="_blank" rel="noreferrer">
                      Application page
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
              <Skeleton className="h-24 w-full" />
            </div>
          ) : detail ? (
            <div className="space-y-5">
              <p className="body-3 text-muted-foreground">{detail.provider}</p>

              <dl className="grid grid-cols-2 gap-3 sm:grid-cols-4">
                <div className="bg-sand-50 rounded-lg p-3">
                  <dt className="caption-4 text-muted-foreground">Award</dt>
                  <dd className="title-3 mt-0.5">
                    {formatMoney(detail.amount, detail.currency)}
                  </dd>
                </div>
                <div className="bg-sand-50 rounded-lg p-3">
                  <dt className="caption-4 text-muted-foreground">Funding</dt>
                  <dd className="title-3 mt-0.5">
                    {fundingTypeLabel(detail.fundingType)}
                  </dd>
                </div>
                <div className="bg-sand-50 rounded-lg p-3">
                  <dt className="caption-4 text-muted-foreground">Level</dt>
                  <dd className="title-3 mt-0.5">
                    {degreeLevelLabel(detail.degreeLevel)}
                  </dd>
                </div>
                <div className="bg-sand-50 rounded-lg p-3">
                  <dt className="caption-4 text-muted-foreground">Deadline</dt>
                  <dd className="title-3 mt-0.5">
                    {formatDate(detail.deadline)}
                  </dd>
                </div>
              </dl>

              {!detail.open || detail.closingSoon ? (
                <Badge tone={detail.open ? 'warning' : 'neutral'}>
                  {deadlineLabel(detail)}
                </Badge>
              ) : null}

              <div className="space-y-2">
                <p className="title-4 flex items-center gap-2">
                  <MapPinIcon className="size-4" aria-hidden />
                  Who can apply
                </p>
                <p className="body-3 text-muted-foreground">
                  {detail.eligibility ??
                    'The provider has not published eligibility details yet.'}
                </p>
              </div>

              <p className="caption-2 text-muted-foreground flex items-center gap-1.5">
                <CalendarBlankIcon className="size-3.5" aria-hidden />
                {deadlineLabel(detail)}
              </p>
            </div>
          ) : null}
        </Dialog>
      ) : null}

      {compareOpen ? (
        <Dialog
          title="Compare scholarships"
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
            <ScholarshipCompareTable scholarships={compareRows} />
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
          title="Your scholarship shortlist"
          description="Saved scholarships are private to your account."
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
              description="Use the bookmark on a scholarship card to keep it here for later."
            />
          ) : (
            <ul className="space-y-2">
              {shortlist.map((scholarship) => (
                <li
                  key={scholarship.id}
                  className="border-border/70 flex flex-wrap items-center justify-between gap-3 rounded-lg border p-3"
                >
                  <div className="min-w-0 space-y-0.5">
                    <p className="title-3">{scholarship.name}</p>
                    <p className="caption-2 text-muted-foreground">
                      {scholarship.provider} · {deadlineLabel(scholarship)}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => {
                        setShortlistOpen(false)
                        setDetailId(scholarship.id)
                      }}
                    >
                      View
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => toggleShortlist(scholarship.id)}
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
