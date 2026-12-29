# Passage AI

Helps applicants plan studying abroad: profile, university, scholarship, career and hospital search, documents, timeline and reminders, finance and visa checks, AI document drafts and mock visa interviews. Admins manage and verify the reference data. Built for CSE470 at BRAC University.

| Part | Folder | Stack | Port |
|---|---|---|---|
| Frontend | `view/` | React, TypeScript, Vite | 5173 |
| Backend | `controller/`, `model/` | Java 25, Spring Boot, PostgreSQL | 8080 |
| AI service | `ai-service/` | Python 3.12, FastAPI | 8000 |

The frontend calls only the backend, and only the backend calls the AI service.

## Run everything with Docker

```bash
cp .env.example .env      # set POSTGRES_PASSWORD, JWT_SECRET and the first admin
docker compose up --build
```

Open http://localhost:5173. This uses its own database, not the shared one.

## Run the parts for development

Copy each `.env.example` to `.env` in the same folder and fill it in, then use one terminal per part:

```bash
./mvnw -pl controller -am spring-boot:run
cd view && npm install && npm run dev
cd ai-service && pip install -r requirements.txt && uvicorn app.main:app --reload --port 8000
```

Starting the backend applies pending database migrations to the database in `controller/.env`.

## Test

```bash
docker start passageai-test-db    # first time: docs/database-migrations.md, section 7
./mvnw verify
cd view && npm run typecheck && npm run lint && npm run build
cd ai-service && python -m unittest
```

## Documentation

- [Deployment](docs/deployment.md)
- [Sprint plan and status](sprint-breakdown.md)
- [Classes and endpoints](class-info.md)
- [Database migrations](docs/database-migrations.md)
- [AI service contract](docs/ai-service-contract.md)
