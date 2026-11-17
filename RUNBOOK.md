# Local development runbook

Use the pinned tools and dependencies in [DEPENDENCIES.md](DEPENDENCIES.md). Commands below assume a POSIX shell at the repository root.

## First-time setup

1. Copy `.env.example` to `.env`. These are disposable local credentials only; Docker Compose reads this file automatically.
2. Copy `frontend/.env.example` to `frontend/.env`. Vite reads frontend `.env` files automatically. The Spring and FastAPI apps do not load `.env` files; their examples document environment variables and must be exported in the shell when overriding defaults.
3. Create and activate the Python 3.12 virtual environment, then install the locked dependencies:

   ```sh
   python3.12 -m venv ai-service/.venv
   . ai-service/.venv/bin/activate
   python -m pip install -r ai-service/requirements.lock
   ```

4. Install frontend dependencies from the lockfile:

   ```sh
   cd frontend
   npm ci
   cd ..
   ```

5. Start infrastructure:

   ```sh
   docker compose up -d
   ```

   PostgreSQL is available at `localhost:5432`; MinIO's API and console are at `localhost:9000` and `http://localhost:9001`. Compose data is persisted in named volumes.

## Start the apps

Run each app in its own terminal from the repository root:

```sh
cd frontend && npm run dev
```

```sh
cd backend
set -a
. ./.env.example
set +a
../mvnw spring-boot:run
```

```sh
cd ai-service
set -a
. ./.env.example
set +a
.venv/bin/uvicorn app.main:app --reload --host "$HOST" --port "$PORT"
```

The frontend's `/api` proxy forwards to Spring Boot; application endpoints are namespaced under `/api/v1`. Health checks:

- Frontend: `http://localhost:5173`
- Spring: `http://localhost:8080/api/v1/health`
- AI: `http://localhost:8000/health`
- PostgreSQL: `docker compose exec postgres pg_isready -U passageai -d passageai`
- MinIO: `http://localhost:9001`
- MinIO API readiness: `curl -fsS http://localhost:9000/minio/health/live`

## Checks

```sh
cd frontend && npm run lint && npm run typecheck && npm test
cd backend && ../mvnw verify
cd ai-service && .venv/bin/python -m pytest
```

CI runs the same app-level checks. Never put real cloud, database, or AI provider credentials in this repository.

Stage 2's database tests require Docker and start an isolated PostgreSQL
Testcontainer. See [database operations](docs/setup/database.md) for the
Flyway/fixture inspection commands and backup/restore procedure. The included
`.invalid` demo snapshot is PENDING and cannot be used as trusted information.

## Shutdown and reset

Stop containers without deleting local data:

```sh
docker compose down
```

To intentionally remove local database and object-store data, use `docker compose down -v`. This is destructive to local development data; confirm the target environment before running it.

## Team onboarding and remaining decisions

Commit source and lockfiles, not virtual environments, build output, or `.env` files. Coordinate ownership and repository conventions with the team before parallel edits. The repository remote is currently `https://github.com/hasinhamid/PassageAI`; confirm that all teammates have the access and contribution rules they need. The remaining Project Outline sections, individual/group rules, and faculty's counting decisions are not available in the workspace; obtain them before claiming academic compliance.
