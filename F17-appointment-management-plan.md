# F17 — Appointment Management: phased plan

F17 is Sprint 2, order 5. An applicant books real world appointments that belong
to one application: embassy visa interviews, biometrics, language tests, medical
examinations and university interviews. They can reschedule, mark one completed
or cancel it, and each appointment produces an in-app reminder automatically.

The feature is a **vertical slice**: migration → enum → entity → repository →
DTO → service → controller → tests → React page → docs.

| Phase | Outcome | Status |
| --- | --- | --- |
| 1 | Flyway `V11`, enums, `Appointment` entity, `AppointmentRepository`, reminder link | Done |
| 2 | DTOs + `AppointmentService` (schedule, list, detail, reschedule, status) | Done |
| 3 | `AppointmentController`, ownership and error handling | Done |
| 4 | Backend tests (`AppointmentServiceTest`) | Done |
| 5 | Frontend types, API client, option helpers | Done |
| 6 | `AppointmentPage`, route, navigation | Done |
| 7 | End-to-end verification, docs update, merge to `develop` | Done |

## Scope from the plan documents

`sprint-breakdown.md`, F17:

- Flyway `V11`: `appointments`
- Create, view, update and cancel endpoints
- Auto-create a reminder when an appointment is created

`class-info.md`:

- `Appointment` belongs to `Application`; `Reminder` gets an optional
  `appointment` link (the `V9` file already says that link arrives with F17).
- `AppointmentService.schedule(), reschedule(), cancel()`.

## Decisions taken up front

| Question | Decision | Why |
| --- | --- | --- |
| Which controller? | New `AppointmentController` with explicit paths | Both `/api/applications/{id}/appointments` and `/api/appointments/{id}` are needed; a class level prefix cannot produce both. Same reason `TaskController` exists for F18. |
| Cancel = delete or status? | Status `CANCELLED`, never a row delete | The applicant must still see that they cancelled it, and the audit trail stays. |
| Terminal states | `COMPLETED` and `CANCELLED` cannot change again (`409`) | Prevents "resurrecting" a cancelled appointment by accident. |
| Reminder timing | `scheduledAt` minus `app.appointments.reminder-lead-hours` (default 24) | Reuses F8's reminder table instead of inventing a second notification system. |
| `title` | Optional, defaults to the human label of the type | Keeps the create form short; `"Embassy interview"` is a sensible default. |
| Update semantics | `PATCH` with nullable fields: only non-null values change | Simple partial update, matches `PATCH /api/tasks/{id}/status` in shape. |
| Past times | Rejected on create/reschedule (`400`) | Booking an appointment in the past is always a mistake. Checked in the service with an injected `Clock` so it is testable. |

## Endpoints

```
POST   /api/applications/{applicationId}/appointments        201  schedule
GET    /api/applications/{applicationId}/appointments        200  paged list
GET    /api/appointments/{id}                                200  detail
PATCH  /api/appointments/{id}                                200  edit / reschedule
PATCH  /api/appointments/{id}/status                          200  complete / cancel
```

All require `APPLICANT`. Ownership is resolved application → profile → user, so
another applicant's id is a `404`, never a `403` (no existence leak).

---

## Phase 1 — Schema, enums, entity, repository

**`V11__create_appointments.sql`**

- `appointments` table: `id`, `application_id`, `type`, `title`, `location`,
  `scheduled_at TIMESTAMPTZ`, `status`, `notes TEXT`, `created_at`,
  `updated_at`.
- `fk_appointments_application` → `applications(id)` `ON DELETE CASCADE`
  (deleting an application removes its appointments).
- CHECK constraints for `type` and `status`, mirroring the enums exactly.
- Indexes: `(application_id, scheduled_at)` for the list,
  `(status, scheduled_at)` for future "upcoming appointments" queries.
- `ALTER TABLE reminders ADD COLUMN appointment_id` with the FK in a `DO` block
  guard, plus `CREATE INDEX IF NOT EXISTS`. Idempotent, because the shared
  database has drifted before (see `docs/database-migrations.md`).

**Enums**

- `AppointmentType`: `EMBASSY`, `BIOMETRICS`, `LANGUAGE_TEST`, `MEDICAL`,
  `UNIVERSITY_INTERVIEW`, `OTHER`.
- `AppointmentStatus`: `SCHEDULED`, `COMPLETED`, `CANCELLED`.

**Entity `Appointment`**

- `@ManyToOne(optional = false) Application application`
- `type`, `title`, `location`, `scheduledAt`, `status`, `notes`
- `reschedule(LocalDate/LocalDateTime/Instant)` sets a new time only while
  `SCHEDULED`; returns whether it changed so the caller knows to refresh the
  reminder.
- `complete()` / `cancel()` — small methods, same style as `Task.changeStatus`.
- No `@OneToMany` back to reminders (reminders point at appointments, not the
  other way round, so there is no cycle).

**`Reminder`**

- Add optional `@ManyToOne Appointment appointment` and a second constructor
  that takes it. Keep the task constructor untouched.

**`AppointmentRepository`**

- `findByApplicationId(UUID, Pageable)`
- `findByIdAndApplicationProfileUserId(UUID, UUID)` — ownership in the query,
  same pattern as `TaskRepository`.
- `List<Appointment> findByApplicationIdOrderByScheduledAtAsc(UUID)` for the
  tests and future dashboard use (only if actually needed — no speculative
  queries).

**Exit check:** `./mvnw -DskipTests compile` passes, migration applies,
`ddl-auto=validate` accepts the entity.

---

## Phase 2 — DTOs and `AppointmentService`

**DTOs (records + Bean Validation)**

| DTO | Fields |
| --- | --- |
| `CreateAppointmentRequest` | `type` (`@NotNull`), `title` (`@Size(max=180)`), `location` (`@Size(max=200)`), `scheduledAt` (`@NotNull`, ISO instant), `notes` (`@Size(max=1000)`) |
| `UpdateAppointmentRequest` | same, all optional (partial patch) |
| `UpdateAppointmentStatusRequest` | `status` (`@NotNull`) |
| `AppointmentResponse` | `id`, `applicationId`, `universityName`, `programName`, `type`, `title`, `location`, `scheduledAt`, `status`, `notes`, `reminderAt`, `createdAt`, `updatedAt` |

`CreateAppointmentRequest` trims text in the compact constructor, like
`CreateApplicationRequest`; it never trims anything secret because there is
nothing secret here.

**`AppointmentService`** (dependencies: `AppointmentRepository`,
`ApplicationRepository`, `ApplicantProfileRepository`, `ReminderRepository`,
`Clock`, `@Value("${app.appointments.reminder-lead-hours:24}")`)

- `schedule(userId, applicationId, request)`:
  require owned application, reject a past `scheduledAt`, default a blank
  `title` from the type, save, then `createReminder`.
- `list(userId, applicationId, page, size)`: ownership check first (404 when the
  application is not the caller's), then page sorted by `scheduledAt ASC`.
- `detail(userId, appointmentId)`.
- `update(userId, appointmentId, request)`: only `SCHEDULED`, only non-null
  fields change, a new time must be in the future; refresh the reminder when the
  time changed (message and `remindAt`).
- `changeStatus(userId, appointmentId, status)`: `SCHEDULED` only; `COMPLETED`
  and `CANCELLED` are terminal (`409 Conflict`); moving to either terminal state
  dismisses the appointment's reminder.
- `createReminder` / `refreshReminder` / `dismissReminder` private helpers keep
  the reminder rules in one place and never throw when a reminder is missing.

Business rules stay here, not in the controller and not in React.

**Exit check:** compile + unit tests for each branch.

---

## Phase 3 — Controller

`AppointmentController`, `@RestController`, `@Validated`,
`@PreAuthorize("hasRole('APPLICANT')")`, explicit method paths:

- `POST /api/applications/{applicationId}/appointments` → `201`
- `GET  /api/applications/{applicationId}/appointments?page=&size=` → `200`
- `GET  /api/appointments/{id}` → `200`
- `PATCH /api/appointments/{id}` → `200`
- `PATCH /api/appointments/{id}/status` → `200`

`page`/`size` use the same `@Min`/`@Max` bounds as `ApplicationController`.
Controllers only map HTTP to the service; no ownership logic, no reminder logic.

**Exit check:** all five endpoints answer correctly through Postman/curl, with
`401` without a token and `403` for an admin.

---

## Phase 4 — Backend tests

`AppointmentServiceTest` (Mockito, no database), covering:

1. `schedule` saves the appointment and one `IN_APP` reminder at
   `scheduledAt - 24h`.
2. `schedule` defaults a blank title from the type.
3. `schedule` rejects a past time with `400`.
4. `schedule` returns `404` when the application is not the caller's.
5. `list` returns `404` for a foreign application.
6. `detail` returns `404` for a foreign appointment.
7. `update` changes only the supplied fields and refreshes the reminder.
8. `update` rejects a past time and a non-`SCHEDULED` appointment (`409`).
9. `changeStatus(CANCELLED)` dismisses the reminder.
10. `changeStatus` on a terminal appointment returns `409`.
11. `changeStatus(null)` returns `400`.

Entity level: `AppointmentTest` for `reschedule`, `complete`, `cancel` guards.

`./mvnw test` must be green before Phase 5.

---

## Phase 5 — Frontend data layer

- `view/src/types/appointment.ts`: `AppointmentType`, `AppointmentStatus`,
  `AppointmentRecord`, `CreateAppointmentInput`, `UpdateAppointmentInput`,
  `AppointmentStatusUpdate`. No `any`.
- `view/src/api/appointments.ts`: `createAppointment`, `listAppointments`,
  `getAppointment`, `updateAppointment`, `updateAppointmentStatus`. Everything
  through `api/client.ts`.
- `view/src/lib/appointment-options.ts`: labels and badge tones for both enums,
  in the style of `application-options.ts`.
- `types/reminder.ts`: add `appointmentId: string | null` (the backend response
  gains it) and render it on `ReminderPage` as an appointment tag.

---

## Phase 6 — `AppointmentPage`

Layout follows `DESIGN.md` and the existing pages (no loose values, tokens and
`title-*`/`caption-*` classes only):

- Application picker on the left, same card pattern as `ApplicationTrackingPage`.
- Right column: upcoming/past appointment list for the selected application,
  each row showing type badge, title, local date and time, location and status.
- `Schedule appointment` action opens a `Dialog` with type, title, location,
  date-time (`datetime-local` → `toISOString()`), notes.
- Row actions for `SCHEDULED` rows: `Reschedule` (same dialog, prefilled),
  `Mark completed`, `Cancel` (with confirmation).
- Loading skeletons, error `Alert` with retry, and an empty state pointing at
  the Timeline page when no application exists.
- Success feedback via a short inline confirmation, not a toast library.
- Route `/appointments` inside `ApplicantRoute`, nav entry in `AppHeader`.

---

## Phase 7 — Verification and documentation

- `./mvnw test` (from the repo root)
- `cd view && npm run typecheck && npm run lint && npm run build`
- Live smoke test: login as an applicant, create an application, schedule an
  appointment, list it, reschedule it, cancel it — confirm the reminder appears
  on `ReminderPage` and is dismissed after cancelling.
- Update `sprint-breakdown.md` (checkboxes, ledger `V11` = applied, next free
  `V12`), `class-info.md` (Appointment built, controller/service/repository
  entries, reminder link) and `AGENTS.md` §8.
- Update `docs/database-migrations.md` "next free number".
- Commit on `feature/F17-appointment-management`, merge to `develop`.

## Risks

| Risk | Mitigation |
| --- | --- |
| `datetime-local` timezone drift | Convert with `new Date(value).toISOString()`; the backend stores `Instant` and the UI formats back to local time. |
| Reminder duplicates after a reschedule | The reminder is looked up by `appointment_id` and updated, not re-inserted. |
| Cancelled appointments still producing reminders | Cancelling dismisses the reminder, and the F8 dispatcher only sends `PENDING` ones. |
| A second appointment reminder for the same appointment | `findFirstByAppointmentIdOrderByCreatedAtDesc` returns the newest row only; there is one reminder per appointment by construction. |
| Editing `V11` after it is applied | Follow `docs/database-migrations.md`; the migration is written idempotently so `repair` + `migrate` is safe for the other contributor's database. |

## Verification record

- `./mvnw test` — **203 tests, 0 failures, 0 errors** (17 new: 13 service + 5 entity
  cases inside `AppointmentTest`, plus the existing suite).
- `npm run typecheck` and `npm run build` — pass. `npm run lint` could not run in
  this environment: the `oxlint` binary dies with `Illegal instruction`, even for
  `--version`, so it is a tooling issue, not a finding. CI runs it.
- Live API smoke test against Neon (`V11` applied, `ddl-auto=validate` accepted
  the entity):
  - create → `201`, reminder created at `scheduledAt - 24h` with `appointmentId`
    set and `taskId` null;
  - list → one row, ordered by `scheduledAt`;
  - reschedule → `200`, the same reminder moved (message updated, still one row);
  - cancel → `200`, reminder dismissed and gone from the default list;
  - cancel again → `409`; past time → `400`; no token → `401`;
  - another applicant's appointment (detail, list, cancel) → `404`;
  - admin on the applicant endpoint → `403`.
