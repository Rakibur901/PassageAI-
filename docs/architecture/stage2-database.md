# Stage 2 database contract (implemented versus planned)

Only `V1`–`V3` are implemented. All other entities in
[PROJECT_CONTEXT.md §4](../../PROJECT_CONTEXT.md#4-relational-schema--data-dictionary-design-blueprint)
are **design only**. No identity, catalog, or review HTTP routes exist yet.

## Entity relationships (implemented)

Mermaid ER relationships below are solid, not dotted UML dependencies.

```mermaid
erDiagram
    COUNTRIES ||--o{ APPLICANT_PROFILES : "nationality/current/destination"
    USERS ||--o| APPLICANT_PROFILES : owns
    USERS ||--o{ REFERENCE_SOURCES : creates
    REFERENCE_SOURCES ||--o{ SOURCE_SNAPSHOTS : captures
    USERS ||--o{ SOURCE_SNAPSHOTS : verifies
    SOURCE_SNAPSHOTS ||--o{ VERIFICATION_RECORDS : records
    USERS ||--o{ VERIFICATION_RECORDS : reviews
```

Nullable relationships: all profile country links, source creator (system
fixture only), snapshot reviewer until reviewed. All FKs restrict deletion;
historical reviews cannot be deleted or edited.

## Class model (implemented)

```mermaid
classDiagram
    RecordTimestamps <|-- Country
    RecordTimestamps <|-- User
    RecordTimestamps <|-- ApplicantProfile
    RecordTimestamps <|-- ReferenceSource
    RecordTimestamps <|-- SourceSnapshot
    User "1" -- "0..1" ApplicantProfile : owner
    Country "1" -- "0..*" ApplicantProfile : optional nationality/current/destination
    User "0..1" -- "0..*" ReferenceSource : creator
    ReferenceSource "1" -- "0..*" SourceSnapshot : source
    User "0..1" -- "0..*" SourceSnapshot : reviewer
    SourceSnapshot "1" -- "0..*" VerificationRecord : decision history
    User "1" -- "0..*" VerificationRecord : reviewer
    class Country {
      UUID id
      String countryCode
      String name
    }
    class User {
      UUID id
      String email
      Role role
      boolean enabled
    }
    class SourceSnapshot {
      UUID id
      String contentHash
      Status verificationStatus
      Instant verifiedAt
    }
```

## Actual startup / future request flow

```mermaid
sequenceDiagram
    participant Operator
    participant Spring as Spring Boot
    participant Flyway
    participant DB as PostgreSQL
    Operator->>Spring: Start backend on a fresh database
    Spring->>Flyway: Run versioned migrations
    Flyway->>DB: V1 identity, V2 provenance, V3 pending fixture
    DB-->>Flyway: Commit + schema history
    Spring->>DB: Hibernate validate mappings (no schema write)
    Spring-->>Operator: Health endpoint ready
    Note over Spring,DB: Stage 3+ requests will use Controller → Service → Repository → entities
    Note over Spring,DB: Stage 4+ reviewed reference publication must be atomic and authorized
```

## Implemented data dictionary and invariants

Every primary key is UUID. `created_at` and `updated_at` are non-null
`TIMESTAMPTZ` on mutable tables; PostgreSQL stores instants, Java maps
`Instant` and API timestamps will use UTC ISO-8601. DB defaults timestamp
rows inserted by SQL; Hibernate manages timestamps for JPA inserts/updates.
`verification_records.reviewed_at` is the immutable event timestamp instead
of editable row timestamps. Stage 3 must normalize emails to lowercase at
registration (the DB also requires lowercase and unique). ISO 3166-1 alpha-2
country codes are uppercase and unique; no currency field exists until a
financial/catalog stage (then ISO 4217 + `NUMERIC`).

| Migration | Table | Key fields / relationships | Enforced checks / indexes |
| --- | --- | --- | --- |
| V1 | `countries` | `id`, `country_code`, `name`, timestamps | unique uppercase 2-letter code |
| V1 | `users` | `id`, `email`, `password_hash`, `role`, `enabled`, timestamps | unique lowercase email; role APPLICANT/ADMIN; no seeded accounts |
| V1 | `applicant_profiles` | `id`, unique `user_id`; nullable `nationality_country_id`, `current_country_id`, `preferred_destination_country_id`; optional name/birth/education/field/GPA/experience/JSONB skills/level; `timezone`, timestamps | all FKs restrict; country FK indexes; nonnegative supplied GPA/experience; full name and nationality nullable for Stage 3 empty profile |
| V2 | `reference_sources` | `id`, unique `base_url`, `name`, `organization`, `source_type`, optional `created_by`, `terms_checked_at`, `allowed_for_collection`, `review_interval_days`, `active`, timestamps | positive review interval; collection requires terms check; creator FK index |
| V2 | `source_snapshots` | `id`, `source_id`, `canonical_url`, `retrieved_at`, SHA-256 `content_hash`, optional storage key/publication and validity dates; status, optional paired `verified_at`/`verified_by`, timestamps | unique source+URL+hash; lowercase hex hash; valid interval; PENDING/APPROVED/REJECTED/STALE; source/reviewer/status+retrieval indexes; fetched evidence immutable |
| V2 | `verification_records` | `id`, `snapshot_id`, `reviewer_id`, `decision`, nonblank `reason`, `reviewed_at` | append-only; reviewer/snapshot indexes; deferred trigger requires a matching review when snapshot status changes away from PENDING |
| V3 | fixture | BD/CA country lookups; `.invalid` source and PENDING snapshot | no reviewed/approved data, no users, no real source claims |

`published_at` is the evidence page's original publication date when known,
not our publication date. A verified status alone does **not** publish a
catalog row. Stage 4 must require both an approved catalog state and approved,
in-date evidence, checking review freshness according to source policy. A
new fetch creates a new snapshot; no update may rewrite its source URL, hash,
retrieval/validity or content key. Approval/rejection/staleness must be a
transaction with ADMIN reviewer, date, reason and matching append-only record.
Allowed status changes are `PENDING → APPROVED/REJECTED` and `APPROVED →
STALE`; rejected/stale evidence cannot be re-approved in place.
PENDING fixture content cannot be treated as reviewed, even if its URL looks
plausible.

## Migration dependency order (not yet created)

1. **Done:** V1 identity/countries → V2 source/snapshot/reviews → V3 pending fixture.
2. Stage 3: refresh sessions and auth/profile workflow; no role-bearing public seed.
3. Stage 4: catalog rows, source-backed visa rules and discovery indexes; FK to
   countries/snapshots; only genuinely reviewed claims may be published.
4. Stage 5: applications, status events, tasks, appointments, reminders.
5. Stage 6: document metadata/checks and required-document rules as needed.
6. Stage 7: finances and assessments, including decimal money.
7. Stage 8: interview/draft state and pgvector chunks/outbox, after the
   embedding model and dimension are chosen.
8. Stage 9: collection/candidate/revision/audit/usage governance.

These are dependencies and stage ownership, **not** promises of exact future
migration numbers or tables already present. FK deletion for future shared
reference entities remains RESTRICT; private children require an explicit
deletion policy.
