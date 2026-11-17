# PassageAI — agent notes

## Project state

- CSE470 student monorepo with three apps: `frontend/` (React 19 + Vite + TS), `backend/` (Spring Boot 3.5 MVC, Java 21), `ai-service/` (FastAPI), plus local Postgres/pgvector + MinIO via Compose.
- Only the Stage 1 skeleton exists: app shell, Spring `/api/v1/health`, AI `/health`. There are no Flyway migrations, no JWT/auth (only HTTP Basic), no domain features, and no `data-collection/` or `docs/` yet.
- `PROJECT_CONTEXT.md` and `PROJECT_PLAN.md` are the implementation contract. The SRS, untitled notes, and full Project Outline they cite are **not in the workspace**.
- These docs predate the skeleton (they still say "no application implemented") and describe target future structure. Inspect the actual tree before acting; do not scaffold future stages or empty packages.

## Workflow constraints

- Read both plan files at session start, pick the next unfinished **numbered stage**, implement only that stage, then record actual commands/results. Stop at the stage boundary.
- Implement stages in order; do not generate the full target tree up front. Add DB tables/routes only for the current slice.
- F1–F24 are candidate features, not 24 counted ones. The course requires ≥20 substantive, demonstrated, faculty-accepted features; login, CRUD verbs, buttons, and roles do not count. Keep "implemented" separate from "faculty-counted"; never claim rubric compliance or mark incomplete work Done.
- F5 is **hospital/department/services/healthcare** comparison; career discovery is F4.
- Never hardcode nationality/destination visa rules or invent seeded "official" values. Trusted records need an approved source snapshot plus citations/verification dates; missing or stale data must render as unknown/unavailable. Keep legal/medical disclaimers.
- MVC rule: React is the View; Spring Controller → Service → Repository → JPA entity is the primary path, with DTOs rather than exposed entities. FastAPI and the collector are internal supporting services; the browser talks only to `/api/v1`.
- AI is optional: core flows must work during provider outage. Never put LLM, DB, or storage secrets in `VITE_*`.
- Money uses `BigDecimal`/decimal strings (never JS floats); timestamps are UTC ISO-8601; primary keys are UUIDs.

## Commands

One-time setup:

```sh
docker compose up -d                 # Postgres :5432, MinIO :9000 / console :9001
cd frontend && npm ci
cd ai-service && python3.12 -m venv .venv && .venv/bin/python -m pip install -r requirements.lock
```

Dev servers (separate terminals):

```sh
cd frontend && npm run dev                                              # 127.0.0.1:5173
cd backend && ../mvnw spring-boot:run                                   # :8080
cd ai-service && .venv/bin/uvicorn app.main:app --reload --host 127.0.0.1 --port 8000
```

Full checks, in CI order:

```sh
cd frontend && npm run lint && npm run typecheck && npm test && npm run build
cd backend && ../mvnw verify
cd ai-service && .venv/bin/python -m pytest && .venv/bin/python -m ruff check app tests
```

Single tests:

```sh
cd frontend && npx vitest run src/App.test.tsx
cd backend && ../mvnw -Dtest=HealthControllerTest test
cd ai-service && .venv/bin/python -m pytest tests/test_health.py::test_health_returns_status_and_timestamp
```

## Non-obvious facts and traps

- The Maven wrapper is at the repo root while `pom.xml` is in `backend/`; run `../mvnw` from `backend/`. CI currently runs `./mvnw` inside `backend/` and will fail until that is fixed.
- `python3` is not the pinned interpreter (local `python3` may be 3.14). Use `python3.12` or `ai-service/.venv`.
- Python: `requirements.txt` is the source; `requirements.lock` is hash-locked and generated with `uv pip compile --python-version 3.12 --generate-hashes requirements.txt --output-file requirements.lock`. Update both; never hand-edit the lock.
- Flyway is enabled and `spring.jpa.hibernate.ddl-auto=validate`. Every schema change needs a new `backend/src/main/resources/db/migration/V*.sql` (the directory does not exist yet). Never switch to `ddl-auto=update`.
- `SecurityConfig` permits only `/api/v1/health` and `/actuator/health`; everything else is authenticated (HTTP Basic for now). MVC tests bypass filters with `@AutoConfigureMockMvc(addFilters = false)`.
- Actual backend env names come from `application.yml`: `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `SERVER_PORT`, `CORS_ALLOWED_ORIGINS`. `PROJECT_CONTEXT.md` §3 lists `SPRING_DATASOURCE_*`, which the app does not read.
- Spring and FastAPI do not load `.env` files (no dotenv dependency); the examples are templates. Export variables in the shell or use Compose defaults.
- Vite proxies `/api` to `127.0.0.1:8080`; Spring routes live under `/api/v1`.
- Error responses use `{code, message, details, requestId, timestamp}` with `X-Request-Id` on both backends. Do not leak exception internals.
- Compose data persists in named volumes. `docker compose down -v` deletes local DB/object-store data; only run it when that is intended.
- Keep `target/`, `node_modules/`, `.venv/`, and populated `.env*` files out of Git; lockfiles, `mvnw`, and `*.example` env files belong in version control. At baseline, only the two plan files are committed, so check `git status` before assuming skeleton files are tracked.

See `README.md`, `RUNBOOK.md`, and `DEPENDENCIES.md` for setup detail, and `PROJECT_CONTEXT.md` for architecture, schema, API contracts, and safety rules.
