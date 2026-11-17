# PassageAI — durable project context and implementation contract

**Baseline:** v1.0, 2026-11-17. **Purpose:** durable hand-off for subsequent implementation sessions. Pair with [PROJECT_PLAN.md](PROJECT_PLAN.md). This is the final **design baseline**, not a claim that services, migrations or application code already exist. At this point the project directory contains the two supplied documents plus these two planning files:

- `/data/BracU course/PassageAI/CSE470_SRS_Team2_PassageAI.docx.md` — SRS feature numbering F1–F24, mandated MVC/stack, sprint and submission requirements.
- `/data/BracU course/PassageAI/Untitled document.md` — project rationale, possible architecture/folder tree, dynamic-data/source guidance, and a suggested ten-stage order.
- User-supplied **CSE470 Project Outline excerpt** in the conversation — binding Section 6 MVC separation and feature-counting rules. The remaining outline sections have not been supplied.

There is no Git repository, application code, migration, secret or running service in the supplied project directory. The **complete** CSE470 Project Outline cited by the SRS has not been supplied.

**Source precedence:** supplied Project Outline excerpt for MVC/counting → SRS for numbered requirements and FR-05 scope → untitled architecture notes for implementation guidance → this plan/context for decisions consistent with those sources. If later faculty guidance conflicts with this baseline, revise deliberately using the change-control procedure in [PROJECT_PLAN.md](PROJECT_PLAN.md).

## 1. Product, boundaries and actors

PassageAI is a browser-based applicant planning and information platform for study abroad, visas, careers and healthcare. Applicant: profile, discovery, shortlist, application/tasks/reminders, private documents, costs/readiness, mock interview and travel plans. Admin: reference records/sources/reviews and aggregate usage. Collector: permitted source acquisition, **staging only**. AI: cited retrieval and editable drafting; not an authority.

It **does not** issue visas, guarantee scholarships/admission, submit official applications, diagnose disease, recommend treatment for an individual, or predict visa approval. Official links, source/date/verification state and disclaimers are required on legal/health content. A missing or stale rule yields “cannot verify,” never a confident fabricated answer.

### Feature register (SRS IDs are stable)

| ID | User-visible capability | Stage |
| --- | --- | --- |
| F1 | Structured applicant profile and goal management (counting provisional) | 3 |
| F2 | Explainable readiness assessment | 7 |
| F3 | University/program search, shortlist, compare | 4 |
| F4 | Occupation search/compare | 4 |
| F5 | Hospital/department search/compare | 4 |
| F6 | Scholarship discovery/shortlist/compare | 4 |
| F7 | Application timeline generation | 5 |
| F8 | Automated reminders | 5 |
| F9 | Application-linked private document workspace (counting provisional) | 6 |
| F10 | Rule-based document completeness/format/expiry checks | 6 |
| F11 | Editable AI SOP/cover-letter drafts | 8 |
| F12 | Relocation cost estimate | 7 |
| F13 | Proof-of-funds comparison | 7 |
| F14 | Explainable visa risk factors | 7 |
| F15 | AI mock interview and practice feedback | 8 |
| F16 | Final application checklist/readiness review | 7 |
| F17 | Conflict-aware appointment planning/rescheduling (counting provisional) | 5 |
| F18 | Application status/tasks/progress | 5 |
| F19 | Pre-departure preparation workflow (counting provisional) | 5 |
| F20 | Destination arrival/setup workflow (counting provisional) | 5 |
| F21 | Versioned admin reference-rule governance (counting provisional) | 9 |
| F22 | Admin aggregate usage monitoring | 9 |
| F23 | Scheduled permitted information collection | 9 |
| F24 | Source/snapshot verification and audit | 9 |

**Interpretation notes:** F23/F24 are called “Additional” in the SRS but are numbered; plan for all 24 **candidate** SRS features. The user-supplied Project Outline excerpt requires **at least 20 substantive, demonstrated and tested features**, with the section faculty as final judge. Basic CRUD alone does **not** become a counted feature merely because the SRS assigned an ID. Login/registration, logout, password reset, buttons, fields and navigation are uncounted support. Do not count a capability twice for CRUD actions or different roles without materially different workflows. **User decision: FR-05 means the SRS's hospital departments, their services, specialties and relevant healthcare information, with location/service comparison. The untitled document's career/qualification wording is rejected for F5.** Career/qualification search is F4. Visa information and evidence-based disease/treatment browsing are scope requirements but not distinct F numbers; expose them as supporting views unless the SRS is formally revised and faculty approves a new distinct capability.

## 2. Stack, topology and repository layout

| Area | Decision |
| --- | --- |
| View | React + TypeScript + Vite, Tailwind CSS, shadcn/ui; responsive browser UI and admin views |
| Primary MVC backend | Java 21+, compatible Spring Boot 3.x, Spring Web MVC, Spring Security, Spring Data JPA, Validation, Flyway, Maven wrapper |
| Relational and vectors | PostgreSQL with pgvector: local pgvector Docker for development, Neon PostgreSQL with pgvector for hosted use; **one logical database** |
| AI | Python 3.12+, FastAPI, Pydantic, provider-backed LLM/embeddings, RAG over approved snapshots |
| Collection | Separate Python package/service: HTTPX/BeautifulSoup first; Scrapy or Playwright for permitted sources needing them; APScheduler for collection |
| Background app tasks | Spring Scheduler for reminders; no duplicate scheduler ownership of one job |
| Objects | Private S3-compatible storage: local MinIO; select Cloudflare R2 **or** Amazon S3 for deployment |
| Security | Spring Security, JWT access + rotated hashed refresh credentials, role and per-owner authorization |
| Interfaces | Browser → Spring `/api/v1`; Spring → internal FastAPI; collector → authenticated internal ingestion; Spring → PostgreSQL and object storage |

Target tree (create progressively, not all at once):

```text
PassageAI/
  frontend/src/{pages,components,features,services,routes,types}/
  backend/src/main/java/com/passageai/{model,controller,service,repository,dto,security,integration,scheduler,config,exception}/
  backend/src/main/resources/db/migration/
  backend/src/test/
  ai-service/app/{api,schemas,services,rag,prompts,vector_store}/
  ai-service/tests/
  data-collection/{collectors,processors,pipelines,schedulers,tests}/
  infrastructure/           # only as deployment requires
  docs/{requirements,architecture,diagrams,api,setup,sprints}/
  scripts/
  .env.example  README.md  docker-compose.yml  .gitignore
```

Spring Controller → Service → Repository → JPA Model is the primary application path. React is the View. DTOs + validation prevent exposing entities directly. FastAPI and the collector are supporting integrations, not independent authorities for application state. Prefer cohesive domain packages when the codebase grows while preserving explicit model/controller/service/repository separation for the course.

### Binding MVC responsibility rule and viva examples

The supplied Outline Section 6 requires MVC **throughout**: Models represent/manage data and relevant data logic; Views present information and gather interaction **without substantial business logic**; Controllers coordinate requests, application flow, validation and communication with models. Spring services hold multi-entity decisions/calculations so controllers do not turn into “god controllers”; repositories encapsulate persistence, not the rules themselves. It is acceptable for a Model entity/value object to enforce local invariants (for example, nonnegative money or valid status change) while services coordinate broader rules (for example, selecting nationality-specific visa evidence). Frontend form validation and display formatting improve UX but are never the sole authority for a decision.

**Feature rule retained from the supplied excerpt:** a feature needs a meaningful purpose, user/system interaction, observable outcome and acceptance criteria. A coherent management workflow may include related create/view/edit/delete/search/filter/validate actions as **one** feature. Simple CRUD, login/registration, logout, password reset, individual buttons/fields and navigation are not counted as standalone features without explicit faculty approval. The same capability in a different role is not automatically another feature. The project needs at least **20 substantive features**, and section faculty has final authority.

| Viva scenario | View | Controller | Model + supporting layer | Why the rule is placed there |
| --- | --- | --- | --- | --- |
| F5 hospital department search | React `HospitalPage`/department comparison component renders city, specialty, services, source badge and filters | `HealthcareController` validates query/filter/IDs, invokes service and returns DTO | `Hospital`/`Department`/`SourceSnapshot` entities and repositories; `HealthcareService` filters approved evidence and builds comparison DTO | Published-state and evidence checks are server decisions, not React `if` conditions or giant controller SQL |
| F13 proof of funds | React `ProofOfFundsPage` collects declared funds and shows shortfall/unknown with citation | `FinancialController` validates request, authorizes application and delegates | `FinancialPlan`, `FinancialItem`, `VisaRequirement`, `Assessment`; `FinancialService` selects verified rule, checks currency and calculates BigDecimal result | Currency conversion, rule precedence and outcome belong to tested service/domain code, not the view/controller |
| F24 source verification | React `VerificationPage` shows candidate diff and approval/rejection form | `AdminController` checks ADMIN, validates decision/reason and delegates | `SourceSnapshot`, `VerificationRecord`, `ReferenceRevision`, `IndexingOutbox`; `VerificationService` enforces state change and atomic publication | Review invariants and outbox transaction require one backend business operation; a button does not “approve” by itself |

**Code-review/viva checklist for each F:** point to one actual View, Controller, Model, Service and Repository (or explicitly say why a layer is not applicable, e.g. a supporting scheduler); explain request → business rule → DB effect → response → UI, show one happy-path and one edge/authorization test, and show how changing the View cannot bypass backend rules. Controllers should remain thin but still coordinate requests/validation; services should not become unstructured catch-all classes. Use reusable UI components and domain services, not a single page or controller per whole application.

### Logical component diagram

```mermaid
flowchart LR
  U[Applicant or Admin browser] -->|HTTPS: UI| W[Reverse proxy / Vite dev server]
  W -->|HTTPS /api/v1| B[Spring Boot MVC API]
  B -->|JPA / JDBC; authoritative writes| DB[(PostgreSQL + pgvector)]
  B -->|private signed upload/download intent| O[(MinIO dev / R2 or S3 hosted)]
  U -->|short-lived signed URL: document bytes only| O
  B -->|authenticated internal HTTP; bounded timeout| AI[FastAPI AI service]
  AI -->|read-only approved chunks| DB
  AI -->|restricted outbound| LLM[LLM / embedding provider]
  S[Spring Scheduler: reminders] --> B
  C[Python collector + APScheduler] -->|permitted API/feed/web pages| X[Official external sources]
  C -->|authenticated internal candidate submission| B
  A[Admin review in browser] -->|approve/reject via Spring| B
```

Arrows describe runtime communication, **not UML inheritance/association notation**; diagrams submitted for the course should follow its solid-line UML rule. The browser never connects to PostgreSQL, FastAPI, the collector or LLM APIs directly. It receives signed object-store URLs scoped to a single file operation, not storage credentials. Only Spring writes authoritative application/reference records. Spring stores generated drafts through the private object-store integration; FastAPI returns draft text and evidence, not permanent public URLs.

### Service responsibilities and trust boundaries

| Component / boundary | Owns | Must not do |
| --- | --- | --- |
| React view | Routing, typed forms, search/compare display, accessibility, consent prompts | Authorize ownership, calculate official eligibility, store secrets |
| Spring controllers / DTOs | Validate request shape, authenticated principal, response/error mapping | Run scraping/LLM prompts or expose JPA entities |
| Spring services | Ownership, rule selection, status transitions, calculations, review transaction, object-upload lifecycle | Assume AI output or scraped candidate is approved |
| JPA repositories + PostgreSQL | Transactional truth, FKs, version/audit records, searchable catalog, vectors | Treat text similarity as legal or medical verification |
| FastAPI + retrieval | Bounded evidence lookup, cited explanation, document drafting, interview feedback | Decide user roles, mutate applicant data, publish source claims |
| Collector | Fetch allowlisted permitted sources; normalize, fingerprint and stage | Write public reference data or bypass human verification |
| Storage | Private original/generated object bytes | Hold public files or replace relational ownership metadata |
| Spring / APScheduler | Spring: reminders; Python: source collection | Both schedule the same job or spawn duplicated jobs in every web worker |

**Network/security:** Public edge exposes only UI and `/api/v1`; admin routes require ADMIN in Spring; `/internal/**`, FastAPI, collector, DB and object storage administration are private-network only. Internal calls use distinct rotating service credentials and allowlisted network access. Identity comes from Spring Security JWT, never from `userId` in a submitted payload. CSRF protection on refresh/logout cookie endpoints (same-origin + `SameSite` and CSRF token or equivalent); access token stays in memory. Explicit CORS allowlist, HTTPS, no `*` with credentials.

**Consistency:** Spring commits DB updates transactionally; object storage and LLM are external, so use explicit `PENDING_UPLOAD` → `READY`/`FAILED` and orphan cleanup instead of claiming a cross-service atomic transaction. Source approval commits reference publication and an indexing-outbox event in one DB transaction; indexing can retry later. The Spring indexing worker asks FastAPI for embeddings and writes vector chunks with Spring-owned DB credentials; FastAPI has read-only retrieval access. Search and AI both recheck current approval/freshness at read time, so delayed vector deletion never exposes withdrawn claims. Run at most one collector scheduler instance (or distributed lease) and claim reminder jobs with DB locking for multiple backend instances.

### Domain-to-MVC map

| Domain | Primary controller/service/repository | View and internal integration |
| --- | --- | --- |
| Identity/profile/readiness | `AuthController`, `ApplicantController` → auth/profile/readiness services → user/profile repositories | Login, profile, readiness |
| Discovery + source-backed visa | University/Scholarship/Career/Healthcare/Visa controllers → catalog/visa services → reference repositories | Search, detail, comparison, hospital department/services, visa guide |
| Applications/planning | `ApplicationController` → application/timeline/reminder services → application/task/appointment repositories | Dashboard, timeline, checklist, appointments |
| Documents/finance | Document/Financial controllers → document/assessment services → file/plan/rule repositories | Private documents, validation, financial planning |
| AI | Document/Visa/Interview endpoints → Spring AI client → internal FastAPI | Cited answer, draft editor, interview practice |
| Reference governance | `AdminController` + internal candidate controller → review/collection services → source/candidate/audit repositories | Admin queue, source health, aggregate monitoring |

## 3. Setup and configuration contract

1. Install Java 21+, Docker with Compose, Node LTS/npm and Python 3.12+. Use `backend/mvnw` (commit Maven wrapper), pinned npm lockfile and locked Python dependencies. Document exact verified version commands during Stage 1.
2. Create development environment examples, not real secrets: root Compose config plus `backend/.env.example`, `frontend/.env.example`, `ai-service/.env.example`, and collection config when added. Dev Vite proxies `/api` to Spring; prefer same-origin `/api` behind HTTPS proxy in deployment.
3. Expected **backend** variables: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SIGNING_SECRET` (strong random), `AI_SERVICE_URL`, `AI_INTERNAL_TOKEN`, `STORAGE_ENDPOINT`, `STORAGE_REGION`, `STORAGE_BUCKET`, `STORAGE_ACCESS_KEY`, `STORAGE_SECRET_KEY`, `APP_PUBLIC_URL`, `CORS_ALLOWED_ORIGINS`, optional `MAIL_*`. Hosted Neon must use required TLS and valid pool/timeouts.
4. Expected **frontend** config: `VITE_API_BASE_URL` only if needed; **no secrets**, database URLs or LLM keys in `VITE_*`. Expected AI variables: `AI_INTERNAL_TOKEN`, `LLM_API_KEY`, `LLM_MODEL`, `EMBEDDING_MODEL`, `EMBEDDING_DIMENSIONS`, read-only DB credentials if vector lookup is direct, rate/cost limits. Collector uses its own internal ingestion token and allowlisted source registry.
5. Development services: PostgreSQL + `CREATE EXTENSION vector` (only if available/authorized) and MinIO. Backend owns Flyway migrations, including vector schema. Use `.env` gitignore and a non-secret example. Never ship a real admin password or demo user's private files.
6. Proposed commands to make real/document once bootstrapped: `docker compose up -d db minio`, `cd backend && ./mvnw spring-boot:run`, `cd frontend && npm ci && npm run dev`, `cd ai-service && python -m venv .venv && pip install -e '.[dev]' && uvicorn app.main:app --reload`, then `./mvnw test`, `npm run lint && npm run typecheck && npm test`, `pytest`. These are **targets**, not currently executable commands.

**Bootstrap order:** clone → copy examples to local `.env` files → start DB/object store → verify pgvector is available → run Flyway through Spring startup (using migration-capable DB account) → provision a private bucket → start Spring and FastAPI → start frontend → create admin through a one-time protected local bootstrap command → import/demo seed as **UNVERIFIED** → inspect official evidence and approve specific snapshots through an auditable manual verification operation. Stage 2 may provide a minimal admin-only verification/import command until the Stage 9 dashboard exists. Never put an `APPROVED` demo seed in version control merely because it has a plausible URL.

**Profiles:** `dev` = local Compose resources and mockable AI; `test` = isolated ephemeral DB/object mocks and deterministic fixtures; `prod` = TLS Neon, private R2/S3, secrets injected at runtime. Fail fast if signing key/storage configuration is absent in production. `spring.jpa.hibernate.ddl-auto=validate`; Flyway is the only schema writer. Allocate separate migration and runtime DB roles if hosting supports it, and a read-only role for FastAPI's vector queries. Expose `/actuator/health` (and AI `/health`) without exposing credentials or sensitive application data. Store database backup encrypted, test restore, and document retention.

**Hosted request path:** HTTPS reverse proxy serves built React assets and forwards `/api/v1` to Spring; Spring, FastAPI and collector remain on private interfaces. Neon and R2/S3 are external TLS services. Protect internal service-to-service credentials and do not expose DB, collector, FastAPI or MinIO admin ports to the public network. A deployment needs actual hosting choices; this describes topology, not a claim of deployed infrastructure.

## 4. Relational schema / data dictionary (design blueprint)

General conventions: `id UUID PRIMARY KEY`, `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ`; FKs indexed; `NOT NULL` on required fields; case-insensitive unique email; meaningful `CHECK`s; `ON DELETE RESTRICT` for shared reference data, `CASCADE` only for private children where deletion policy allows. Use UTC in storage, user timezone for reminders. `NUMERIC(14,2)` + ISO-4217 `currency_code CHAR(3)` for money; ISO-3166 alpha-2 `country_code CHAR(2)`. Approved statuses are explicit; timestamps never substitute for verification. Below, `source_snapshot_id` on reference records is a required FK for published facts (drafts may lack one only with a visible unverified state). Use application services and DB constraints to ensure an approved reference row points to an approved, non-expired evidence snapshot.

### Identity and preferences

- `users`: `id`, unique lowercased `email`, `password_hash`, `role` (`APPLICANT`/`ADMIN`), `enabled`, timestamps. No public route can set `role`.
- `refresh_sessions`: `id`, `user_id FK`, unique `token_hash`, `expires_at`, `revoked_at`, `rotated_from_id FK nullable`, device metadata. Rotate/revoke on refresh/logout.
- `applicant_profiles`: `id`, `user_id UNIQUE FK`, `full_name`, `nationality_country_id FK`, `current_country_id FK nullable`, `birth_date nullable`, `education_level`, `field_of_study`, `gpa nullable`, `experience_years nullable`, `skills` (JSONB or separately normalized if filtering requires), `preferred_destination_country_id FK nullable`, `preferred_level`, `timezone`, timestamps. Keep sensitive fields minimal and optional.
- `countries`: `id`, unique `country_code`, `name`. Shared geographic lookup.

### Source, moderation and reference catalog

- `reference_sources`: `id`, unique `base_url`, `name`, `organization`, `source_type`, `terms_checked_at`, `allowed_for_collection`, `review_interval_days`, `active`, `created_by FK`. Prefer official institutions and authorities.
- `source_snapshots`: `id`, `source_id FK`, `canonical_url`, `retrieved_at`, `content_hash`, `content_storage_key nullable`, `published_at nullable`, `valid_from nullable`, `valid_until nullable`, `verification_status` (`PENDING`/`APPROVED`/`REJECTED`/`STALE`), `verified_at nullable`, `verified_by FK nullable`; unique `(source_id, canonical_url, content_hash)`. **Fetched content/hash/source URL are immutable**; only review metadata/state changes, and every change writes `verification_records`. New content means a new snapshot; a reference item switches to a newly approved snapshot through review, not an in-place edit of historical evidence.
- `verification_records`: `id`, `snapshot_id FK`, `reviewer_id FK`, `decision`, `reason`, `reviewed_at`; append-only decision history.
- `universities`: `id`, `country_id FK`, `name`, `city`, `official_url`, `source_snapshot_id FK`, `publication_status` (`DRAFT`/`APPROVED`/`WITHDRAWN`), timestamps; sensible uniqueness `(country_id,name,city)` after normalization. Apply the same publication-state pattern to other source-backed catalog rows; preserve earlier versions in `reference_revisions` or append-only audit snapshots.
- `programs`: `id`, `university_id FK`, `name`, `level`, `duration_months nullable`, `tuition_amount nullable`, `currency_code nullable`, `application_deadline nullable`, `eligibility_text nullable`, `official_url`, `source_snapshot_id FK`.
- `scholarships`: `id`, `university_id FK nullable`, `country_id FK`, `name`, `academic_level`, `funding_type`, `amount nullable`, `currency_code nullable`, `deadline nullable`, `all_nationalities_eligible BOOLEAN` (true **only if evidence says so**), `eligibility_text`, `official_url`, `source_snapshot_id FK`; `scholarship_eligible_nationalities`: (`scholarship_id FK`, `country_id FK`) composite PK. If scope is unclear, return eligibility “unknown,” not false or universal.
- `occupations`: `id`, `country_id FK`, `title`, `qualification_text`, `skills_text`, `official_url`, `source_snapshot_id FK`.
- `hospitals`: `id`, `country_id FK`, `name`, `city`, `official_url`, `source_snapshot_id FK`; `departments`: `id`, `hospital_id FK`, `name`, `specialty`, `services_text`, `official_url nullable`, `source_snapshot_id FK`. F5 filters/compares **hospital services and departments**, not qualifications for employment.
- Supporting medical catalog required by the SRS's wider healthcare scope: `medical_conditions` (`id`, `name`, `description`, `source_snapshot_id FK`), `treatments` (`id`, `condition_id FK`, `name`, `description`, `source_snapshot_id FK`), `department_conditions` (`department_id`, `condition_id` composite PK). Build cited read-only pages with authoritative sources where available; show “no verified information” otherwise. A condition/department relation is a catalog association, **not** a personal diagnosis or treatment recommendation.
- `visa_categories`: `id`, `destination_country_id FK`, `purpose`, `name`, `official_url`, `source_snapshot_id FK`; `visa_requirements`: `id`, `visa_category_id FK`, `nationality_country_id FK nullable` (**NULL is a generic fallback only when the cited authority explicitly applies it to all nationalities**), `min_funds_amount nullable`, `currency_code nullable`, `fee_amount nullable`, `processing_note nullable`, `instructions`, `effective_from`, `effective_until nullable`, `source_snapshot_id FK`. Resolve nationality-specific approved/effective rule before an explicitly universal approved rule; reject ambiguous active overlap. Enforce no overlapping published rules per category/nationality/effective interval transactionally and, where supported, with PostgreSQL exclusion constraints; use partial uniqueness for an unversioned active slot. If generic scope is not evidenced, return “unknown.”
- `required_document_rules`: `id`, `visa_requirement_id FK`, `document_type`, `required`, `allowed_mime_types` (JSONB), `max_age_days nullable`, `min_validity_days nullable`, `description`, `source_snapshot_id FK`. Rule version tracks the parent visa rule.
- `saved_universities` (`user_id`, `university_id`, `saved_at`) and `saved_scholarships` (`user_id`, `scholarship_id`, `saved_at`) composite PK/FKs.

### Applications, documents and planning

- `applications`: `id`, `user_id FK`, `program_id FK nullable`, `scholarship_id FK nullable`, `visa_category_id FK nullable`, `destination_country_id FK`, `title`, `target_date nullable`, `status`, timestamps. Referential checks require any selected program/scholarship to agree with destination (service validation).
- `application_status_events`: `id`, `application_id FK`, `from_status`, `to_status`, `changed_by FK`, `changed_at`, `note nullable`; append-only.
- `tasks`: `id`, `application_id FK`, `title`, `phase` (`APPLICATION`/`DEPARTURE`/`ARRIVAL`), `origin` (`MANUAL`/`TEMPLATE`/`RULE`), `template_key nullable`, `source_rule_id FK to required_document_rules nullable`, `due_at nullable`, `status`, `completed_at nullable`, `sort_order`; timeline is the ordered view of tasks and deadlines, not a second inconsistent task list. Stable template keys prevent duplicate regeneration.
- `appointments`: `id`, `application_id FK`, `title`, `starts_at`, `ends_at`, `location_or_link nullable`, `status`; validate end > start.
- `reminders`: `id`, `user_id FK`, `application_id FK nullable`, `task_id FK nullable`, `appointment_id FK nullable`, `remind_at`, `channel`, `status`, `sent_at nullable`, `acknowledged_at nullable`, `dedupe_key UNIQUE`; at least one target, and referenced task/appointment must belong to the same user's application. Record failure/retry with bounded attempts. In-app `SENT` means persisted and visible; optional email has a separate delivery outcome.
- `documents`: `id`, `user_id FK`, `application_id FK nullable`, `document_type`, `original_filename` (display only), `replaces_document_id FK to documents nullable`, unique opaque `object_key`, `mime_type`, `byte_size`, `expires_on nullable`, `upload_status` (`PENDING_UPLOAD`/`READY`/`FAILED`/`DELETED`), `upload_intent_expires_at`, `uploaded_at`, `deleted_at nullable`; no binary file column. Backend confirms object size and type before `READY`; never trust client MIME alone. Replacement chain retains only authorized owner/application documents; enforce that in service and tests.
- `document_checks`: `id`, `document_id FK nullable`, `application_id FK`, `required_document_rule_id FK nullable`, `result` (`PASS`/`FAIL`/`REVIEW`/`MISSING`), `reason_code`, `details`, `checked_at`. Explicitly record why a checklist is incomplete.
- `generated_documents`: `id`, `user_id FK`, `application_id FK nullable`, `kind`, `version`, `object_key`, `model_id`, `review_status` (`DRAFT`/`USER_REVIEWED`), `created_at`; drafts remain user-editable/private; do not expose them as validated supporting evidence.

### Finance, evaluation, AI and ingestion

- `financial_plans`: `id`, `application_id UNIQUE FK`, `currency_code`, `available_funds`, `estimate_total`, `assumptions_json`, `exchange_rate_source nullable`, `exchange_rate_as_of nullable`, timestamps; `financial_items`: `id`, `plan_id FK`, `category`, `amount`, `currency_code`, `period`, `note nullable`. Constrain money to nonnegative values where applicable. Restrict mixed-currency addition unless converted with dated evidence; “funds” are user-declared unless evidence has actually been reviewed.
- `assessments`: `id`, `application_id FK`, `kind` (`PROFILE_READINESS`/`PROOF_OF_FUNDS`/`VISA_RISK`/`FINAL_REVIEW`), `outcome`, `reason_codes JSONB`, `input_snapshot JSONB` (minimal/redacted), `assessed_at`; `assessment_evidence`: (`assessment_id FK`, `source_snapshot_id FK`) composite PK. Historical calculations remain explainable; recalculation creates a new assessment, not an overwrite.
- `interview_sessions`: `id`, `user_id FK`, `application_id FK nullable`, `status`, `created_at`; `interview_turns`: `id`, `session_id FK`, `ordinal`, `question`, `answer nullable`, `feedback nullable`, `created_at`; owner authorization via parent session.
- `collection_runs`: `id`, `source_id FK`, `started_at`, `finished_at nullable`, `status`, `items_seen`, `error_summary nullable`; `collection_candidates`: `id`, `run_id FK`, `source_snapshot_id FK`, `entity_type`, `normalized_payload JSONB`, `content_hash`, `review_status`, `reviewed_by FK nullable`, `reviewed_at nullable`; unique `(source_snapshot_id, entity_type, content_hash)` where useful. Candidate payload is never public by default.
- `knowledge_chunks`: `id`, `source_snapshot_id FK`, `chunk_index`, `content`, `embedding VECTOR(d)`, `embedding_model`, `metadata JSONB`, `created_at`; unique `(source_snapshot_id, chunk_index, embedding_model)`. Choose a real embedding model **before** migrating: `d` must match its output (e.g., `VECTOR(1536)` only if that selected model outputs 1536). Index with pgvector search operator appropriate to the chosen similarity metric; filter by approved snapshot and matching country/category **in the DB query and again before generation**.
- `indexing_outbox`: `id`, `snapshot_id FK`, `event_type` (`INDEX`/`WITHDRAW`), `created_at`, `processed_at nullable`, `attempts`, `last_error nullable`; unique event/idempotency key. The approval transaction appends an event, and an authenticated worker retries indexing safely.
- `reference_revisions`: `id`, `entity_type`, `entity_id`, `old_snapshot_id FK nullable`, `new_snapshot_id FK nullable`, `before_json JSONB`, `after_json JSONB`, `changed_by FK`, `changed_at`; write before/after summaries in the same publication transaction. Generic entity ID is constrained to a server-side allowlist; old evidence remains referenced.
- `audit_events`: `id`, `actor_user_id FK nullable`, `action`, `entity_type`, `entity_id`, `occurred_at`, `metadata JSONB` without credentials/PII; `daily_usage_counts`: (`event_date`, `event_kind`) composite PK, `count BIGINT`, no raw document text or email. Logs are not a substitute for source review records.

**Migration ordering:** `V1` identity/countries; `V2` provenance; `V3` discovery/reference; `V4` applications/tasks; `V5` storage/financial/assessments; `V6` collection; `V7` pgvector/chunks/outbox (actual grouping can change). Add module migrations when that module is implemented; do not freeze every speculative field before tests. Critical indexes: `(country_id,name)` on catalog; program university/level/deadline; scholarship country/level/deadline; visa category/nationality/effective interval; tasks `(application_id,status,due_at)`; reminders `(status,remind_at)` and `dedupe_key`; snapshot `(verification_status,retrieved_at)`; candidate `(review_status,run_id)`. Use pagination and explicit sort keys.

### Entity relationships and invariants

```mermaid
erDiagram
  USERS ||--o| APPLICANT_PROFILES : owns
  USERS ||--o{ APPLICATIONS : owns
  USERS ||--o{ REFRESH_SESSIONS : authenticates
  REFERENCE_SOURCES ||--o{ SOURCE_SNAPSHOTS : captures
  SOURCE_SNAPSHOTS ||--o{ VERIFICATION_RECORDS : reviewed_by
  SOURCE_SNAPSHOTS ||--o{ KNOWLEDGE_CHUNKS : embedded_as
  SOURCE_SNAPSHOTS ||--o{ VISA_REQUIREMENTS : supports
  COUNTRIES ||--o{ UNIVERSITIES : contains
  UNIVERSITIES ||--o{ PROGRAMS : offers
  UNIVERSITIES ||--o{ SCHOLARSHIPS : may_offer
  COUNTRIES ||--o{ HOSPITALS : contains
  HOSPITALS ||--o{ DEPARTMENTS : offers
  MEDICAL_CONDITIONS ||--o{ TREATMENTS : describes
  DEPARTMENTS ||--o{ DEPARTMENT_CONDITIONS : catalog_link
  MEDICAL_CONDITIONS ||--o{ DEPARTMENT_CONDITIONS : catalog_link
  COUNTRIES ||--o{ VISA_CATEGORIES : destination
  VISA_CATEGORIES ||--o{ VISA_REQUIREMENTS : has_rules
  VISA_REQUIREMENTS ||--o{ REQUIRED_DOCUMENT_RULES : specifies
  APPLICATIONS ||--o{ TASKS : plans
  APPLICATIONS ||--o{ APPOINTMENTS : schedules
  APPLICATIONS ||--o{ DOCUMENTS : may_attach
  APPLICATIONS ||--o| FINANCIAL_PLANS : evaluates
  APPLICATIONS ||--o{ ASSESSMENTS : records
  ASSESSMENTS ||--o{ ASSESSMENT_EVIDENCE : cites
  SOURCE_SNAPSHOTS ||--o{ ASSESSMENT_EVIDENCE : used_in
  FINANCIAL_PLANS ||--o{ FINANCIAL_ITEMS : itemizes
  REFERENCE_SOURCES ||--o{ COLLECTION_RUNS : checked_by
  COLLECTION_RUNS ||--o{ COLLECTION_CANDIDATES : stages
```

Diagram is conceptual, not a complete SQL declaration: `program_id`, `scholarship_id`, `visa_category_id` on `applications` are nullable; `nationality_country_id` on `visa_requirements` is nullable only for a **verified universal rule**. Saved lists and interview turns are defined above. Some source-backed rows have one current primary `source_snapshot_id`; additional evidence can be linked through an evidence join table if Stage 9 needs multiple independent citations.

**Publication state machine:** `PENDING snapshot → APPROVED / REJECTED`; an `APPROVED` snapshot can become `STALE` via a recorded review, and its reference row can become `WITHDRAWN` via an admin action. A revised source creates a new pending snapshot, not a new “approved” status by default. Public query predicate: reference `publication_status=APPROVED` **and** linked snapshot `verification_status=APPROVED` **and** evidence not past its explicit validity/review threshold. If freshness is unknown or the only matching requirement is withdrawn, return no authoritative answer with a source link. Pending demo fixtures are visible only in a deliberately labeled admin/demo preview, not public trusted results.

**Application states:** `DRAFT → PLANNING → READY_FOR_EXTERNAL_SUBMISSION → SUBMITTED_EXTERNALLY → DECIDED` with `ARCHIVED` from permissible states; “submitted” means **user-reported** and never asserts PassageAI sent an official application. Edits to program/country/category must recompute dependent checklist/assessments and label older assessment snapshots historical. Tasks can transition `TODO ↔ IN_PROGRESS → DONE`, with optional reopen; checklist completion is derived from tasks, not a competing `timeline.progress` column.

**Foreign-key and deletion policy:** shared reference rows cannot be hard-deleted if an application or assessment points to them; withdraw/soft-delete instead. Users may request account deletion; invalidate sessions, delete/anonymize personal rows according to published policy, then delete private objects through a retryable cleanup job. Keep non-personal verification/audit evidence only where legally justified; never let FK cascades erase shared source history. Ownership is checked by joins from authenticated principal to application/document/session, not by guessing UUIDs.

**Constraints/examples to implement in migrations:** `CHECK (byte_size > 0)`, `CHECK (available_funds >= 0)`, `CHECK (ends_at > starts_at)`, `CHECK (effective_until IS NULL OR effective_until > effective_from)`, unique `lower(email)`, unique `(user_id, university_id)`/`(user_id, scholarship_id)`, unique `(application_id, origin, template_key)` for generated tasks when the key is set, unique `(source_id, canonical_url, content_hash)`, unique reminder `dedupe_key`. Composite ownership and published-state invariants needing joins live in transactional services plus integration tests; add DB constraints/triggers if the chosen implementation warrants them. For visa effective-date overlap, lock the category/nationality key (or add a tested PostgreSQL exclusion constraint) before publishing.

**Search strategy:** PostgreSQL B-tree indexes for filters and stable ID pagination; optionally `pg_trgm`/full-text indexes for names and descriptions after measuring need. Use `pgvector` for **approved evidence semantic retrieval**, not as a substitute for filters or factual validation. Every indexed chunk needs structured country/category/nationality scope; exclude chunks with ambiguous jurisdiction from rule-specific answers. Changing embedding model/dimensions requires a versioned migration/reindex plan, not silent column reuse.

## 5. API sketch and authorization

All routes are proposed, versioned JSON endpoints unless otherwise noted; DTO fields/types and error codes become an OpenAPI contract. Standard failures: `400` malformed, `401` unauthenticated, `403` forbidden, `404` absent/hidden, `409` conflict, `422` business-validation failure, `503` external dependency unavailable; return request ID, safe message and field errors. Paginated responses include `items`, `page`, `size`, `total`.

| Area | Proposed Spring `/api/v1` routes | Security |
| --- | --- | --- |
| Auth | `POST /auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout`; `GET /me` | public except me/logout; protected refresh cookie |
| Profile | `GET/PATCH /me/profile`; `GET /me/readiness` | owner |
| Discovery | `GET /universities`, `/universities/{id}`, `/programs/{id}`, `/scholarships`, `/scholarships/{id}`, `/occupations`, `/hospitals`, `/hospitals/{id}/departments`, `/health/conditions`, `/health/conditions/{id}/treatments`, `/visa/categories`, `/visa/requirements?destination=&nationality=&purpose=&category=` | public approved records, or auth if personalization |
| Shortlists | `GET/POST/DELETE /me/saved-universities`, `/me/saved-scholarships` (item ID in delete path) | owner |
| Plans | `GET/POST /applications`, `GET/PATCH /applications/{id}`, `POST /applications/{id}/timeline`, `GET/POST/PATCH /applications/{id}/tasks`, `GET/POST/PATCH /applications/{id}/appointments`, `GET/PATCH /me/reminders` | owner; include item IDs in update paths |
| Files | `POST /documents/upload-intents`, `POST /documents/{id}/confirm`, `GET /documents`, `GET /documents/{id}/download-url`, `DELETE /documents/{id}`, `GET /applications/{id}/document-checks` | owner |
| Assessments | `GET/PUT /applications/{id}/financial-plan`, `POST /applications/{id}/assessments/{kind}`, `GET /applications/{id}/assessments` | owner |
| AI | `POST /ai/answers`, `/ai/document-drafts`, `/ai/interviews`, `/ai/interviews/{id}/turns` | owner, proxied via Spring |
| Admin | `/admin/reference/*`, `/admin/sources`, `/admin/snapshots/{id}/reviews`, `/admin/collection-runs`, `/admin/metrics` | ADMIN only |
| Collector | `POST /internal/collection/candidates` | separate service credential + restricted network |

Only Spring talks to FastAPI (`/internal/answer`, `/internal/draft`, `/internal/interview`); FastAPI accepts an internal credential and validated, minimal payloads, not browser-held secrets. Spring authorizes user and loads permitted evidence before sending context; redact unnecessary profile/document fields. The collector cannot directly set a public record to APPROVED. Use idempotency keys for candidate submission and upload confirmation, timeouts for every outbound call and ownership-scoped repository queries.

### Representative typed API contract (proposed, refine in OpenAPI)

`GET /api/v1/visa/requirements?destination=CA&nationality=BD&purpose=STUDY&category={uuid}`:

```json
{
  "status": "VERIFIED",
  "categoryId": "uuid",
  "destination": "CA",
  "nationality": "BD",
  "ruleScope": "NATIONALITY_SPECIFIC",
  "effectiveFrom": "2026-01-01",
  "funds": {"amount": "1234.00", "currency": "CAD"},
  "requiredDocuments": [{"type": "PASSPORT", "required": true}],
  "evidence": [{"snapshotId": "uuid", "url": "https://official.example/...", "verifiedAt": "2026-01-02T00:00:00Z", "retrievedAt": "2026-01-01T00:00:00Z"}],
  "notice": "Check the official authority before applying."
}
```

Values above are **shapes only**, not factual Canadian visa rules or real URLs. If no applicable approved rule exists, return `200` with `status: "UNAVAILABLE"`, empty requirements and an explanatory reason; do not fabricate default funds or return a wrong-nationality rule. A `404` is appropriate for an unknown resource ID, not for a valid query with no trustworthy answer.

`POST /api/v1/applications` accepts a title, destination country code, optional program/scholarship/visa category IDs and target date; the authenticated user is derived from JWT. Response includes generated `id`, status `DRAFT`, owner-safe links and `createdAt`. `POST /api/v1/applications/{id}/assessments/PROOF_OF_FUNDS` returns `outcome` (`POTENTIALLY_SUFFICIENT`/`INSUFFICIENT`/`CANNOT_ASSESS`), `shortfall` only when comparable, `reasonCodes`, input assumptions and evidence references. Money travels as decimal strings with currency, never JavaScript floating-point business math.

`POST /api/v1/documents/upload-intents` accepts application ID (optional), document type, client-visible name, intended size and MIME; returns `documentId`, a single-use/short-lived PUT URL, required headers and expiry. The backend verifies the object on `POST /documents/{id}/confirm`; only `READY` files appear as available for download or checklist validation. `POST /api/v1/ai/answers` accepts question + permitted target context and returns `answer`, `citations` (`snapshotId`, URL, dates), `limitations` and `groundingStatus`; `NO_EVIDENCE` is a valid result.

`POST /api/v1/admin/snapshots/{id}/reviews` accepts `decision`, `reason`, and normalized candidate selection; only ADMIN can call it. Approval atomically writes a verification record, a reference revision/publication and an indexing-outbox entry. A collector submission can create `PENDING` candidates and snapshots, never an approved one.

### Route and contract decisions

- Search filters are optional unless information safety requires them: visa lookups **require** destination, nationality, purpose and selected category. UI comparisons accept an explicit capped list of IDs (e.g. 2–4) and return named fields plus `unknown` for missing information, never misleading blanks.
- All lists are paginated with maximum page size, stable sort and filters; map booleans/enum values explicitly. Set `ETag` or revision numbers on admin edits to reject concurrent overwrite (`409`). Use `Idempotency-Key` on repeatable creation endpoints where retries can duplicate records.
- Add backend-generated OpenAPI and generated/validated frontend TypeScript request types when a stage introduces a route. Version public and internal contracts separately. Use UTC ISO-8601 timestamps and user timezone only for display/reminder scheduling.
- Never allow `/admin/*` or `/internal/*` through a public “authenticated applicant” fallback; role/credential checks and integration tests are required.
- Comparison APIs may be `GET /universities/compare?ids=...`, `/scholarships/compare?ids=...`, `/occupations/compare?ids=...` and `/hospitals/compare?ids=...`; define exact maximum IDs and stable response fields in OpenAPI. For F5, compare hospital/department location, specialty and services only; add no employment criteria.

## 6. Workflows and acceptance examples

1. **Trusted discovery:** admin registers official source → collector fetches permitted content → immutable snapshot + candidate → admin sees diff, verifies source/claim and approves → reference record becomes public with source URL/date → vector chunks refresh. If verification is rejected or stale, remove from default public/AI results or mark clearly under an intentional fallback policy.
2. **Visa lookup:** destination + nationality + purpose/category → find active, approved nationality-specific rule → otherwise approved generic rule → show required documents, funds if sourced, official URL and verification date; if none, say “no verified rule available.” Never quietly match the wrong nationality.
3. **Applicant path:** register → fill profile → find program/scholarship → save → create application → timeline/tasks → upload required files → cost/proof-of-funds/readiness checks → appointments/reminders → practice interview/draft SOP → departure/arrival tasks. Every step works without AI except generation and AI interview.
4. **Document:** auth check → backend issues scoped private upload intent → client uploads to object store → server confirms existence/size/type → metadata saved → rule checks show fail/pass/review → short-lived authorized download URL. Expired/unconfirmed intents are cleaned up.
5. **Assessment:** select the approved effective requirement; compute from reproducible inputs, persist reason codes and snapshot IDs; unknowns produce `CANNOT_ASSESS`; display disclaimer and official application link.
6. **AI answer:** retrieve relevant approved chunks → enforce source/category filters → send bounded evidence to model → answer with citations and date; if no trustworthy evidence or model fails, abstain or fall back to source links rather than invent facts.

### Detailed request/event flows

**A. Register and manage profile (F1):** React sends email/password → Spring validates and hashes password → DB creates `users(APPLICANT)` and empty profile in one transaction → access token returned and refresh cookie issued → React sends authenticated profile PATCH → Spring derives user ID from JWT, validates country IDs and profile fields, writes only that profile → dashboard reloads from `/me/profile`. Any attempt to update another user's ID fails. Refresh rotates token hash and old cookie is invalidated.

**B. Discover and compare (F3–F6, including SRS F5):** UI selects country and search terms → Spring query filters `publication_status=APPROVED` and approved in-date source snapshot → paginated DTOs include evidence URL/date/status → compare view requests selected IDs and marks absent fields unknown. Hospital comparison explicitly shows hospital, city, **department, specialty and services**; condition/treatment details are cited informational pages with no personalized advice. Visa lookup adds nationality + purpose/category; no rule falls back to “unavailable,” not another country's policy.

**C. Application lifecycle (F7/F8/F17–F20):** user selects destination/program → Spring validates relationships, creates application `DRAFT` → timeline generation reads available verified program deadlines and configured relative planning templates → inserts idempotent tasks with origin and source → appointments reject conflicts, handle timezone-aware rescheduling and update pending reminders → Spring Scheduler creates in-app reminders with `(target, channel, date-window)` dedupe key and delivery state → dashboard derives completed/total task progress. F19 uses departure date, travel/accommodation and document preparation to derive dated pre-departure steps; F20 uses destination and arrival date to plan transport/housing/essential-service setup. They are separate outcomes, not duplicated generic task CRUD. Missing official deadlines require user-entered target dates and a label; generated reminders never claim the embassy sent them.

**D. Private file and validation (F9/F10):** owner selects an application/category (or replaces an existing document) and requests intent → Spring checks application ownership, MIME/size allowlist, creates `PENDING_UPLOAD` metadata and presigned PUT → browser uploads bytes directly to private object store → browser confirms → Spring HEADs object, verifies size and content checks where possible, changes to `READY` → document workspace organizes current and replacement versions → document-check service separately compares required document rules, presence, dates and detected type → results are `PASS/FAIL/REVIEW/MISSING` with reasons → authorized GET issues short-lived signed download. Invalid/failed intents expire and objects are cleaned; no checksum/MIME test establishes authenticity.

**E. Costs and assessments (F2/F12–F14/F16):** user enters itemized costs and **declared** available funds → backend calculates in one documented base currency (or refuses unconverted mixed currencies) → selects active approved visa requirement using nationality-specific-before-explicit-universal order → records input/evidence snapshot + reason codes → returns readiness checklist, proof-of-funds comparison and risk factors. Missing/stale source or mismatched currency returns `CANNOT_ASSESS`. Re-running creates a new historical snapshot; update screen labels earlier results stale after profile/rule changes.

**F. Draft, document analysis and mock interview (F10/F11/F15):** applicant opts in and selects target application → Spring sends minimum profile facts and explicitly approved evidence to FastAPI using service credential → FastAPI invokes bounded LLM prompt → returns suggested editable draft/turn feedback, not a verified claim → Spring persists private draft/version or interview turn → applicant edits/reviews. If a user separately opts into file analysis, Spring reads only that user's authorized ready object, sends bounded text to FastAPI for extraction, and stores suggested field values as `REVIEW` until checked against actual document rules; it never concludes authenticity. Do not send uploaded files to the LLM by default. Provider failure returns a recoverable error; it does not block application tracking or deterministic F10 validation.

**G. Collect and publish (F21/F23/F24):** allowlisted collector reads permitted source with rate limits and conditional requests → normalizes data → sends candidate/hash to Spring internal endpoint → Spring persists run/snapshot/candidate as `PENDING` → admin compares old/new and checks original URL → approved decision and reason transactionally write verification/publication/revision/outbox → public query includes newly approved record → indexing worker embeds approved evidence → stale/rejected/withdrawn versions are excluded at query time even if vector cleanup is delayed. A duplicate payload is idempotently ignored; a fetch or parsing error marks the run failed and does not overwrite an older approved record silently.

**H. Grounded information answer:** user submits question → Spring authorizes target and sends minimal question/context to FastAPI → retrieval enforces jurisdiction/category/nationality and DB source-status filters → chunks with URLs/dates go into a prompt as untrusted evidence, never system instructions → response validator checks citation IDs refer to retrieved approved snapshots → Spring returns cited answer or `NO_EVIDENCE`; an unsupported response is withheld. Cross-user documents must never enter another user's retrieval context.

**I. Admin monitoring (F22):** Spring increments bounded aggregate event counters for selected actions (no raw private document content) → admin-only metrics API displays daily counts, source age, failed collections, pending reviews and scheduler failures. Source health and user counts can be computed directly; show update lag, not fictional uptime.

### Review and retrieval sequence

```mermaid
sequenceDiagram
  participant Source as Permitted official source
  participant Collector as Python collector
  participant Spring as Spring API
  participant DB as PostgreSQL
  participant Admin as Admin UI
  participant AI as FastAPI
  participant User as Applicant UI
  Collector->>Source: Fetch permitted page/API/feed
  Source-->>Collector: Content + source URL
  Collector->>Spring: Submit normalized candidate (internal credential)
  Spring->>DB: Save PENDING snapshot/candidate/run
  Admin->>Spring: Review diff and approve with reason
  Spring->>DB: Atomically save review + publication + outbox
  Spring->>AI: Request embedding for approved evidence
  AI-->>Spring: Vector and chunk metadata
  Spring->>DB: Upsert chunks; mark outbox complete
  User->>Spring: Query/search/question
  Spring->>DB: Fetch only currently approved, in-date evidence
  Spring->>AI: Ask with permitted target context (optional)
  AI->>DB: Read scoped approved chunks
  AI-->>Spring: Cited response or NO_EVIDENCE
  Spring-->>User: Verified data/citations or clear unavailability
```

The indexing worker is asynchronous: the row can be visible in structured search before embeddings exist, and the answer should fall back to official links if retrieval is not yet ready. Revocation is immediate at the DB predicate even if cached embeddings remain temporarily.

## 7. Testing, quality, safety and operations

### Feature-counting audit required by the supplied Project Outline excerpt

**A feature ID is not proof of a counted feature.** For each candidate record: `ID`, `actor`, `purpose`, `trigger/input`, `business decision or workflow`, `observable outcome`, `normal and edge-case acceptance tests`, `MVC classes`, `faculty decision (pending/accepted/rejected)` and a commit/demo link. This is one capability record, not one row per CRUD verb. An implemented feature can be technically “Done” while its **faculty counting decision remains pending or rejected**. Keep those two statuses separate in the SRS evidence.

| Candidate IDs | Counting issue | What the demonstration must add beyond basic actions |
| --- | --- | --- |
| F1 | High: profile create/edit alone is basic CRUD | One structured applicant/goal profile feeds materially different downstream discovery, timeline and readiness input, with validation and ownership; ask faculty whether this is substantial enough |
| F9 | High: upload/list/delete alone can be file CRUD | Private application-linked document workspace with categorization, lifecycle, version/replacement context and real cross-module use; F10 separately decides completeness |
| F17 | High: appointments may be calendar CRUD | Detect time conflicts/timezone mistakes, manage rescheduling/cancellation and update related application plan/reminders; F8 remains the separate automated delivery capability |
| F19/F20 | High: two generic checklists may count as one or zero | F19 drives pre-departure documents/travel/accommodation deadlines; F20 drives destination arrival transport, housing and essential-service setup with different inputs/outcomes. Seek faculty decision on distinctness |
| F21 | High: admin catalog CRUD alone may not count; overlap with F24 | Structured cross-record data governance, validity checks, controlled revision/publication; F24 separately verifies evidence/source provenance and decisions |
| F3/F4/F5/F6 | Medium: four copies of generic search/filter may be considered one | Show distinct domain decisions: admission/program suitability; skill/qualification comparison; **hospital department/services** comparison; funding/eligibility/deadline shortlist, each with relevant evidence and test |
| F2/F16 | Medium: two “readiness” screens may duplicate | F2 = early applicant profile/goal gap assessment; F16 = final application-specific checklist using required documents, tasks and current approved rules |
| F7/F18/F19/F20 | Medium: generic task CRUD could merge | F7 generates evidence/deadline-derived schedule; F18 derives tracked status/progress; F19/F20 produce distinct travel-phase plans and outcomes |
| F12/F13/F14 | Medium: superficial score pages can overlap | F12 itemized relocation estimate; F13 evidence-aware comparison with official funds threshold; F14 explainable visa uncertainty/missing factors, never probability |
| F23/F24 | Medium: scraper and review UI can be one workflow if indistinguishable | F23 periodically retrieves/normalizes/diffs permitted external sources; F24 separately checks source evidence, approves/rejects and audits publication |

**Counting risk arithmetic:** there are 24 proposed IDs; rejection of five leaves only 19. Do not promise the 20-feature threshold until the section faculty accepts ≥20 *implemented* substantive capabilities. Review this audit with faculty **before** committing most sprint effort to high-risk IDs. If an ID is rejected, first improve its genuine workflow; otherwise propose a genuinely new, independently demonstrable capability and **formally revise the SRS with faculty approval**. Possible candidates already inside broader SRS scope (not automatically F25/F26): nationality/destination-specific official visa requirement explorer distinct from F14's personal risk assessment; cited condition/treatment-to-department information navigator distinct from F5's hospital/department comparison. Their independence, safety, acceptance criteria and counting all require faculty approval; do not rename ordinary search or split CRUD to inflate totals.

### Feature-level “Done” evidence (each requires UI + API + DB/fixture + test)

| Feature | Minimum demonstrated acceptance case |
| --- | --- |
| F1 | Applicant enters academic/nationality/destination goals; saved fields drive later discovery/readiness/timeline inputs, and another applicant cannot access them. Counting remains provisional. |
| F2 | Readiness lists missing qualifications/documents and evidence; absent rule yields unknown rather than a confident score. |
| F3 | Search/filter and compare two verified universities/programs; shortlist survives reload. |
| F4 | Search/compare occupations by country, required skills and qualifications with a cited source. |
| F5 | Search/compare two hospital departments by city, specialty and **services**; see cited healthcare context, not job qualifications. |
| F6 | Filter/compare scholarships by funding, eligibility and deadline; save/unsave one. |
| F7 | Generate timeline twice without duplicated template tasks; missing dates remain labeled estimates. |
| F8 | One due appointment/task produces one in-app reminder per window, not repeated duplicates. |
| F9 | Applicant organizes and replaces a document in the correct application/category, downloads the authorized private version; another applicant receives access denial. Counting remains provisional. |
| F10 | Missing/expired/wrong-type document returns specific reason and never “authenticity approved.” |
| F11 | Generate an SOP/cover-letter draft using consented true profile data, edit and version it privately. |
| F12 | Itemized relocation estimate returns currency, assumptions and sum; reject unsupported mixed currency. |
| F13 | Compare available declared funds with approved rule; missing/unknown rule produces `CANNOT_ASSESS`. |
| F14 | Visa risk page lists explainable missing/uncertain factors, never approval probability. |
| F15 | Complete mock interview turns and see constructive, non-official practice feedback. |
| F16 | Final application review identifies missing required items and links to rule evidence. |
| F17 | Schedule an application appointment, reject a conflicting slot, reschedule with correct timezone and update linked reminders; unauthorized user cannot edit it. Counting remains provisional. |
| F18 | Status history, completed tasks and derived progress update correctly after edits. |
| F19 | Build dated pre-departure plan for travel, documents and accommodation; changing departure date updates dependent preparation tasks. Counting remains provisional. |
| F20 | Build destination-specific arrival plan covering transport, housing and essential services; track separate arrival arrangements and unknown local information. Counting remains provisional. |
| F21 | Admin changes a catalog/requirement with cross-record validation, version and publication effects; applicant cannot use admin routes. Counting remains provisional. |
| F22 | Admin dashboard shows aggregate usage and source health without exposed personal documents. |
| F23 | One lawful source is ingested on schedule; repeated runs deduplicate and failed runs leave approved data intact. |
| F24 | Admin approves/rejects with who/when/reason; withdrawing evidence removes it from public and AI responses. |

- Backend: JUnit/Mockito service tests, Spring MVC/security route tests, Testcontainers PostgreSQL+pgvector integration tests and Flyway clean-DB test. Test owner isolation, role spoofing, rule precedence, BigDecimal totals, conflicting versions, scheduler idempotency and snapshot approval.
- Frontend: TypeScript strict mode, lint, component/form tests and Playwright end-to-end for applicant + admin paths; mobile viewport, keyboard/focus and empty/error/loading states. CI uses deterministic fixtures.
- Python: pytest for schema validation, retrieval source filters, prompt-injection/unsupported claims, collection normalization/deduplication/terms gating; mock external APIs and LLM in CI. Keep live-source smoke tests optional/non-flaky.
- Security: TLS, private bucket, scoped signed URLs, secret rotation, restricted internal ports, JWT expiry/refresh revocation, input validation, file-type/size checks, output encoding, rate limits, PII-minimized logs, DB least privilege, backup/restore drill and opt-in for sensitive AI processing.
- Reliability: migration-on-deploy, health/readiness checks, bounded retries, collector job locks, stale-source alerts, AI outage fallback, monitoring of update age/cost/error rates. Add measurable NFR targets **after** agreeing on demo hosting; do not fabricate tested performance or uptime.
- Academic delivery: record per-feature tests, faculty feature-count decisions, genuine sprint goal/attainment for four sprints, contribution ownership and time, AI usage disclosure and viva-ready explanation of every submitted feature. For each domain verify that business logic is not hidden in React and controllers delegate substantial rules to services/models. Diagrams should be consistent with actual schema, and UML relationships should use standard solid lines per the notes.

**Proposed measurable release gates (targets, not measured results):** no P0/P1 security or data-leak defects; every SRS feature marked “Done” passes its acceptance case and automated suite; **≥20 implemented substantive features accepted for counting by section faculty** before asserting course compliance; 100% of public legal/medical claims show official evidence or explicit unavailability; all private-file access is owner-checked; keyboard navigability and mobile layouts pass the documented core journey; documented restore from a test backup succeeds. Pick environment-specific response-time, file-size, rate-limit and availability targets during Stage 1/10, measure them, and report actual numbers rather than presenting planning targets as achieved.

## 8. Open decisions, contradictions and change rules

- **Project Outline partly provided:** its MVC and feature-counting excerpt is binding and incorporated here; obtain remaining sections for approved framework/version rules, definition of Done, exact timeline and individual-vs-group implementation requirements. Section faculty still decides whether each feature is substantive.
- **FR-05 resolved by user:** follow SRS hospital departments/services and relevant healthcare information; disregard the untitled document's career-opportunity phrasing for F5.
- **Coverage versus feasibility:** 24 features plus global source ingestion, medical catalog, cloud hosting and AI are substantial. A narrow, cited seed dataset is a demonstration of an extensible architecture, **not** evidence of comprehensive world coverage. Prioritize end-to-end tested slices and disclose incomplete modules.
- **Source freshness:** proposed collection intervals are review targets, not proof that content is current. Stale/unknown items need clear labels and an official link. Scraping requires permission/terms review; if disallowed, use permitted API/feed/admin entry.
- **Design flex:** choose actual countries, source URLs, LLM/embedding provider, object storage host, exchange-rate feed, email provider and deployment target before their stage. Record deviations from this design with reason and update migrations/API docs/tests together. Never silently change feature IDs or invent verified information.

## 9. Session hand-off template

When implementing a stage, record in project documentation (once Stage 1 creates it): `Stage`, `scope and F IDs`, `changed files/migrations`, `commands + real results`, `demo steps`, `decisions/source URLs`, `known gaps`, `next stage`. First inspect existing user changes; never overwrite unexplained work. This v1 baseline is complete for planning purposes: future requirement changes are handled later through [PROJECT_PLAN.md](PROJECT_PLAN.md), not pre-emptively assumed.
