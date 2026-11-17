# PassageAI — implementation plan (empty repository → demonstrable release)

**Baseline:** v1.0, 2026-11-17. **Status:** final planning baseline; no application has been implemented yet. This file and [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) are the authoritative implementation hand-off. Requirements can be revised later through the change-control section below; deferred decisions are not a reason to halt planning.

Sources: [CSE470 SRS](CSE470_SRS_Team2_PassageAI.docx.md) (feature IDs and scope), [Untitled document](Untitled%20document.md) (architecture guidance), and the user-supplied **MVC/feature-counting excerpt of the CSE470 Project Outline** (binding counting rules; the rest of the outline is still unavailable). Read [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) alongside this plan before starting any stage; it contains the architecture, data flows, database design, API contracts, setup, safety rules and acceptance scenarios.

## Operating agreement

- Implement **one numbered stage at a time**. At the start of a new session, read both plan files, inspect the actual repository, select the next unfinished stage, and implement only that stage. Do not create the entire proposed tree up front.
- A stage is complete only when its vertical slice runs, tests pass, user-visible behavior works, its listed deliverables exist, and the stage record is updated with actual results. “Planned” is not “Done.”
- Follow the SRS's Spring MVC/JPA + React view arrangement; FastAPI and collectors are supporting services, not alternate primary backends. Keep application rules in Spring services, not React or prompts.
- Keep nationality/destination-specific visa rules, deadlines, and health information **in verified data**, never hardcoded into controllers. Show citations and verification dates; never present generated text as official legal or medical advice.
- Keep F1–F24 identifiers stable as **SRS candidate features**, not 24 guaranteed rubric-approved features. A counted feature needs a meaningful demonstrable workflow, purpose, interaction, outcome and acceptance test. Related CRUD is at most part of **one** feature and simple CRUD alone may count as **zero**. Login/registration, logout, password reset, buttons, fields and navigation are uncounted supporting actions. The section faculty decides whether at least 20 substantive features qualify.
- Stage number ≠ SRS sprint number. Preserve the original four-sprint goal table; enter real attainment/deviations in the SRS rather than claiming work was done on schedule.
- **FR-05 is settled:** implement the **SRS** version: hospital and department discovery/comparison by location, services, specialties and relevant healthcare information. Do not implement the untitled document's career/qualification wording as F5; career discovery belongs to F4.

## Stage 1 — Repository and runnable foundation

**Goal:** Start with an empty code repository and finish with a working three-app skeleton and repeatable local setup. **Features:** enabling work; none claimed.

1. Preserve the two supplied documents. Initialize Git; add `.gitignore`, `README.md`, root `.env.example`, and a short runbook. Agree on repository URL, academic integrity rules, ownership, and obtain the **remaining** Project Outline sections before declaring rubric compliance; the MVC/counting excerpt is already available.
2. Install/verify Java 21+, Maven wrapper, Node LTS/npm, Python 3.12+, Docker Compose and PostgreSQL/pgvector access. Choose supported compatible versions and pin them in the repository. Use local pgvector PostgreSQL plus S3-compatible MinIO for development; document Neon + R2/S3 for deployment.
3. Bootstrap `frontend/` (Vite React/TypeScript, Tailwind, shadcn/ui), `backend/` (Spring Boot Web MVC, Validation, JPA, Security, PostgreSQL, Flyway, Actuator, tests), `ai-service/` (FastAPI/Pydantic/pytest). Introduce `data-collection/` when stage 9 begins.
4. Establish `/api/v1` routing, frontend `/api` dev proxy, a basic app shell, backend health endpoint, AI health endpoint, structured error shape, sensible CORS and config profiles. Keep only required skeleton directories.
5. Provide Docker Compose for DB + MinIO (and optionally app services), `.env.example` per service, safe secrets handling, automated format/lint/typecheck/test commands, and CI that builds the skeleton.

**Exit:** documented commands start frontend, backend, AI service, PostgreSQL and storage; health pages respond; CI/build/tests pass from a fresh clone. No real cloud credentials are committed.

### Stage 1 completion record — 2026-11-17

**Status: Complete.** Scope was limited to the runnable three-app foundation; no candidate features are claimed.

- Added the React/Vite frontend shell and test, Spring MVC API and health endpoint, FastAPI health endpoint, versioned dependency manifests/lockfiles, Maven wrapper, local PostgreSQL/pgvector + MinIO Compose setup, environment examples, CI, runbook, dependency policy, and beginner-oriented [explain.md](explain.md).
- Pinned the shared runtime to Java 25, Node 22.23.1/npm 10.9.8, and Python 3.12.10. Java 25 satisfies the plan's Java 21+ requirement and was selected because it is available in the development environment; Maven, Spring Boot, service images and app dependencies are pinned in their wrapper, manifests and Compose configuration.
- Verified: from `frontend/`, `npm ci --prefer-offline`, `npm run lint`, `npm run typecheck`, `npm test` (1 passed), `npm run build`, and `npm audit` (0 vulnerabilities); from `backend/`, `../mvnw --batch-mode verify` (4 tests passed); from `ai-service/`, hash-locked dependency installation, `python -m pip check`, `python -m pytest` (1 passed), and `python -m ruff check app tests`; `docker compose config --quiet`.
- Verified the fresh PostgreSQL initialization script enables pgvector 0.8.0. Compose PostgreSQL and MinIO reported healthy, PostgreSQL accepted connections, and MinIO API/console health checks returned HTTP 200.
- Ran all three apps and confirmed the frontend and both health endpoints returned HTTP 200, including the Vite `/api/v1/health` proxy to Spring. The temporary app processes and containers were stopped after verification; Compose volumes were retained.
- Added the GitHub Actions frontend, backend and AI-service checks matching the successful local commands. No hosted Actions run was triggered in this workspace.
- Remaining external coordination: teammates still need to agree on ownership and academic-integrity practices and obtain the missing Project Outline sections before making any course-compliance claim. These are not feature work; no rubric compliance or candidate feature is claimed here.

## Stage 2 — Database contract, migrations and trusted seed data

**Goal:** Create a stable relational core, not a giant empty set of entities. **Features:** foundations for all F1–F24.

1. Draw ER/class and request-flow diagrams (standard solid relationships per untitled document). Use UUID primary keys, FK/index conventions, UTC timestamps, ISO country/currency codes, explicit status enums, and `created_at`/`updated_at`; model source/version/status alongside information entities.
2. Design the whole schema and migration dependency order now, but **migrate only the foundation this stage**: users/profiles and countries, source/snapshot/verification, and the smallest catalog fixtures needed for a traced walkthrough. Add full discovery catalogs in Stage 4, application/task tables in Stage 5, document/finance/assessment/interview tables in their own stages, collection tables in Stage 9 and pgvector/outbox when Stage 8 requires them. See the context file for the concrete schema. Use Hibernate `validate`, never `ddl-auto=update`.
3. Seed countries and a **small, clearly labeled source/verification fixture** this stage; add one or two destination catalogs (institutions, scholarships, careers, hospitals and representative nationality-dependent visa rules) with their Stage 4 migrations. Use traceable official/public URLs or clearly unverified fixtures. Mark records APPROVED only after a real reviewer checks each underlying claim and stores a verification record; automated seeds otherwise remain `PENDING`/`DRAFT` in a labeled demo preview and are excluded from public trusted searches. Seed no invented “official” values. Reference data can be missing; UI must say so.
4. Define DTOs/API conventions, pagination/filter contracts, Pydantic internal-service contract, migration rollback/backup procedure, and integration-test database strategy (Testcontainers PostgreSQL/pgvector or equivalent).

**Exit:** empty local database migrates and seeds deterministically; FK/uniqueness/index tests and startup validation pass; diagrams and data dictionary match migrations. Nothing unverified is advertised as approved.

### Stage 2 completion record — 2026-11-18

**Status: Complete (foundation only).** No candidate F1–F24 feature is claimed,
and no new public reference/profile routes or catalogs were created.

- Implemented `backend/src/main/resources/db/migration/V1__identity.sql` (countries,
  users, optional applicant profile), `V2__provenance.sql` (sources, immutable
  snapshots, append-only admin review history and status-transition checks),
  and `V3__pending_demo_fixture.sql` (BD/CA lookup countries and one fictional,
  inactive `.invalid` source with a PENDING snapshot). No user, approved
  source, official value, or nationality-specific rule is seeded. Added the
  corresponding JPA models and narrow repositories; Hibernate remains on
  `ddl-auto=validate`.
- Added [ER/class/startup flow diagrams and implemented data dictionary](docs/architecture/stage2-database.md),
  [public API/pagination and strict Pydantic internal evidence contracts](docs/api/stage2-contract.md),
  and [migration/backup/restore runbook](docs/setup/database.md). The full
  *planned* schema remains in `PROJECT_CONTEXT.md`; later-stage tables are
  not migrated early. The source fixture is intentionally not an official
  link, and no Stage 2 preview is exposed publicly.
- Verified from `backend/`: `../mvnw --batch-mode verify` **BUILD SUCCESS,
  9 tests passed**, including an isolated pgvector PostgreSQL Testcontainer
  starting from empty, Flyway rerun (0 new migrations), Hibernate startup
  validation, FK/unique/index checks, immutable fetched evidence, reviewed
  status transitions, and rollback of unauthorized/missing reviews. Docker
  29 rejects Testcontainers 1.21's default API 1.32; the test-only Maven
  Surefire `api.version=1.40` setting resolves that compatibility issue.
- Verified from `ai-service/`: `.venv/bin/python -m pytest` **3 passed** and
  `.venv/bin/python -m ruff check app tests` **passed**. From `frontend/`:
  `npm run lint`, `npm run typecheck`, `npm test` **1 passed**, and
  `npm run build` **passed**. `docker compose config --quiet` passed.
- Walkthrough: start with a fresh disposable PostgreSQL database and run
  Spring (or the Testcontainers integration test); query
  `flyway_schema_history`, `countries` and `source_snapshots` as shown in the
  database runbook. The only snapshot is PENDING; attempting to approve it
  without an ADMIN reviewer and a matching review record fails. No fresh
  real-world official source was reviewed or approved in this stage.
- Remaining decisions: confirm real destination countries, source URLs and
  permission before Stage 4; Stage 4 needs an authorized manual verification
  process before publishing any actual catalogs. Stage 3 is next: auth,
  refresh sessions, owner-scoped profile API and UI. A production backup
  restore drill and hosted CI run were **not** performed here.

## Stage 3 — Identity, authorization, profiles and readiness base

**Goal:** A user can safely register and maintain their own profile. **Features:** F1; F2 can be started here but is only complete when stage 7's requirement checks ship.

1. Implement Spring Security registration/login, BCrypt/Argon2 password hashing, short-lived JWT access token, rotating hashed refresh tokens, logout/revocation, role-based APPLICANT/ADMIN routes, rate limits on login, and a deliberate admin bootstrap process. Keep access token in memory; use an HttpOnly Secure cookie for refresh in production.
2. Add `GET/PATCH /me/profile`, controlled field validation, academic/professional information, nationality, destination goals, and a responsive registration/login/profile flow. Enforce ownership server-side; never accept a client-supplied owner ID. Make F1 a structured applicant-and-goal information workflow whose saved values actually feed discovery, timeline and readiness; otherwise it remains basic CRUD with counting risk.
3. Add a minimal authenticated dashboard and profile-completeness indicator with explicit “unknown/not provided,” not an unjustified numerical visa success score. This indicator is not a separately counted F2 assessment.
4. Test registration/login/refresh/logout, validation, forbidden cross-user reads/writes, admin access, and form/API errors.

**Exit:** two users cannot see or modify each other's data; admin privileges cannot be self-assigned; F1's profile workflow is demonstrated end-to-end. Mark F1 **provisional** for counting until it has cross-module value and faculty accepts it; authentication is not a counted feature.

## Stage 4 — Trusted discovery and comparison

**Goal:** Applicants discover catalog items without hardcoded country rules. **Features:** F3 university, F4 occupation, F5 hospital/department, F6 scholarship. Visa requirement browsing is a supporting view here, not a newly counted SRS feature.

1. Add paginated filter/search/detail DTOs for university/program (country, tuition, eligibility), scholarship (level, nationality, deadline, funding), occupation (skills/qualifications/country), hospital/department (location, service/specialty), cited condition/treatment information where supported by an authoritative source, and visa categories/requirements (destination + nationality + purpose + category). Missing verified medical information must be explicitly unavailable, not fabricated.
   Add the corresponding Stage 4 catalog migrations and a few source-backed starter records; use Stage 2's auditable manual review process until the full Stage 9 admin workflow exists.
2. Add university and scholarship shortlists; side-by-side comparisons with missing-field handling, official links, source status and `verified_at`/`retrieved_at`. A scholarship match is an explainable filter, not a guarantee.
3. Build responsive list, detail, filter and compare pages, empty/loading/error states and “unverified/stale/unknown” badges. **F5 specifically compares hospital departments by location, services and specialties, and links to relevant cited healthcare information; it is not a career-qualification feature.** Condition/treatment references remain informational and cited.
4. Add index-backed queries, filter/ownership tests and sample manual walkthroughs. Display only approved reference records by default; show explicit warnings when demo/unverified data is shown.

**Exit:** F3–F6 are usable from UI to database; citations and dates remain visible throughout comparison; visa browse selects both nationality and destination.

## Stage 5 — Applications, planning and reminders

**Goal:** Give applicants an end-to-end plan they can operate without AI. **Features:** F7 timeline, F8 reminders, F17 appointments, F18 progress tracking, F19 departure planning, F20 arrival planning.

1. Model applications and their university/program/scholarship/visa goal links, status history, tasks and due dates; allow status updates with controlled transitions and audit history. Use deterministic timeline templates derived from real deadlines and applicant goals, not invented embassy dates.
2. Provide task completion/progress calculation, appointment scheduling/rescheduling/cancellation with time-conflict checks and reminder updates, and an individualized dashboard; support manual tasks when reference deadlines are unavailable. F19 must organize **pre-departure documents, travel/accommodation decisions and dated preparation**; F20 must organize **arrival transport, accommodation and destination essential-service arrangements**, not just two renamed generic checklist pages.
3. Generate idempotent in-app reminders for upcoming deadlines, missing-document tasks and appointments using Spring Scheduler. Record deliveries/acknowledgements and timezone-aware due dates; email is optional only when configured and tested.
4. Test task transitions, reminder deduplication/timezone boundaries, application ownership, editable appointments, and checklist/progress scenarios.

**Exit:** a user can create an application, generate/adjust a timeline, finish tasks, receive one appropriate reminder per event/window, reschedule a non-conflicting appointment with updated reminders and work through distinct pre-departure and arrival planning workflows. F17/F19/F20 remain faculty-counting risks if implemented as basic CRUD/checklists.

## Stage 6 — Private document lifecycle

**Goal:** Safely store user files and explain document checks. **Features:** F9 document management, F10 document validation.

1. Implement an application-linked private evidence workspace: server-authorized, short-lived presigned upload/download to MinIO/R2/S3; store **metadata only** in PostgreSQL. Bind every file to its owner and application/category, support replacement/version context and document organization, upload confirmation, orphan cleanup, delete, and audit. Set size/type limits, random object keys and no public bucket. File CRUD by itself is not enough to presume F9 counts.
2. Support document categories and rule-driven required-document checklists keyed by visa rule/application. Validate presence, MIME/extension, size and declared expiry/date against configured requirements; distinguish machine checks from human authenticity verification. Failed checks show actionable reasons, not false “approved” claims.
3. Build upload/list/download/delete, checklist and validation screens; test cross-user denial, invalid file, expiry, missing item, duplicate upload and storage failures. If malware scanning is unavailable, document that limitation and do not call files “safe.”

**Exit:** F9/F10 work for real private files; failed storage or validation does not create misleading successful records.

## Stage 7 — Financial and rule-based assessments

**Goal:** Deliver explainable, non-predictive assessments. **Features:** finish F2 readiness, F12 relocation costs, F13 proof of funds, F14 visa risk, F16 final application readiness review.

1. Add itemized cost assumptions (tuition, housing, living, transport, fees, travel), chosen currency and dated exchange-rate snapshot **if** multiple currencies are supported. Use `NUMERIC`/BigDecimal, never binary float for money. Explain estimates and unknowns.
2. Compare evidenced available funds against **verified** applicable proof-of-funds rules; return insufficient / potentially sufficient / cannot assess with shortfall, rule citation and date. Never infer a legal outcome from an estimate.
3. Calculate readiness/checklist and missing-document results using profile, application, verified requirements, financial plan and uploaded-document metadata. Visa “risk” is a transparent list of missing/uncertain factors, **not** a visa approval probability.
4. Add assessment screens and persisted calculation snapshots; test rule precedence for nationality/destination/category, no rule available, expired source, currency mismatch, ownership and calculation edge cases.

**Exit:** F2/F12/F13/F14/F16 return reproducible reason codes with citations or “cannot assess”; no unfounded outcome claims.

## Stage 8 — AI service and grounded assistance

**Goal:** Add optional assistance without making AI the source of truth. **Features:** F11 generated SOP/cover letters, F15 mock interview; contextual information retrieval supports other features.

1. Expose FastAPI only to Spring through an authenticated internal client, strict Pydantic schemas, deadlines/retries/circuit breaker and request IDs. Add provider abstraction, configurable LLM + embedding model and a **matching** pgvector dimension. No LLM key is delivered to the browser.
2. Ingest **approved source snapshots** into chunks with source IDs/URLs/dates, embed, index and retrieve using filters (country, nationality, category, approval state). A Spring indexing worker owns DB writes; FastAPI generates embeddings and performs read-only retrieval, so it needs no general write permission. Re-index when verified information changes. Refuse unsupported factual conclusions; return citations, freshness and “not enough evidence.”
3. Produce editable SOP/cover letter **drafts** from consented profile facts and a user-selected target; save versions in private storage. Never invent achievements; require user review. Add opt-in document text extraction/analysis as an **assistive** check for F10, never proof of authenticity. Add turn-based mock interviews with configurable question sets, answer capture and feedback framed as practice, not immigration advice.
4. Add timeout/quota/cost controls, prompt-injection boundaries, redaction/minimized logs and opt-in handling for sensitive documents. Test retrieval grounding, no-evidence and prompt-injection cases with mocked model calls; continue core app operation when AI is unavailable.

**Exit:** F11/F15 work with mock provider in CI and a configured provider in a secure environment; sourced AI responses cite approved records; non-AI flows remain usable during provider outage.

## Stage 9 — Administration, collection and verification

**Goal:** Maintain reference information responsibly over time. **Features:** F21 reference management, F22 usage monitoring, F23 automated collection, F24 source verification.

1. Build admin-only structured catalog/rule governance (F21): cross-record and nationality/validity checks, controlled version changes and publication consequences rather than plain CRUD. Separately implement evidence-source review (F24): compare source snapshots, approve/reject with reason, history and withdrawal. Include candidate diff/review, source registration and audit logs. Ensure changing an approved rule records who/when/why and invalidates affected vector chunks. Keep their distinct demonstrations and tests.
2. Implement `data-collection/` with **one real permitted official-source connector first**, then extensible adapters (HTTPX + BeautifulSoup; Scrapy/Playwright only when necessary and permitted). Follow terms/robots/rate limits; normalize, dedupe, stage differences and never publish scraped claims automatically. If no permitted stable source exists, use an approved structured feed with scheduled ingestion and disclose scope.
3. Run APScheduler for collection and Spring Scheduler for reminders; assign distinct jobs to one scheduler each, ensure idempotency/locking and record run status. Suggested review intervals: visa and scholarships weekly, university weekly, hospitals monthly, evidence-based medical sources periodically, occupations quarterly; never promise changes will be captured automatically.
4. Provide an admin dashboard for source health, stale/failed verification, collection runs, user counts and aggregate usage metrics (avoid exposing private documents/PII). Test role boundaries, review workflow, duplicate collection and source takedown/unpublication.

**Exit:** one complete source → candidate → admin verification → published page → reindex path works; F21–F24 demonstrable with honest automation coverage.

## Stage 10 — Release hardening, evidence and submission

**Goal:** Integrated, testable and academically defensible submission. **Features:** verify F1–F24 as candidate SRS entries; do not mark incomplete capabilities “Done,” and do not treat technically completed but faculty-rejected capabilities as counted features.

1. Run unit, repository/integration, security, frontend interaction, FastAPI/collector and end-to-end tests. Walk through one applicant path and one admin/source-verification path; include unhappy paths, source staleness, AI outage, storage outage, refresh expiry, and accessibility/mobile checks.
2. Set up production configuration: HTTPS, frontend/reverse proxy, backend, internal-only AI and collector, Neon connection/SSL/pgvector, private R2/S3, secret manager, migration/backup/restore, logs, health/metrics and deployment/rollback instructions. Document actual hosting and recurring LLM/storage costs.
3. Finalize README install commands, env reference, API docs, ER/class/architecture diagrams, seed provenance, test evidence, known limits and demo credentials generated safely. Update SRS blanks (architecture, class diagram, feature summary, test summary, interfaces and NFRs) with **observed** outcomes.
4. Reconcile SRS sprint history for all four sprints, feature IDs/status, Git history, faculty collaborator, individual contribution summary and honest AI-tool disclosure. Record the faculty's actual counted-feature decisions and obtain the **remaining** Project Outline sections, which are not present in this workspace.

**Exit:** clean-clone setup works; full demo runs; security and provenance checks pass; documentation and SRS accurately reflect what was implemented, including unfinished work. **The 20-feature requirement is not met by numbering 24 rows alone**: obtain section-faculty validation of at least 20 implemented substantive workflows and address any rejected entries before asserting compliance.

## Feature ownership / completion checklist

| Stage | Candidate SRS feature IDs first demonstrated (subject to substantive-workflow and faculty acceptance) |
| --- | --- |
| 1–2 | Foundation only |
| 3 | F1 |
| 4 | F3, F4, F5, F6 |
| 5 | F7, F8, F17, F18, F19, F20 |
| 6 | F9, F10 |
| 7 | F2, F12, F13, F14, F16 |
| 8 | F11, F15 |
| 9 | F21, F22, F23, F24 |
| 10 | Verify all 24 candidates; count only faculty-accepted substantive features and close gaps |

**Counting checkpoint:** The supplied Project Outline excerpt overrides any assumption that 24 SRS rows equal 24 counted features. Before Stage 3 and again after Stages 5, 7 and 9, maintain a separate `technical status` and `faculty counting decision` for each ID using the audit in [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md). Ask the section faculty early about high-risk F1/F9/F17/F19/F20/F21 and overlap pairs. If fewer than 20 implemented substantive features are accepted, improve real workflows or obtain approval for a distinct, SRS-revised additional feature; never count authentication, a second CRUD button or a second role as an artificial feature.

Original SRS sprint goals: Sprint 1 = F1/F3/F4/F6; Sprint 2 = F7/F9/F8/F18/F12/F10/F11/F5; Sprint 3 = F2/F13/F14/F15/F16/F17/F19/F20/F21/F22/F23/F24; Sprint 4 = currently unspecified. These are historical **targets**, not evidence of completion. For a real schedule, assign stages to weeks based on available time and record deviations instead of silently rewriting the SRS.

## Explicit decisions to confirm before the relevant stage

1. The user supplied the MVC and feature-counting excerpt of the CSE470 Project Outline. Obtain its remaining sections, grading/deadline and individual-vs-group implementation rules; ask section faculty early whether F1/F9/F17/F19/F20/F21 and any overlapping pair qualify as distinct substantive features.
2. Confirm the launch/demo country pair(s), approved source URLs, currency/exchange-rate policy and which external LLM provider is affordable. Build a small trusted slice first; “worldwide support” means expandable schema, not complete worldwide coverage on day one.
3. **Resolved by user:** FR-05 follows the SRS hospital-department/services/healthcare definition; career-style wording in the untitled document does not apply to F5.
4. Confirm whether disease/treatment browse and standalone visa-information browsing must be counted as extra evaluated features. They are part of the stated scope but are not separately numbered among F1–F24. Keep them as clearly identified supporting views unless the SRS is formally revised.
5. Cloud/storage, notification channel, permissions for scraping and medical/legal disclaimers should be confirmed before claiming full production readiness. Do not misrepresent a mock integration as a deployed one.

## Execution sequence and incremental hand-off

Do not attempt all ten stages in one coding session. Each stage follows: **inspect current repository → confirm that stage's remaining decisions → implement its database/API/UI slice → run automated and manual acceptance checks → record factual result → stop**. A subsequent session reads the hand-off and starts the next stage. Build only schema/routes needed now; architecture defines future contracts, not a request to generate hundreds of empty classes.

| Stage | Concrete hand-off artifacts | Dependency or “stop and fix” condition |
| --- | --- | --- |
| 1 | Git history, three service skeletons, local Compose, env examples, README, CI | A fresh clone cannot start health checks or secrets are committed |
| 2 | Flyway migrations + ER/class diagrams, source-aware fixture strategy, DB tests | Unverified demo values look official or migrations are not reproducible |
| 3 | Identity/profile API and pages, auth/ownership test evidence | Any owner or admin isolation failure |
| 4 | Four searchable catalogs, comparison/shortlist UI, visa lookup, cited results | F5 follows career wording; source/nationality is missing or mismatched |
| 5 | Application/task/appointment/reminder views, scheduler tests | Duplicate reminder or invented deadline |
| 6 | Private object storage, document rules and validation results | File is public, cross-user accessible or incorrectly labeled “verified” |
| 7 | Currency-safe cost and funds calculation, explainable assessments | Unsupported visa outcome or untraceable financial number |
| 8 | Secured FastAPI integration, cited retrieval, editable drafts and mock interviews | AI fabricates official claims or core features require AI uptime |
| 9 | Admin review dashboard, one lawful connector, staged ingestion and audit | Unreviewed candidate reaches trusted public or vector results |
| 10 | Clean-clone deployment/demo, restored backup, test reports and honest SRS | Any stated “Done” feature fails its end-to-end acceptance check |

The complete component responsibilities, trust boundaries, route shapes, schema and data flows are specified in [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md). If implementation reveals a mismatch, change this plan and that context **together** and document the reason; do not silently create a second architecture in code.

## Baseline ownership and future requirement changes

This is the **final v1 plan**, not a claim that all 24 SRS candidates will be counted by faculty or that cloud providers and source URLs have already been chosen. The SRS and supplied faculty excerpt take precedence over the untitled notes; the user explicitly chose the SRS definition for FR-05. Treat unresolved provider/country/rubric details as **deferred stage decisions**, not as invitations to silently alter requirements now.

When requirements actually change later: (1) record the request, date and author; (2) identify affected FR/F IDs, MVC modules, schema migrations, API contracts, screens, tests, security/provenance rules and stages; (3) obtain faculty approval if feature counting/SRS scope changes; (4) update the SRS, this plan and `PROJECT_CONTEXT.md` together; (5) add a short change-log entry with the reason and migration impact. Until then, implement this baseline **one stage at a time** and report real completion, not anticipated completion.
