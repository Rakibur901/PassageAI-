# F20 Arrival Planning — build plan

Branch: `feature/F20-arrival-planning`. Built on F19: same `PlanningService`,
same `TravelPlanResponse`, same `TravelPlanPanel`. `arrival_date` came with `V16`.

## Endpoints

- `GET /api/applications/{id}/arrival-plan` → 200; `tasks` is empty before the plan exists.
- `POST /api/applications/{id}/arrival-plan` `{ "date": "2027-08-21" }` → 200.

`APPLICANT` only; another applicant's application is a 404.

## Rules

- 10 fixed task templates for the first two weeks: housing, transport,
  enrolment, local registration, banking, doctor and essential services.
- The arrival date cannot be before the departure date, and the departure date
  cannot move past the arrival date (400 both ways, plus a CHECK in `V16`).
- A past arrival date is allowed, because the plan is still useful after landing.
  Due dates that already passed are clamped to today.
- The page suggests the departure date until an arrival date is saved.

## Done when

- [x] `PlanningServiceTest` covers the arrival dates, their order and that the
      departure plan is left alone
- [x] checked against the running app and through the page
- [x] full backend suite and frontend build pass
