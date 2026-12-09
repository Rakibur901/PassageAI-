# F18 — Application Progress Tracking: 4-Step Plan

F18 is Sprint 2, order 3. An applicant moves tasks between to do, in progress
and done, and sees the application's progress percentage, task counts and next
due task. F7 creates and displays the timeline; F18 turns it into a tracked
plan. No schema change is needed because F7 already stores tasks and statuses.

| Step | Outcome | Status |
| --- | --- | --- |
| 1 | Task status transitions and ownership queries | Done |
| 2 | Status + progress API with tests | Done |
| 3 | `ApplicationTrackingPage` UI | Done |
| 4 | Verification and merge to `develop` | Done |

Endpoints (from `class-info.md`, F18 scope):

```
PATCH /api/tasks/{id}/status
GET   /api/applications/{id}/progress
```

`class-info.md` lists the task endpoint under `ApplicationController`, but a
class-level `/api/applications` prefix cannot produce `/api/tasks/...`, so a
separate `TaskController` owns it. `GET /api/applications/{id}/timeline` stays
with F7.

---

## Step 1 — Task status transitions and ownership queries

- [x] `Task.changeStatus(TaskStatus)` sets `completedAt` for `DONE` and clears it
      for every other status. `markDone()` delegates to it.
- [x] `OVERDUE` is derived from the due date and is never stored; the service
      rejects it as an update target.
- [x] `TaskRepository.findByIdAndApplicationProfileUserId` enforces ownership in
      the query and fetches `application` and `application.profile`.
- [x] No migration: the F7 `tasks` table already has `status` and
      `completed_at`.

**Decision:** only `TODO`, `IN_PROGRESS` and `DONE` are accepted. Posting
`OVERDUE` returns 400 because it is a computed view, not a stored state.

**Decision:** the first non-`TODO` update moves a `DRAFT` application to
`IN_PROGRESS`. Later statuses (`SUBMITTED`, `VISA_APPLIED`, ...) are never
changed automatically, so the applicant stays in control.

---

## Step 2 — Status + progress API with tests

- [x] `UpdateTaskStatusRequest` validates that a status is present.
- [x] `TaskService.updateStatus` loads the caller's task, validates the target
      status, changes it and returns the mapped task. Unknown or foreign tasks
      are 404; `OVERDUE` is 400.
- [x] `ApplicationProgressResponse` carries application id, application status,
      progress percent, total/completed/in-progress/overdue counts, the next
      unfinished task and the ordered task list.
- [x] `ApplicationService.progress` reuses the existing `requireOwned` helper, so
      another applicant's application is a 404.
- [x] `TaskController` exposes `PATCH /api/tasks/{id}/status` for applicants and
      returns 200 with `TaskResponse`.
- [x] `ApplicationController` exposes `GET /api/applications/{id}/progress`.
- [x] `TaskResponse` returns the **stored** status plus the `overdue` boolean
      instead of synthesizing `OVERDUE`. This keeps "in progress and overdue"
      visible in both fields.
- [x] Tests: each transition, `completedAt` set and cleared, `OVERDUE` rejected,
      unknown/foreign task 404, `DRAFT → IN_PROGRESS`, later statuses untouched,
      progress counts/percent/next task, zero-task application and ownership.

**Decision:** progress and counts are calculated on the backend from the task
list. The UI never derives percentages or overdue counts itself.

---

## Step 3 — `ApplicationTrackingPage` UI

- [x] `types/application.ts` gains `ApplicationProgress`; `api/applications.ts`
      adds `updateTaskStatus` and `getApplicationProgress` through the shared
      axios client.
- [x] `TimelineTaskList` accepts optional `onStatusChange` and
      `updatingTaskId` props and renders a three-state selector. Without the
      props it stays read-only, so `TimelinePage` is unaffected.
- [x] `ApplicationTrackingPage` at `/tracking`:
      - application picker fed by `listApplications`,
      - progress card with percentage bar, application status badge and
        completed / in-progress / overdue counts,
      - next-due task panel and the ordered task list with status controls,
      - loading skeletons, error alert with retry, and empty states for no
        applications and no tasks.
- [x] After each update the page re-reads progress from the API instead of
      calculating locally, and refreshes the selected summary in the picker.
- [x] Follow `view/DESIGN.md`; reuse `Card`, `Progress`, `Badge`, `Select`,
      `EmptyState`, `Alert` and `Skeleton`.
- [x] Add the route under `ApplicantRoute` and a **Tracking** item in
      `AppHeader`.

---

## Step 4 — Verification and merge

- [x] `./mvnw test` passes as part of the full suite (183 tests at merge time).
- [x] HTTP smoke: PATCH returns the updated task, GET progress returns matching
      counts, `OVERDUE` is 400, unknown/foreign ids are 404, no token is 401.
- [x] `npm run build` passes.
- [x] Merge `feature/F18-application-progress-tracking` into `develop`
      (`f223ebd`) and mark F18 done in `sprint-breakdown.md`.

## Risks / watch-outs

- **Derived overdue:** never store `OVERDUE`; `Task.isOverdue()` and the
  response boolean are the only sources of truth.
- **One-way draft transition:** only `DRAFT` moves automatically. Do not reset a
  submitted application because its tasks changed.
- **Regeneration:** F7 regeneration replaces tasks and therefore resets statuses.
  This is deliberate and should only be used when the underlying deadline
  changed.
- **Ownership:** resolve tasks through `application.profile.user.id`, never
  through an id supplied in the request body.
