# Stage 2 API and internal contract

Only `GET /api/v1/health` (and Actuator `/actuator/health`) and FastAPI
`GET /health` are implemented. No new public read, review, profile or
collector endpoints exist in Stage 2. The conventions below constrain the
next stages; route examples are **planned**, not working APIs.

- Browser → Spring `/api/v1` only; Spring Controllers validate/coordinate,
  Services decide, Repositories read/write entities, DTOs cross the boundary.
  Neither entities nor password hashes, private source storage keys, or
  unapproved candidates appear in public responses.
- JSON uses camelCase, UUID strings, UTC ISO-8601 instants, ISO country codes
  and decimal **strings** for money. Use `{code,message,details,requestId,
  timestamp}` errors with `X-Request-Id`; `400` malformed, `401` unauthenticated,
  `403` forbidden, `404` hidden/absent IDs, `409` conflict, `422` business
  validation, `503` unavailable dependency. Do not leak SQL details.
- Future lists: `page` zero-based default 0, `size` default 20 maximum 100,
  response `{items,page,size,total}`; validate nonnegative page, range of
  size, sort against an explicit allowlist, append `id` for a stable tie break.
  Optional country/search/status filters must use indexed server-side
  predicates and never accept a client-supplied approval override. Unknown
  country/status/filter fields return 400, not an unfiltered broad query.
- Future catalog browse returns only reference `APPROVED` **and** snapshot
  `APPROVED` and within explicit validity/review limits; if no verified
  answer exists return `UNAVAILABLE`/empty results rather than a made-up
  rule. Demo previews must be separately authorized and labeled PENDING.
  Legal/medical views require citations/dates and disclaimers.
- `POST /api/v1/admin/snapshots/{id}/reviews` is **planned**, not enabled.
  It requires ADMIN, a real reviewer and reason, optimistic concurrency and
  a DB transaction for snapshot state + append-only record. Stage 9 extends
  that transaction to reference publication/revisions/outbox; Stage 4 needs
  a deliberately protected manual review mechanism before trusted catalogs.

## Internal Python schema (no route yet)

`ai-service/app/schemas/evidence.py` defines strict Pydantic
`ApprovedEvidence` (`snapshot_id`, HTTP(S) `url`, aware `retrieved_at`,
aware `verified_at`, literal `verification_status="APPROVED"`) and
`NoEvidenceResult` (`grounding_status="NO_EVIDENCE"`, `answer=null`, empty
`citations`, `limitations`). Extra fields and naive times are rejected.
They are **shapes for Stage 8 integration**, not proof of approval: Spring
must load authorized evidence and verify the current DB state before sending
it, and the AI service must recheck scope/freshness at retrieval. Neither
the browser nor an external caller may supply an `ApprovedEvidence` as an
authority. No AI internal endpoint is exposed yet.
