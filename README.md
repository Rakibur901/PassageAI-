# PassageAI

PassageAI is a student project for planning and organizing international study and migration preparation. Read [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) and [PROJECT_PLAN.md](PROJECT_PLAN.md) before implementing a stage.

## Requirements and pinned versions

The shared toolchain and dependency-update policy are documented in [DEPENDENCIES.md](DEPENDENCIES.md). Use the committed lockfiles and Maven wrapper so every contributor builds from the same dependency versions.

New to the stack? Start with [explain.md](explain.md), which describes each service, its dependencies, and how requests move through the project.

## Quick start

1. Install the pinned Java, Node.js, Python and Docker Compose versions listed in [DEPENDENCIES.md](DEPENDENCIES.md).
2. Copy the root and service environment examples (commands and local-only credentials are in [RUNBOOK.md](RUNBOOK.md)).
3. Start local PostgreSQL/pgvector and MinIO:

   ```sh
   docker compose up -d
   ```

4. In separate terminals, start each app following the [runbook](RUNBOOK.md).

The browser app listens on `http://localhost:5173`, the Spring API on `http://localhost:8080/api/v1/health`, and the AI service on `http://localhost:8000/health`. Keep service credentials local; never commit populated `.env` files.

## Project status

The implementation stage and verified commands are recorded in [PROJECT_PLAN.md](PROJECT_PLAN.md). This project is not a source of official legal or medical advice. Reference information must be cited, reviewed and freshness-labeled before it is treated as trusted.

Stage 2 references: [implemented database design and diagrams](docs/architecture/stage2-database.md),
[API/internal schema conventions](docs/api/stage2-contract.md), and
[database migration/backup runbook](docs/setup/database.md).

## Team workflow

- Agree on task ownership before editing shared files; use short-lived branches and review each other's changes.
- Do not commit generated secrets, private user documents, or unverified material as authoritative data.
- Follow the academic-integrity requirements and obtain the remaining Project Outline sections and faculty decisions noted in the plan before claiming rubric compliance.
