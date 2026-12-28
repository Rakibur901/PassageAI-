# F16 Application Readiness Review — build plan

Branch: `feature/F16-readiness-review`. No migration: the review is calculated
on every request, so it cannot go stale.

## Endpoint

- `GET /api/applications/{id}/readiness-review` → 200. `APPLICANT` only; another
  applicant's application is a 404.

## Rules (`ReadinessReviewService`)

The service owns no document, funds or risk rules. It asks the services that do.

| Area | Source | Blocker | Warning |
|---|---|---|---|
| Profile | F2 | — | profile block below full marks |
| English test | F2 | no current test | — |
| Documents | F10 | `MISSING_DOCUMENTS` | `NEEDS_ATTENTION`, `NO_REQUIREMENTS` |
| Proof of funds | F13 | plan not saved, or not passed | — |
| Visa risk | F14 | `HIGH` | `MEDIUM`, or never run |
| Tasks | F18 | — | at least one overdue task |

Verdict: any blocker → `NOT_READY`; otherwise any warning →
`READY_WITH_WARNINGS`; otherwise `READY`.

## Decisions

- **Funds come from F13, not F2.** F2 always checks the latest application, so
  its funds block can be about a different application than the one reviewed.
- **The review never runs a visa risk check.** That would save a row on a GET.
- `VisaRiskService.findLatest()` returns an `Optional`. Catching the 404 from
  `latest()` would leave the review's transaction rollback-only and end in a 500.
- Open tasks are not a warning, because submitting is itself one of the tasks.

## Frontend

`ReadinessReviewPage` at `/readiness-review` ("Final review"). It uses the new
`ApplicationWorkspace` component, which F19 and F20 reuse.

## Done when

- [x] `ReadinessReviewServiceTest` covers each rule and the ownership stop
- [x] checked against the running app: no risk run → 200, foreign id → 404,
      admin → 403, no token → 401
- [x] full backend suite and frontend build pass
