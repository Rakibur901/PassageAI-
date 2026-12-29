# F19 Departure Planning — build plan

Branch: `feature/F19-departure-planning`. F20 (arrival) builds on it.

## Change to the original plan

The plan had no migration here. The checklist needs a date to count from, and
`applications.target_intake` is free text, so `V16` adds
`applications.departure_date` and `applications.arrival_date` (F20 uses the
second one). `reference_sources` moves to `V17` and `verification_records` to `V18`.

## Endpoints

- `GET /api/applications/{id}/departure-plan` → 200; `tasks` is empty before the plan exists.
- `POST /api/applications/{id}/departure-plan` `{ "date": "2027-08-20" }` → 200.
  Creates the tasks, or moves them when the date changes.

`APPLICANT` only; another applicant's application is a 404. A date in the past or
after the saved arrival date is a 400.

## Rules (`PlanningService`)

- 11 fixed task templates, due a set number of days before departure. Dates that
  already passed are clamped to today, as in F7.
- Moving the date keeps each task's status. Reminders of the moved tasks are
  deleted because their text holds the old date; the F8 job creates new ones.
- `documentsToCarry` reuses the F10 checklist for the destination visa.
- Tasks are normal `tasks` rows, so `PATCH /api/tasks/{id}/status` works on them.

## Effect on earlier features

- **F7:** regenerating the timeline used to delete every task of the application.
  It now keeps `DEPARTURE` and `ARRIVAL` tasks (`Application.clearTimelineTasks`).
- **F18:** progress, task counts and the timeline ignore travel tasks. Otherwise
  creating a departure plan would lower the progress of a finished application.

## Done when

- [x] `PlanningServiceTest` covers dates, clamping, moving, reminders, progress,
      timeline regeneration and ownership
- [x] checked against the running app and through the page
- [x] full backend suite and frontend build pass
