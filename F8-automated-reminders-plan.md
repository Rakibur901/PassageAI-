# F8 — Automated Reminders: 4-Step Plan

F8 is Sprint 2, order 4. The backend creates an in-app reminder for each
unfinished task due within a lookahead window, a scheduled dispatcher marks due
reminders sent, and the applicant sees, filters and dismisses them. A navbar
bell shows the unread (sent) count. Email delivery is reserved for later.

| Step | Outcome | Status |
| --- | --- | --- |
| 1 | Migration, enums, entity and repository | Done |
| 2 | Reminder jobs, list/dismiss API and tests | Done |
| 3 | `ReminderPage` and navbar indicator | Done |
| 4 | Verification and merge to `develop` | Done |

Endpoints (from `class-info.md`, F8 scope):

```
GET   /api/reminders?status=&page=&size=
PATCH /api/reminders/{id}/dismiss
```

The `appointment_id` link from the class model belongs to F17 and is added with
that feature, because `appointments` does not exist yet. F8 reminders point at
an optional task only.

---

## Step 1 — Migration, enums, entity and repository

- [x] Flyway `V9__create_reminders.sql` (V7/V8 were already applied): `reminders`
      with `user_id` (FK `users`, cascade), optional `task_id` (FK `tasks`,
      cascade), `message`, `remind_at`, `channel`, `status`, `sent_at` and audit
      timestamps.
- [x] Constraints: unique `(task_id, remind_at)` to stop duplicate creation,
      channel check (`IN_APP`, `EMAIL`), status check (`PENDING`, `SENT`,
      `DISMISSED`).
- [x] Indexes: `(user_id, status)` for the list and `(status, remind_at)` for the
      dispatcher.
- [x] Enums `ReminderChannel` and `ReminderStatus` exactly as listed in
      `class-info.md`.
- [x] `Reminder` entity extends `BaseEntity`, owns the `user`, optionally the
      `task`, and exposes `markSent()` and `dismiss()`.
- [x] `ReminderRepository`: page by user excluding dismissed / by user and
      status, find by id + user for ownership, pending reminders due by instant,
      and an existence check for idempotent creation.

**Decision:** reminders belong to the login `User`. F8 has no profile
dependency; a reminder still works if the profile is incomplete.

---

## Step 2 — Reminder jobs, list/dismiss API and tests

- [x] `TaskRepository.findUnfinishedDueBy` fetches unfinished tasks due by a
      date with `application`, `profile` and `user` joins, avoiding an N+1.
- [x] `ReminderService.createDueReminders` runs hourly by default, looks ahead
      7 days, and creates one `PENDING` in-app reminder per unfinished task.
      The timestamp is `dueDate - leadDays` at 09:00 UTC (default lead: 3 days),
      so re-running the job is idempotent.
- [x] `ReminderService.dispatchDueReminders` runs every 5 minutes by default and
      marks only `PENDING` reminders with `remind_at <= now` as `SENT`.
- [x] Past reminder timestamps are kept rather than clamped to now: the
      dispatcher sends them on its next pass, and the stable timestamp keeps the
      unique key reliable.
- [x] `ReminderService.list` returns the caller's reminders, newest `remind_at`
      first, hiding `DISMISSED` unless that status is requested.
- [x] `ReminderService.dismiss` sets `DISMISSED`; unknown or foreign reminders
      are 404. Dismissal is intentionally not undone by the creator.
- [x] `ReminderResponse` exposes id, task id/title, message, `remindAt`, channel,
      status, `sentAt` and `createdAt`; it never exposes another user's data.
- [x] `ReminderController` at `/api/reminders`, applicant-only: paginated
      `GET` with an optional status, and `PATCH /{id}/dismiss` returning 204.
- [x] `TimeConfig` provides a single `Clock` bean; tests fix it.
- [x] `SchedulingConfig` enables scheduling unless
      `app.reminders.scheduling-enabled=false`; cron expressions, lookahead and
      lead days are properties with environment overrides.
- [x] Tests: one reminder per due task, duplicate skip, no tasks, dispatch only
      due pending reminders, empty dispatch, default list hiding dismissals,
      status filter, dismiss and foreign ownership.

**Decision:** only in-app delivery is implemented. The `EMAIL` channel and column
exist for a later swap, but no mail is sent.

**Decision:** the creator has no lower date bound, so an unfinished overdue task
also gets a reminder and the dispatcher sends it immediately. This keeps old
tasks actionable without a separate backfill.

---

## Step 3 — `ReminderPage` and navbar indicator

- [x] `types/reminder.ts` and `api/reminders.ts` through the shared axios client.
- [x] `ReminderPage` at `/reminders`:
      - **Show** filter for all / pending / sent,
      - cards with message, task context, status and channel badges, and the
        reminder time,
      - dismiss action that removes the card and decrements the count,
      - loading skeletons, error alert with retry, and an explicit empty state.
- [x] `AppHeader` gains a bell for applicants only. It shows the number of
      **sent** reminders, refreshes every 60 seconds with cleanup, and links to
      `/reminders`.
- [x] Follow `view/DESIGN.md`; reuse `Card`, `Badge`, `Button`, `Select`,
      `EmptyState`, `Alert` and `Skeleton`.
- [x] Add the route under `ApplicantRoute`.

---

## Step 4 — Verification and merge

- [x] `./mvnw test` passes as part of the full suite (183 tests at merge time).
- [x] Flyway validates all migrations and applies V9 to the dev schema; the
      application boots with scheduling enabled.
- [x] A boot check with short cron expressions confirmed the creator and
      dispatcher run and produce one sent plus one pending reminder.
- [x] HTTP smoke: empty list returns 200, unknown dismiss returns 404, no token
      returns 401.
- [x] `npm run build` passes.
- [x] Merge `feature/F8-automated-reminders` into `develop` (`41b7c78`) and mark
      F8 done in `sprint-breakdown.md`.
- [x] `BackendApplicationTests` disables scheduling so the full context test does
      not run jobs against the database.

## Risks / watch-outs

- **Timezone:** reminder timestamps are calendar dates rendered at 09:00 UTC.
  If the product needs a local delivery time, introduce a zone setting rather
  than changing the stored instant silently.
- **Lookahead and lead days:** smaller values mean fewer reminders. Changing
  them only affects future rows because existing timestamps stay stable.
- **Duplicate safety:** the unique `(task_id, remind_at)` key plus the existence
  check protects restarts; changing a task's due date creates a new timestamp
  and therefore a new reminder.
- **Dismissal:** dismissed reminders are not recreated, because the row still
  exists. Deleting them instead would cause the creator to bring them back.
- **Email:** not implemented. It needs a provider, credentials and retry
  handling, so it should be a separate slice.
