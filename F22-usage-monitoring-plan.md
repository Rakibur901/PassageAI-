# F22 Platform Usage Monitoring — build plan

Branch: `feature/F22-usage-monitoring`. Migration `V19`.

## Change to the original plan

The plan had no migration, but nothing recorded activity, so "active users" could
not be counted. `V19` adds `users.last_login_at`, set on login and registration.
A user is **active** when they signed in during the last 30 days. Accounts that
have not signed in since `V19` count as inactive.

## Endpoint

- `GET /api/admin/usage` (ADMIN only) → users, active users, applications in total
  and by status, documents, and reference records by verification state.
  Every status is returned, zeros included. Counts only, no personal data.

`GET /api/admin/stats` keeps its shape; the reference data cards still use it.

## Frontend

`UsageOverview` at the top of `AdminDashboard`: four count tiles and two bar
charts (`BarList`). Plain HTML bars, no chart library. One measure per chart, so
one colour and no legend, and every row prints its value.

## Done when

- [x] `UsageStatsServiceTest` and `AuthServiceTest` pass
- [x] counts follow a new user and application on the running app
- [x] `V1`–`V19` replay on an empty database
- [x] full backend suite and frontend build pass
