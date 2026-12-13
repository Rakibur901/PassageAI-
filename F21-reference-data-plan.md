# F21 — Reference Data Management: 4-Phase Plan

F21 is Sprint 1, order 2. It is admin-only and it unblocks the four search
features (F3 universities, F4 occupations, F5 hospitals, F6 scholarships).
Build it as a vertical slice: schema → domain → API → UI.

| Phase | Outcome | Status |
| --- | --- | --- |
| 1 | Flyway schema + sample seed | Done |
| 2 | Entities, enums, repositories, DTOs | Done |
| 3 | Admin-only CRUD API | Done |
| 4 | `AdminDashboard` UI + tests | Done (build + API verified) |

Model and endpoints follow `class-info.md`:

- Entities: `University`, `Program`, `Scholarship`, `Occupation`, `Hospital`,
  `Department`, `VisaRequirement`.
- Enums: `DegreeLevel`, `FundingType`, `DemandLevel`, `DocumentType`.
- Endpoints: `CRUD /api/admin/{universities|programs|scholarships|occupations|hospitals|departments|visa-requirements}`
  plus `GET /api/admin/stats`.

---

## Phase 1 — Schema and seed (done)

- [x] `V3__create_reference_data.sql` creates the seven tables with UUID PKs,
      `created_at` / `updated_at`, foreign keys, unique keys and enum check
      constraints.
- [x] Child tables for the two value collections:
      `occupation_skills` (`List<String>` in the model) and
      `visa_requirement_documents` (`Set<DocumentType>`).
- [x] `V4__seed_reference_data.sql` seeds a moderate dataset with fixed UUIDs:
      8 universities, 18 programs, 9 scholarships, 10 occupations
      (46 skills), 6 hospitals, 12 departments, 6 visa requirements
      (38 required-document rows).
- [x] Verified on a disposable Postgres 16 instance: V1–V4 apply cleanly, no
      orphan rows, `ON DELETE CASCADE` / `SET NULL` behave as intended, and an
      invalid enum is rejected by the check constraint.

**Mapping note for Phase 2:** `requiredSkills` and `requiredDocuments` are
`@ElementCollection`s, not Postgres arrays, so they stay portable and queryable
for F4/F10 filters.

---

## Phase 2 — Domain layer (done)

Goal: the backend can read and persist reference data, with no HTTP yet.

- [x] Add enums `FundingType`, `DemandLevel`, `DocumentType` in `entity/`
      (`DegreeLevel` already exists). Keep `@Enumerated(EnumType.STRING)`.
- [x] Add the seven entities extending `BaseEntity`, with a `protected` no-arg
      constructor and a public constructor for required fields. No setters
      unless a field genuinely changes; expose intent methods instead.
      - `University` `1—* Program`, `1—* Scholarship` (optional owner)
      - `Hospital` `1—* Department`
      - `Program.university`, `Department.hospital` as `@ManyToOne(LAZY)`
      - `Occupation.requiredSkills` and `VisaRequirement.requiredDocuments` as
        `@ElementCollection` with the matching join tables from V3.
- [x] Repositories: one `JpaRepository` per aggregate root
      (`University`, `Scholarship`, `Occupation`, `Hospital`,
      `VisaRequirement`) and `ProgramRepository`, `DepartmentRepository`.
- [x] Response DTOs in `dto/` (records). Never return entities from a controller.
- [x] Mapping helpers (service-side or small mappers) from entity → response.
- [x] Tests: entity construction, collection mapping, and a repository test for
      the FK joins.
- [x] Check: `./mvnw test` passes and `ddl-auto=validate` accepts every entity
      against V3.

**Decision (settled):** list/search lives in the repositories as derived query
methods returning `Page`, with `Pageable` and `@EntityGraph` for the
`Program`/`Department`/`Scholarship` joins. No Specifications; Phase 3 reuses
this. `Occupation.requiredSkills` and `VisaRequirement.requiredDocuments` use
`@BatchSize(50)` so a page of rows does not trigger N+1 collection loads.

---

## Phase 3 — Admin CRUD API (done)

Goal: an `ADMIN` can create, read, update and delete every reference entity.

- [x] Request DTOs with Bean Validation (`@NotBlank`, `@Size`, `@Positive`,
      `@DecimalMin`, `@NotNull` for enums/FKs). Normalize strings at the DTO
      boundary (trim; uppercase ISO currency codes) in `TextNormalizer` before
      validation runs.
- [x] `AdminReferenceService` with `@Transactional` writes:
      - list (paginated, optional `q` search), get by id, create, update,
        delete
      - resolve `universityId` / `hospitalId` FKs and return 404 when missing
      - translate duplicate unique keys into 409 (via
        `GlobalExceptionHandler` on `DataIntegrityViolationException`)
      - cross-field rules: salary and currency, funds and currency must be
        provided together
- [x] `AdminController` under `/api/admin/**`:
      - `GET` list + `GET /{id}` + `POST` (201) + `PUT` + `DELETE` (204)
      - `GET /api/admin/stats` for dashboard counts
      - no business logic in the controller
- [x] `SecurityConfig`: added `.requestMatchers("/api/admin/**").hasRole("ADMIN")`
      before the authenticated catch-all. Verified an `APPLICANT` token gets 403.
- [x] Provision one admin user (role is never chosen at registration):
      `AdminBootstrap` reads `ADMIN_EMAIL` / `ADMIN_PASSWORD` on startup and
      creates the first admin only if that email does not exist. No seeded
      password in a committed migration.
- [x] Confirm the single `@RestControllerAdvice` shape is used for 400/404/409
      and field errors.
- [x] curl checks for every resource: happy path, validation failure,
      duplicate, missing FK, applicant token → 403, no token → 401.
- [x] Check: `./mvnw test` passes (42 tests); no entity is serialized directly.

**Notes:**
- `PageResponse<T>` wraps Spring's `Page` so the frontend never depends on
  Spring's serialized page shape. `page` is zero-based; `size` is capped at 100.
- `POST` returns 201 without a `Location` header (the client reloads the list
  instead of following the resource URL). Add `Location` if a consumer needs it.
- The smoke test (70 assertions) ran against a live backend + Neon, then removed
  its own rows and temporary users. Seed counts were unchanged afterwards.

---

## Phase 4 — `AdminDashboard` UI (done)

Goal: the demo can add a university, program, scholarship, occupation and
hospital through the UI, and the search pages see the new rows.

- [x] `view/src/types/reference.ts` mirroring the backend response DTOs.
- [x] `view/src/api/admin.ts` using only the shared axios client.
- [x] `AdminDashboard` page with a tab per entity, a paginated table, and a
      create/edit modal form. Delete asks for confirmation and warns about
      cascades.
- [x] Follow `view/DESIGN.md`: Manrope, Phosphor icons, indigo + warm sand
      tokens, skeleton rows for loading, and explicit empty and error states.
- [x] Role-aware routing/nav: `AdminRoute` guards `/admin`; the header link is
      only rendered for `ADMIN`.
- [x] Client-side checks are UX only; the backend stays authoritative.
- [x] Check: `npm run build` passes (the real frontend gate).

**How it is built:** `resource-config.tsx` describes each resource once
(label, icon, columns, fields, validation); `AdminResourceTable` and
`AdminRecordForm` render from that config, so all seven resources share one
table and one form. The dashboard also loads `universities` and `hospitals`
as select options for the program/department/scholarship/scholarship FK fields.

**Still to do by hand:** click through `/admin` once in a browser with a real
admin login to confirm the visual flow. The API calls the page makes were
verified end to end, but the smoke test drove them with curl, not the UI.

---

## Definition of done (F21)

- [x] Migrations apply cleanly on a fresh database.
- [ ] Admin can CRUD every reference entity through `AdminDashboard`.
      All seven resources are wired; the API side is verified, a browser
      click-through is still owed.
- [x] Applicant and anonymous requests to `/api/admin/**` are rejected
      (401 without a token, 403 with an `APPLICANT` token).
- [x] Validation, duplicate and missing-FK errors are clear and consistent
      (400 with `fieldErrors`, 409, 404).
- [x] Seed data is enough to demo F3, F4, F5 and F6 without manual entry.
- [x] `./mvnw test` (42 tests) and `npm run build` pass; the endpoints were
      exercised with curl (70 assertions).
- [x] Merged to `develop` on `feature/F21-reference-data` (Sprint 1 closed).

## Risks / watch-outs

- **Enum drift:** the DB check constraints in V3 must match the Java enums
  exactly; a new enum value needs a new migration.
- **Admin bootstrap:** solved with env-driven `AdminBootstrap`. On a fresh
  environment set `ADMIN_EMAIL` and `ADMIN_PASSWORD` for one startup; the
  password is at least 8 characters and is only used if the email is new.
  Unset both afterwards. Never commit the real values.
- **FK on delete:** deleting a university cascades its programs but only nulls
  a scholarship's `university_id`; the UI warns before delete, and the smoke
  test confirmed both behaviours.
- **Pagination:** list endpoints must be paginated from the start (AGENTS rule),
  even though the seed is small.
- **No entity leaks:** map to DTOs, especially for `Program.university` and
  `Department.hospital`, to avoid lazy-loading and recursion problems.
