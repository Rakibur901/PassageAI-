import {
  HospitalIcon,
  MagnifyingGlassIcon,
  MapPinIcon,
  XIcon,
} from '@phosphor-icons/react'
import { useEffect, useState, type FormEvent } from 'react'

import { getApiErrorMessage } from '@/api/errors'
import {
  compareDepartments,
  getHospital,
  getHospitalFilters,
  searchHospitals,
} from '@/api/hospitals'
import { DepartmentCompareTable } from '@/components/hospitals/DepartmentCompareTable'
import { HospitalCard } from '@/components/hospitals/HospitalCard'
import { AppHeader } from '@/components/layout/AppHeader'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader } from '@/components/ui/card'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState } from '@/components/ui/empty-state'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import type {
  Department,
  HospitalDetail,
  HospitalFilters,
  HospitalSummary,
} from '@/types/hospital'
import type { PageResponse } from '@/types/search'

const PAGE_SIZE = 12
const MAX_COMPARE = 4

interface AppliedFilters {
  q?: string
  country?: string
  city?: string
  department?: string
  service?: string
}

const EMPTY_FILTERS: HospitalFilters = {
  countries: [],
  cities: [],
  departments: [],
}

function hasAnyFilter(filters: AppliedFilters): boolean {
  return Object.values(filters).some(Boolean)
}

export function HospitalPage() {
  const [filterOptions, setFilterOptions] =
    useState<HospitalFilters>(EMPTY_FILTERS)

  const [keyword, setKeyword] = useState('')
  const [country, setCountry] = useState('')
  const [city, setCity] = useState('')
  const [department, setDepartment] = useState('')
  const [service, setService] = useState('')

  const [applied, setApplied] = useState<AppliedFilters>({})
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageResponse<HospitalSummary> | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  const [detailId, setDetailId] = useState<string | null>(null)
  const [detail, setDetail] = useState<HospitalDetail | null>(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detailError, setDetailError] = useState<string | null>(null)

  const [selected, setSelected] = useState<Department[]>([])
  const [compareOpen, setCompareOpen] = useState(false)
  const [compareRows, setCompareRows] = useState<Department[] | null>(null)
  const [compareError, setCompareError] = useState<string | null>(null)

  useEffect(() => {
    let active = true

    getHospitalFilters()
      .then((options) => {
        if (active) {
          setFilterOptions(options)
        }
      })
      .catch(() => {
        // The search still works without the suggested options.
      })

    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    let active = true
    setIsLoading(true)
    setError(null)

    searchHospitals({ ...applied, page, size: PAGE_SIZE })
      .then((result) => {
        if (active) {
          setData(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setError(getApiErrorMessage(loadError, 'Unable to load hospitals.'))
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

    getHospital(detailId)
      .then((result) => {
        if (active) {
          setDetail(result)
        }
      })
      .catch((loadError: unknown) => {
        if (active) {
          setDetailError(
            getApiErrorMessage(loadError, 'Unable to load this hospital.'),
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

    compareDepartments(selected.map((item) => item.id))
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
  }, [compareOpen])

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPage(0)
    setApplied({
      q: keyword.trim() || undefined,
      country: country || undefined,
      city: city || undefined,
      department: department || undefined,
      service: service.trim() || undefined,
    })
  }

  function clearFilters() {
    setKeyword('')
    setCountry('')
    setCity('')
    setDepartment('')
    setService('')
    setApplied({})
    setPage(0)
  }

  function toggleDepartment(item: Department) {
    setSelected((current) => {
      if (current.some((saved) => saved.id === item.id)) {
        return current.filter((saved) => saved.id !== item.id)
      }
      if (current.length >= MAX_COMPARE) {
        return current
      }
      return [...current, item]
    })
  }

  function openCompare() {
    setDetailId(null)
    setCompareOpen(true)
  }

  const results = data?.content ?? []
  const filtersActive = hasAnyFilter(applied)
  const compareLimitReached = selected.length >= MAX_COMPARE
  const isSelected = (id: string) => selected.some((item) => item.id === id)
  const detailTitle =
    detail?.name ??
    results.find((item) => item.id === detailId)?.name ??
    'Hospital'

  return (
    <main className="bg-background min-h-svh">
      <AppHeader />

      <section className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6">
        <header className="max-w-[680px] space-y-2">
          <p className="caption-3 text-brand-600">Healthcare</p>
          <h1 className="heading-4 text-balance">
            Find hospitals and the departments you need
          </h1>
          <p className="body-3 text-muted-foreground">
            Search by city, department or service. Open a hospital to read what
            each department offers, then compare departments side by side.
          </p>
        </header>

        <Card>
          <CardContent className="pt-6">
            <form className="space-y-4" onSubmit={applyFilters}>
              <div className="grid gap-4 sm:grid-cols-2">
                <div className="space-y-1.5">
                  <Label htmlFor="hospital-keyword">Keyword</Label>
                  <div className="relative">
                    <MagnifyingGlassIcon
                      aria-hidden
                      className="text-muted-foreground pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2"
                    />
                    <Input
                      id="hospital-keyword"
                      value={keyword}
                      onChange={(event) => setKeyword(event.target.value)}
                      placeholder="Hospital, city or address"
                      className="pl-9"
                    />
                  </div>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="hospital-service">Service</Label>
                  <Input
                    id="hospital-service"
                    value={service}
                    onChange={(event) => setService(event.target.value)}
                    placeholder="e.g. MRI, dialysis, trauma"
                  />
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-3">
                <div className="space-y-1.5">
                  <Label htmlFor="hospital-country">Country</Label>
                  <Select
                    id="hospital-country"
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
                  <Label htmlFor="hospital-city">City</Label>
                  <Select
                    id="hospital-city"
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
                  <Label htmlFor="hospital-department">Department</Label>
                  <Select
                    id="hospital-department"
                    value={department}
                    onChange={(event) => setDepartment(event.target.value)}
                  >
                    <option value="">Any department</option>
                    {filterOptions.departments.map((option) => (
                      <option key={option} value={option}>
                        {option}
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

        {selected.length > 0 ? (
          <div className="bg-card sticky bottom-4 z-20 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-border/80 px-4 py-3 shadow-[0_8px_30px_-12px_rgb(23_20_60/0.35)]">
            <p className="body-5">
              <span className="font-semibold">{selected.length}</span>{' '}
              {selected.length === 1 ? 'department' : 'departments'} selected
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
                onClick={() => setSelected([])}
              >
                Clear
              </Button>
              <Button
                type="button"
                size="sm"
                disabled={selected.length < 2}
                onClick={openCompare}
              >
                Compare {selected.length}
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
                  <Skeleton className="h-4 w-28" />
                </CardHeader>
                <CardContent className="space-y-3">
                  <Skeleton className="h-4 w-full" />
                  <Skeleton className="h-4 w-3/4" />
                  <Skeleton className="h-8 w-32" />
                </CardContent>
              </Card>
            ))}
          </div>
        ) : null}

        {!error && !isLoading && results.length === 0 ? (
          <EmptyState
            icon={<HospitalIcon />}
            title={
              filtersActive
                ? 'No hospitals match those filters'
                : 'No hospitals yet'
            }
            description={
              filtersActive
                ? 'Try another city or a broader service, or clear one filter. Filters are combined.'
                : 'An admin needs to add hospitals before they can be searched.'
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
                {data ? `${data.totalItems} hospitals` : null}
                {filtersActive ? ' match your filters' : ' in the catalog'}
              </p>
              {data && data.totalPages > 1 ? (
                <p className="caption-2 text-muted-foreground">
                  Page {data.page + 1} of {data.totalPages}
                </p>
              ) : null}
            </div>

            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {results.map((hospital) => (
                <HospitalCard
                  key={hospital.id}
                  hospital={hospital}
                  onOpen={() => setDetailId(hospital.id)}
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
            detail ? `${detail.city}, ${detail.country}` : undefined
          }
          onClose={() => setDetailId(null)}
          className="max-w-3xl"
          footer={
            <>
              <Button
                type="button"
                disabled={selected.length < 2}
                onClick={openCompare}
              >
                Compare {selected.length}
              </Button>
              <Button variant="outline" onClick={() => setDetailId(null)}>
                Close
              </Button>
            </>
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
              <div className="space-y-2">
                <p className="body-3 text-muted-foreground flex items-start gap-2">
                  <MapPinIcon className="mt-0.5 size-4 shrink-0" aria-hidden />
                  {detail.address ?? 'No address has been added yet.'}
                </p>
                {detail.website ? (
                  <a
                    href={detail.website}
                    target="_blank"
                    rel="noreferrer"
                    className="caption-2 text-brand-700 underline underline-offset-2"
                  >
                    Visit hospital website
                  </a>
                ) : null}
              </div>

              <div className="space-y-2">
                <p className="title-4">
                  Departments ({detail.departments.length})
                </p>
                {detail.departments.length > 0 ? (
                  <ul className="space-y-2">
                    {detail.departments.map((item) => (
                      <li
                        key={item.id}
                        className="border-border/70 space-y-2 rounded-lg border p-3"
                      >
                        <div className="flex flex-wrap items-start justify-between gap-2">
                          <div className="min-w-0 space-y-0.5">
                            <p className="title-3">{item.name}</p>
                            <p className="caption-2 text-muted-foreground">
                              {item.description ?? 'No description yet.'}
                            </p>
                          </div>
                          <label className="flex items-center gap-2 text-sm">
                            <input
                              type="checkbox"
                              checked={isSelected(item.id)}
                              disabled={
                                compareLimitReached && !isSelected(item.id)
                              }
                              onChange={() => toggleDepartment(item)}
                              className="accent-brand-600 size-4"
                            />
                            Compare
                          </label>
                        </div>
                        <p className="caption-2 text-muted-foreground">
                          <span className="title-5 text-foreground">
                            Services:
                          </span>{' '}
                          {item.services ?? 'Not listed'}
                        </p>
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p className="caption-2 text-muted-foreground">
                    This hospital has no departments listed yet.
                  </p>
                )}
              </div>
            </div>
          ) : null}
        </Dialog>
      ) : null}

      {compareOpen ? (
        <Dialog
          title="Compare departments"
          description={`${selected.length} selected`}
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
            <DepartmentCompareTable departments={compareRows} />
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
