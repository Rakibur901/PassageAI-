# F6 — Scholarship Management: 3-Phase Plan

F6 is Sprint 1, order 5. An applicant searches scholarships, filters them by
funding and degree level, sees which deadlines are close, compares up to four,
and shortlists the ones worth applying to. It builds on the F21 reference data
and follows the same shape as F3 (universities).

| Phase | Outcome | Status |
| --- | --- | --- |
| 1 | Search, filters and detail API | Done |
| 2 | Comparison API | Done |
| 3 | `ScholarshipPage` UI | Done |

Endpoints (from `class-info.md`):

```
GET /api/scholarships?q=&country=&fundingType=&degreeLevel=&deadlineBefore=&openOnly=
GET /api/scholarships/filters
GET /api/scholarships/{id}
GET /api/scholarships/compare?ids=
GET/POST/DELETE /api/applicants/me/shortlist/scholarships[/{id}]
```

`/filters` is added during implementation (like F3/F5) so the UI offers the
countries and providers that actually exist instead of hard-coded lists.

---

## Phase 1 — Search, filters and detail (backend)

- [x] `GET /api/scholarships` with optional filters: keyword (name, provider,
      eligibility, country), country, funding type, degree level, deadline
      before a date, and an `openOnly` switch.
- [x] Default order is deadline ascending then name, so the closest closing
      scholarships come first; pagination uses the shared `PageResponse`.
- [x] `ScholarshipSummaryResponse`: the scholarship fields plus `universityName`
      and the computed `open`, `closingSoon` and `daysUntilDeadline`.
- [x] `closingSoon` means open and due within 60 days, so the UI can highlight
      it without doing date arithmetic itself.
- [x] `GET /api/scholarships/{id}` returns one scholarship or 404.
- [x] `GET /api/scholarships/filters` returns the distinct countries and
      providers.
- [x] Keyword search also matches the free-text `eligibility` field; the
      degree-level filter covers the structured eligibility dimension.
- [x] Unit tests: blank filters, normalisation, ordering, computed flags, 404.

**Decision:** the applicant list reuses one flat summary DTO (no nested
entities) because a scholarship has no child rows. Deadline flags are computed
in the service, not the browser, so they stay consistent across clients.
When no deadline filter is set, the service passes a far-future sentinel date
(`9999-12-31`) instead of a null date: PostgreSQL cannot infer the type of a
null bound only to `:deadline is null`, which otherwise fails at runtime.

---

## Phase 2 — Comparison (backend)

- [x] `GET /api/scholarships/compare?ids=` takes 2–4 unique ids, preserves
      request order and returns 404 when any id is missing.
- [x] Duplicates are removed before the size check, matching F3.
- [x] Validation: fewer than 2 or more than 4 ids → 400 with a clear message.
- [x] Unit tests: order preservation, duplicates, size limits, missing id.

---

## Phase 3 — Shortlist (backend) and `ScholarshipPage` (UI)

Backend:

- [x] Flyway `V6__create_scholarship_shortlist.sql`:
      `scholarship_shortlist(id, profile_id, scholarship_id, created_at, updated_at)`
      with cascading FKs and a unique `(profile_id, scholarship_id)`.
- [x] `ShortlistedScholarship` entity + repository; ownership always comes from
      the authenticated principal.
- [x] `GET/POST/DELETE /api/applicants/me/shortlist/scholarships[/{id}]`;
      writes are idempotent 204, a missing profile or scholarship is a 404.
- [x] Unit tests: empty list without a profile, order, add/remove idempotency,
      ownership, unknown ids.

Frontend:

- [x] `types/scholarship.ts`, `api/scholarships.ts` through the shared client.
- [x] `ScholarshipPage` at `/scholarships`:
      - keyword, country, funding type, degree level and deadline filters,
      - "open only" switch, default on,
      - cards with provider, amount, deadline and a closing-soon badge,
      - detail dialog with the full eligibility text and application link,
      - comparison dialog for 2–4 scholarships,
      - shortlist toggle plus a shortlist dialog (view and remove).
- [x] Loading skeletons, error alert with retry, empty state and pagination,
      following `view/DESIGN.md`.
- [x] Add the page to `AppHeader` and `App.tsx` under `ProtectedRoute`.
- [x] Check: `npm run build` passes; run the page against the backend.

---

## Definition of done (F6)

- [x] An applicant can search scholarships by keyword, country, funding type,
      degree level and deadline, with open ones first.
- [x] Closing-soon deadlines are highlighted and comparison works for 2–4.
- [x] Shortlist add/remove survives a refresh and is private to the applicant.
- [x] `./mvnw test` and `npm run build` pass; endpoints exercised with curl.

## Risks / watch-outs

- **Deadlines pass:** a scholarship with a past deadline is still in the table;
  `open` is computed per request, never stored.
- **Free-text eligibility:** the text is written by admins for humans, so it is
  searchable and displayed, not parsed into rules.
- **Mixed currencies:** amounts are not converted; comparisons show the original
  currency and do not rank by amount.
- **Shortlist ownership:** always derive the profile from the JWT principal.
