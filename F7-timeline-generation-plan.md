# F7 — Timeline Generation: 4-Step Plan

F7 is Sprint 2, order 2. An applicant creates an application for a university
program, and the backend builds a rule-based timeline of tasks from the
program's deadline and the usual study-abroad requirements. The applicant then
sees the tasks ordered by due date.

| Step | Outcome | Status |
| --- | --- | --- |
| 1 | Schema, enums, entities and repositories | Done |
| 2 | Application + timeline API with generation rules and tests | Done |
| 3 | `TimelinePage` UI | Done |
| 4 | Verification and merge to `develop` | Done |

Endpoints (from `class-info.md`, F7 scope):

```
POST /api/applications
GET  /api/applications?page=&size=
GET  /api/applications/{id}
POST /api/applications/{id}/timeline
GET  /api/applications/{id}/timeline
```

`PATCH /api/tasks/{id}/status` and `GET /api/applications/{id}/progress`
belong to F18 and are left for that feature. F7 only creates and displays the
timeline.

---

## Step 1 — Schema, enums, entities and repositories

- [x] Enums: `ApplicationStatus`, `TaskCategory`, `TaskStatus`, `Priority`
      exactly as listed in `class-info.md`.
- [x] Flyway `V8__create_applications.sql`: `applications`, `timelines`,
      `tasks` with cascading FKs, unique timeline per application, and
      `(application_id, due_date)` index for the ordered task list.
- [x] `Application` entity: applicant profile, university, program, target
      intake, status (`DRAFT` by default), submitted timestamp, one timeline and
      its tasks. `changeStatus()` and `calculateProgress()` live on the entity.
- [x] `Timeline` entity: one per application, start date, target date,
      generated timestamp, `regenerate()`, `getNextDueTask()`.
- [x] `Task` entity: application, optional timeline, category, title,
      description, due date, priority, status, completed timestamp,
      `markDone()` and `isOverdue()`.
- [x] Repositories: applications by profile and by id + profile; timeline by
      application; tasks by application ordered by due date.

**Decision:** an application belongs to the `ApplicantProfile`, not the `User`,
because a timeline is about a specific applicant's plans. Creating an
application therefore requires a profile and returns 404 with a clear message
when one does not exist yet.

---

## Step 2 — Application + timeline API with generation rules and tests

- [x] `POST /api/applications` takes `universityId`, `programId` and
      `targetIntake`; the program must belong to the chosen university.
      Returns 201 with the application and its generated timeline.
- [x] `GET /api/applications` lists only the signed-in applicant's
      applications, newest first, paginated.
- [x] `GET /api/applications/{id}` returns one application owned by the caller.
- [x] `POST /api/applications/{id}/timeline` regenerates the timeline in place
      (same application, fresh tasks) so deadline changes can be picked up.
- [x] `GET /api/applications/{id}/timeline` returns the timeline with tasks
      ordered by due date, then title.
- [x] `TimelineService` rules use the program's application deadline (fallback:
      today + 90 days) and produce requirements before it: passport check,
      language test, recommendation letters, transcripts, SOP, CV, proof of
      funds, application form, fee and submission, with sensible priorities.
      Due dates that would fall in the past are clamped to today.
- [x] Ownership is enforced in the repository query; another applicant's
      application is a 404.
- [x] Unit tests: generation offsets, clamping, priorities, ordering and
      `getNextDueTask`; application creation, program/university mismatch,
      missing profile, ownership on every operation, regeneration replacing
      tasks, progress calculation.

**Decision:** the timeline is generated when the application is created, even
though the explicit `POST /{id}/timeline` endpoint also exists. An application
without tasks would break the page, and regeneration is then only needed when
the underlying deadline changes.

---

## Step 3 — `TimelinePage` UI

- [x] `types/application.ts`, `api/applications.ts` through the shared client.
- [x] `TimelinePage` at `/timeline`:
      - new-application card: university select, program select (loaded from the
        chosen university), intake field prefilled from the program,
      - application list to switch between applications,
      - timeline panel with application details and tasks ordered by due date,
      - due date, category, priority and status per task; overdue tasks marked,
      - loading skeletons, error alert with retry, and empty states for no
        applications and no tasks.
- [x] Follow `view/DESIGN.md`; reuse `Card`, `Input`, `Select`, `Badge`,
      `EmptyState`, `Alert` and `Skeleton`.
- [x] Add the page to `AppHeader` and `App.tsx` under `ProtectedRoute` for
      applicants.
- [x] Check: `npm run build` passes and the page works against the backend.

---

## Step 4 — Verification and merge

- [x] `./mvnw test` passes with no other Maven run active.
- [x] HTTP smoke suite covers create (and auto-generated timeline), list,
      detail, regeneration, ordering, ownership, invalid program/university,
      missing profile and unauthenticated access.
- [x] `npm run build` passes.
- [x] Merge `feature/F7-timeline-generation` into `develop` and mark F7 done in
      `sprint-breakdown.md`.

## Risks / watch-outs

- **Deadlines pass:** tasks are generated with dates relative to the deadline;
  `isOverdue()` is computed, never stored as a status.
- **No intake date:** the target intake is free text, so the timeline ends at
  the program application deadline. Visa, departure and arrival tasks arrive
  with F10/F19/F20.
- **Regeneration:** clearing tasks is deliberate; F18 will persist task status,
  and a manual status reset is acceptable when the deadline itself changed.
- **Ownership:** always resolve the application through the caller's profile id.
