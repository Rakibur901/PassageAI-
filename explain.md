# PassageAI stack explained (beginner guide)

PassageAI is split into three small apps because each one has a different job. Together they form a **monorepo**: one Git repository containing several related projects. Stage 1 is only the runnable foundation; the cards in the browser are placeholders, not finished product features.

## What each part does

| Part | Technology | In everyday terms |
| --- | --- | --- |
| `frontend/` | React, TypeScript, Vite, Tailwind CSS | The website people see and click. React builds the page out of components. TypeScript catches many mistakes before the website runs. Vite starts the development website and creates the files for a release build. Tailwind provides utility classes for styling. |
| `backend/` | Java 21, Spring Boot, Spring MVC | The main application server. It will own application rules and data access. A browser request goes through a Controller, then a Service for decisions, then a Repository for database work. The initial API only has a health check. |
| `ai-service/` | Python 3.12, FastAPI, Pydantic | A separate internal service for future AI-related work. FastAPI exposes HTTP endpoints; Pydantic checks the shape of request and response data. The initial service only reports whether it is running. |
| PostgreSQL | PostgreSQL 16 with pgvector | The relational database: it stores structured rows such as users and catalog entries. The pgvector extension adds a way to store and compare number-vectors later, for AI search. Stage 1 creates no application tables. |
| MinIO | S3-compatible object storage | A local service for files. It behaves similarly to an S3 cloud bucket, so the project can develop file workflows without cloud credentials. |
| Docker Compose | Docker | A repeatable way to start PostgreSQL and MinIO together with the same settings on each teammate's machine. |

## How a request moves through the system

1. A person opens the React website in their browser.
2. The browser asks the Vite development server for `/api/...`.
3. Vite forwards that path to the Spring API. In production, a web server will serve the built website and route API requests instead.
4. Spring handles the request. Later, its services will apply the app's rules and repositories will read or write PostgreSQL.
5. Spring may call FastAPI for optional AI work. The browser should not call FastAPI directly.
6. File bytes will use private object storage; PostgreSQL should store their metadata, not the file contents.

The current placeholder flows are simpler: the React page renders without an API call, while Spring and FastAPI each answer their own health endpoint.

## What the backend dependencies are for

- **Spring Web MVC** receives HTTP requests and maps them to controller methods.
- **Spring Validation** checks incoming request data.
- **Spring Security** protects endpoints; currently health checks are public and other paths require HTTP Basic authentication.
- **Spring Data JPA** maps Java objects to relational database data.
- **PostgreSQL JDBC driver** lets Java connect to PostgreSQL.
- **Flyway** applies versioned SQL database changes. New tables belong in new migration files; Hibernate is set to `validate` rather than silently changing the database.
- **Actuator** provides operational endpoints such as health.
- **JUnit / Spring Test / Testcontainers** support automated checks, including tests against real containers when integration tests are added.

## What the frontend dependencies are for

- **React and React DOM** render interactive pages in the browser.
- **TypeScript** adds static types to JavaScript.
- **Vite** runs the local development server and builds production assets.
- **Tailwind CSS** supplies styling utility classes.
- **Radix UI and shadcn-compatible utilities** provide accessible building blocks and class-merging helpers. shadcn/ui components can be added as needed; the starter uses a simple custom page rather than generating a large component library.
- **Vitest and Testing Library** run UI tests and check what a user can see and interact with.
- **ESLint** reports common code problems.

## Why there are lockfiles and version pins

A dependency is external code a project uses. A **direct dependency** is named by this project; a **transitive dependency** is required by another dependency. If those versions drift, teammates can get different behavior even from the same source.

- `frontend/package.json` lists direct JavaScript packages; `frontend/package-lock.json` records the exact dependency tree. `npm ci` installs that tree exactly.
- `ai-service/requirements.txt` lists direct Python packages; `ai-service/requirements.lock` records exact transitive versions and hashes. Install it with `python -m pip install -r requirements.lock`.
- `backend/pom.xml` lists Java dependencies. Spring Boot's pinned parent manages a compatible dependency set; use the repository Maven wrapper (`mvnw`) so Maven itself is pinned too. Since the Maven wrapper is at the repository root and the backend `pom.xml` is in `backend/`, run `../mvnw` from that folder.
- `.java-version`, `.node-version`, and `.python-version` tell the team which runtimes to select. Docker image tags pin local database and storage versions.

When a dependency changes, update its manifest and lockfile together; do not hand-edit a generated lockfile. See [DEPENDENCIES.md](DEPENDENCIES.md) for all shared pins and [RUNBOOK.md](RUNBOOK.md) for copyable setup commands.

## Important configuration note

Docker Compose automatically reads the root `.env` file. Vite reads its own `.env` files. Spring Boot and FastAPI do **not** read `.env` files in this setup: their `.env.example` files are examples of environment variables, which must be exported in the shell or provided by the process manager. `.env.example` values are local-only; never place real credentials in a `VITE_` variable or commit a filled-in `.env`.

## Health checks and commands

- `GET http://localhost:8080/api/v1/health` confirms that the Spring application responds.
- `GET http://localhost:8000/health` confirms that FastAPI responds.
- Open `http://localhost:5173` to see the frontend shell.
- `docker compose up -d` starts local database and file storage.
- `npm run lint`, `npm run typecheck`, `npm test`, and `npm run build` check the frontend.
- `../mvnw verify` from `backend/` builds and tests the Java service.
- `.venv/bin/python -m pytest` and `.venv/bin/python -m ruff check app tests` from `ai-service/` test and lint the Python service.

An `ok` health response only says that a process is responding. It does **not** mean future domain features, cloud deployment, AI providers, or trusted legal/medical information are configured.
