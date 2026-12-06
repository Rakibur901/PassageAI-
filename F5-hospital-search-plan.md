# F5 — Hospital Department Search: 3-Phase Plan

F5 is Sprint 1, order 6. An applicant searches hospitals by city and
department, opens a hospital to see its departments and services, and compares
departments. It builds on the F21 reference tables.

| Phase | Outcome | Status |
| --- | --- | --- |
| 1 | Hospital search + detail API | Done |
| 2 | Department compare API | Done |
| 3 | `HospitalPage` UI | Done |

Endpoints (from `class-info.md`):

```
GET /api/hospitals?q=&city=&country=&department=&service=
GET /api/hospitals/filters
GET /api/hospitals/{id}
GET /api/departments/compare?ids=
```

---

## Phase 1 — Hospital search and detail (backend)

- [x] `GET /api/hospitals` with optional filters: keyword (name, city,
      address), country, city, department name, service keyword.
- [x] `HospitalSummaryResponse`: hospital fields plus `departmentCount`.
- [x] `GET /api/hospitals/{id}` returns the hospital with all its departments
      (name, description, services).
- [x] `GET /api/hospitals/filters` returns the distinct countries, cities and
      department names so the UI can offer real choices.
- [x] `HospitalService` + `HealthcareController`; paginated with the shared
      `PageResponse`.
- [x] Search uses `exists` subqueries over departments so a hospital appears
      once even when several departments match.
- [x] Unit tests: blank filters, department/service filtering, 404 detail.
- [x] Check: `./mvnw test`; curl covers search, filters and detail.

**Decision:** hospital search stays on hospitals (not departments) because the
result is a place to go; departments are shown in the detail view and compared
separately, matching the class diagram.

---

## Phase 2 — Department comparison (backend)

- [x] `GET /api/departments/compare?ids=` takes 2–4 unique department ids,
      preserves request order and returns 404 when any id is missing.
- [x] Response reuses `DepartmentResponse` (department + hospital name), so the
      UI can label each column with its hospital.
- [x] Validation: fewer than 2 or more than 4 ids → 400 with a clear message.
- [x] Unit tests: order preservation, missing id, size limits, duplicates.
- [x] Check: `./mvnw test`; curl proves order and error statuses.

---

## Phase 3 — `HospitalPage` UI

- [x] `types/hospital.ts`, `api/hospitals.ts` using the shared axios client.
- [x] `HospitalPage` at `/hospitals`:
      - keyword + country/city/department/service filters,
      - hospital cards with city, address, website and department count,
      - detail dialog listing departments with services,
      - department compare checkboxes and a comparison dialog,
      - loading skeletons, error alert with retry, empty state, pagination.
- [x] Follow `view/DESIGN.md`; reuse `Dialog`, `Card`, `Badge`, `EmptyState`.
- [x] Add the page to `AppHeader` and `App.tsx` under `ProtectedRoute`.
- [x] Check: `npm run build` passes; the page works against the running backend.

---

## Definition of done (F5)

- [x] An applicant can search hospitals by city, department and service.
- [x] A hospital detail shows every department with its services.
- [x] Department comparison works for 2–4 departments and preserves order.
- [x] `./mvnw test` and `npm run build` pass; endpoints exercised with curl.

## Risks / watch-outs

- **Duplicates:** joining departments while filtering would multiply hospital
  rows; `exists` subqueries keep one row per hospital.
- **Services are free text:** filter with a case-insensitive contains, and show
  them as written rather than parsing them.
- **Empty catalogs:** every list needs an empty state that says an admin must
  add data.
- **Pagination:** keep it from the start, even with 6 sample hospitals.
