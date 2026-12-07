# F3 — University Search and Comparison: 3-Phase Plan

F3 is Sprint 1, order 4. An applicant searches universities and programmes,
checks whether they are eligible, compares up to four, and shortlists the ones
worth applying to. It builds on the F21 reference tables.

| Phase | Outcome | Status |
| --- | --- | --- |
| 1 | Search, detail and eligibility API | Done |
| 2 | Shortlist table + endpoints | Done |
| 3 | `UniversityPage` UI | Done |

Endpoints (from `class-info.md`):

```
GET /api/universities?q=&country=&city=&program=&degreeLevel=&maxTuition=&currency=
GET /api/universities/filters
GET /api/universities/{id}
GET /api/universities/compare?ids=
GET/POST/DELETE /api/applicants/me/shortlist/universities[/{id}]
```

`GET /api/universities/filters` was added during implementation so the UI can
offer the countries, cities, programme names and degree levels that actually
exist (same idea as `/api/hospitals/filters` in F5).

---

## Phase 1 — Search, detail and eligibility (backend)

- [x] Search over universities with optional filters: keyword, country, city,
      programme keyword, degree level, maximum tuition + currency.
- [x] Only `active` universities appear in applicant search; admins still see
      everything through `/api/admin`.
- [x] `UniversitySummaryResponse` for cards: university fields plus
      `programCount`, `minTuitionPerYear` and `tuitionCurrency`.
- [x] `UniversityDetailResponse` for detail and compare: university fields plus
      `programs`, each with `eligible` (`Boolean`, `null` when the applicant has
      no profile) and the list of unmet requirements.
- [x] Eligibility rules (`Program.isEligible(profile)`):
      - `minGpa` is met by the applicant's best education GPA (or unknown).
      - `minLanguageScore` is met by the applicant's best language test score.
      - A missing applicant value is "unknown", not "ineligible": the gap list
        tells the applicant what to add.
- [x] `UniversityService` and `UniversityController`; no business logic in the
      controller. Pagination uses the shared `PageResponse`.
- [x] `maxTuition` requires `currency` (rates are not converted); a missing
      currency returns 400 with a clear message.
- [x] Compare takes 2–4 unique ids, preserves the request order and returns 404
      when any id is missing.
- [x] Unit tests: filter normalization, qualification/currency rules, compare
      validation and order, eligibility gaps.
- [x] Check: `./mvnw test` passes; curl covers search, detail, compare, 400s.

**Decisions:** repositories use derived methods/JPQL with `Pageable`, like F21.
Eligibility is computed in the service from the applicant's profile; the
university list stays summary-only so pagination does not load every programme.

Eligibility lives in `EligibilityEvaluator` instead of
`Program.isEligible(ApplicantProfile)` from the class sketch: the result is
tri-state (`true`, `false`, `null` when the applicant has no saved data), and a
boolean cannot express "unknown". The evaluator normalizes GPA to 4.0 using the
education record's grading scale and converts TOEFL/PTE/Duolingo scores to an
approximate IELTS band; expired language tests and `OTHER` are ignored.

---

## Phase 2 — Shortlist (backend)

- [x] Flyway `V5__create_university_shortlist.sql`:
      `university_shortlist(id, profile_id, university_id, created_at, updated_at)`
      with FKs (`ON DELETE CASCADE`) and a unique `(profile_id, university_id)`.
- [x] `ShortlistedUniversity` entity + repository; ownership is always resolved
      from the authenticated principal, never from a request parameter.
- [x] Endpoints:
      - `GET /api/applicants/me/shortlist/universities` → list of summaries
      - `POST /api/applicants/me/shortlist/universities/{id}` → idempotent 204
      - `DELETE /api/applicants/me/shortlist/universities/{id}` → idempotent 204
- [x] A missing profile or university returns 404, not a silent no-op.
- [x] Tests: add/remove idempotency, ownership, unknown ids.
- [x] Check: `./mvnw test`; curl proves an applicant only sees their own list.

**Decision:** the shortlist write endpoints are idempotent (204) because the UI
uses a toggle; the GET list is the source of truth.

---

## Phase 3 — `UniversityPage` UI

- [x] `types/university.ts`, `api/universities.ts` using the shared axios client.
- [x] `UniversityPage` at `/universities`:
      - keyword + country/city/programme/degree/tuition filters,
      - result cards with ranking, programme count and "from" tuition,
      - detail dialog with every programme and its eligibility gaps,
      - comparison dialog for 2–4 universities,
      - shortlist toggle plus a shortlist dialog (view and remove).
- [x] Loading skeletons, error alert with retry, explicit empty state and
      pagination, following `view/DESIGN.md`.
- [x] Add the page to `AppHeader` and `App.tsx` under `ProtectedRoute`.
- [x] Check: `npm run build` passes; the page works against the running backend.

---

## Definition of done (F3)

- [x] An applicant can search, filter and open a university with its programmes.
- [x] Eligibility reflects the applicant's saved GPA and language score.
- [x] Comparison works for 2–4 universities and preserves order.
- [x] Shortlist add/remove survives a refresh and is private to the applicant.
- [x] `./mvnw test` and `npm run build` pass; endpoints exercised with curl.

## Risks / watch-outs

- **Currency:** tuition limits across currencies are not comparable without FX
  rates; the currency filter is required and honest.
- **Eligibility data:** a missing GPA or test score must never look like a
  rejection; show "add your GPA" instead.
- **Lazy loading:** programme lists are only loaded in detail/compare, inside
  the service transaction.
- **Shortlist ownership:** always derive the profile from the JWT principal.
