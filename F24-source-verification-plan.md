# F24 Information Source Verification — build plan

Branch: `feature/F24-source-verification`. Migration `V18` (planned as `V17`).

## Model

`verification_records` holds the **latest** check of one reference record, unique
per `(target_type, target_id)`. A record without a row was never checked and is
listed as `PENDING`. `target_id` points at five different tables, so it is not a
foreign key: the service checks that the record exists, and
`AdminReferenceService` removes the row when the record is deleted.

## Endpoints (`DataSourceController`, ADMIN only)

- `GET /api/admin/verifications?type=UNIVERSITY&q=&page=&size=` → every record of
  that type with its status, checker, date, notes and source
- `PATCH /api/admin/verifications/{type}/{targetId}`
  `{ "status": "VERIFIED" | "OUTDATED", "notes": "..." }` → 200

## Rules

- The checker is always the signed-in admin.
- Approving a collected update (F23) marks its record verified and links the
  source, because an admin has just reviewed exactly that data.
- A daily job marks checks older than 180 days outdated
  (`VERIFICATION_MAX_AGE_DAYS`). `verified_by` is then empty, meaning the system.
- Programs and departments are not verified separately; they are not part of
  `ReferenceDataType`.

## Done when

- [x] `VerificationServiceTest` passes
- [x] all five types listed, checked and cleaned up on the running app
- [x] full backend suite and frontend build pass
