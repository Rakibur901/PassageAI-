# AGENTS.md — Passage AI

Instructions for any AI coding agent working in this repository. Read this file first, then `sprint-breakdown.md` (what to build and in what order) and `class-info.md` (classes, relationships, endpoints). design from `SKILL.md`. after feature branch merge mark that feature completed in `sprint-breakdown.md`.

## 1. Project

Passage AI is an AI-assisted platform that helps applicants plan studying abroad: profile, university/scholarship/occupation/hospital search, documents, timeline and reminders, finance and visa assessment, AI document generation and mock visa interviews, plus an admin side for reference data. It is a university course project (CSE470, BRAC University) delivered incrementally over four sprints.

## 2. Architecture

The system is **three separately deployable parts** (view, backend, AI service). The backend is split into two Maven modules: `controller/` (the Spring Boot app) and `model/` (the persistence layer). It is _not_ a single pure-MVC application. MVC thinking applies to how the parts map, but the hard rule is the separation between the parts.

```
┌────────────────────┐   HTTPS/JSON    ┌──────────────────────────────┐   REST    ┌────────────────────┐
│ Frontend  (View)   │ ──────────────► │ Backend (Spring Boot)        │ ────────► │ AI service         │
│ React + TypeScript │ ◄────────────── │ controller/ → service →      │ ◄──────── │ Python (FastAPI)   │
│ folder: view/      │                 │ model/ (repository → entity) │           │ folder: ai-service/│
└────────────────────┘                 └──────────────┬───────────────┘           └────────────────────┘
                                                      │ JPA
                                                      ▼
                                              PostgreSQL (Neon)
```

| Part       | Role                                                                                       | Folder        |
| ---------- | ------------------------------------------------------------------------------------------ | ------------- |
| Frontend   | The **View**: pages, components, UI state. Talks only to the backend                       | `view/`       |
| Controller | Spring Boot app: controllers, services, DTOs, security, config; business logic             | `controller/` |
| Model      | Persistence layer: JPA entities, repositories and Flyway migrations                        | `model/`      |
| AI service | Stateless Python service for AI features (document generation, mock interview)             | `ai-service/` |

Repository root: `PassageAI/`.

### Hard rules between the parts

1. The frontend calls **only the backend**. It never calls the AI service or the database.
2. The AI service is called **only by the backend** (through `AiClientService`). It has no database access and no knowledge of users or sessions. The backend passes everything it needs in the request.
3. All business rules, validation, authorization and persistence live in the **backend**. The frontend may validate for user experience, but never as the only check.
4. Each part has its own dependencies, config and run command. Don't share code between parts.

## 3. Tech stack

- **Backend:** Java, Spring Boot 4.1.2, Maven multi-module (group `com.PassageAI`, modules `model` and `controller`), Spring Web, Spring Data JPA, Spring Security with JWT, Bean Validation, Flyway, PostgreSQL (Neon). Runs on port 8080.
- **Frontend:** React + TypeScript (Vite), axios, react-router-dom. Minimal and fast. Runs on port 5173 in dev.
- **AI service:** Python, FastAPI, Pydantic. Runs on its own port (e.g. 8000).
- **Config:** secrets in `.env` files (never committed). Backend reads the database URL and credentials, `JWT_SECRET`, and the AI service URL from the environment.

## 4. Repository layout

```
PassageAI/
├── AGENTS.md
├── sprint-breakdown.md
├── class-info.md
├── docs/                  runbooks — read database-migrations.md before schema work
├── pom.xml                Maven parent; builds model then controller
├── model/                 persistence module (no web, security or business logic)
│   ├── pom.xml
│   └── src/main/java/com/PassageAI/backend/
│       ├── entity/        the Model: JPA entities and enums
│       └── repository/    Spring Data JPA interfaces
│   └── src/main/resources/db/migration/   Flyway: V1__..., V2__...
│   └── src/test/java/com/PassageAI/backend/entity/
├── controller/            Spring Boot app; depends on model
│   ├── pom.xml
│   ├── .env / .env.example
│   └── src/main/java/com/PassageAI/backend/
│       ├── config/        CORS, security configuration
│       ├── controller/    REST endpoints only
│       ├── service/       business logic
│       ├── dto/           request/response records
│       ├── security/      JwtService, JwtAuthFilter
│       └── exception/     global error handling
│   └── src/main/resources/application.properties
│   └── src/test/java/com/PassageAI/backend/{service,dto}/
├── view/
│   └── src/
│       ├── api/           axios client + one file per backend area
│       ├── context/       AuthContext
│       ├── hooks/         reusable React hooks
│       ├── components/    reusable UI (grouped by feature, plus ui/)
│       ├── lib/           small styling/utility helpers
│       ├── pages/         one page per feature (ProfilePage, UniversityPage, ...)
│       ├── routes/        ProtectedRoute, AdminRoute, ApplicantRoute
│       ├── assets/        fonts and static assets
│       └── types/         TypeScript types mirroring backend DTOs
└── ai-service/
    ├── app/               FastAPI app, routers, schemas, services
    └── requirements.txt
```

## 5. Backend rules

**Layering**

- `controller` → `service` → `repository` → `entity`. A controller never calls a repository. A repository never contains business logic.
- Maven modules: `controller/` may depend on `model/`; `model/` must never import web, service, security or DTO code.
- Java packages stay under `com.PassageAI.backend.*` in both modules, so component, entity and repository scanning work across the two jars.
- Controllers only: map HTTP to a service call, apply `@Valid`, return a DTO with the right status. No business logic.
- Services hold the logic and are transactional where they write data.
- Entities are **never returned from a controller**. Always map to a response DTO.

**DTOs and validation**

- Use Java `record`s for DTOs with Bean Validation annotations (see `RegisterRequest`).
- Normalize at the DTO boundary (trim and lowercase emails). Never trim passwords.
- Never log DTOs that contain passwords or tokens.

**Entities**

- Table names are plural `snake_case` (`users`, `applicant_profiles`). Column names are `snake_case`.
- UUID primary keys, `created_at` / `updated_at` on every table, enums stored with `@Enumerated(EnumType.STRING)`.
- No setters unless needed. Keep a `protected` no-arg constructor for JPA and a constructor for required fields.
- Use `User` (role `APPLICANT`) plus `ApplicantProfile` for applicants. There is no separate `Applicant` table.

**Database**

- Schema changes go in **new Flyway migrations** only. Never edit a migration that has been applied.
- If Flyway reports a **checksum mismatch**, another rule was broken: an applied file changed. Do not edit it again and do not disable validation. Follow `docs/database-migrations.md`: `flyway repair` for the history, then a forward, idempotent migration if the real table is behind.
- Check `docs/database-migrations.md` and the migration ledger in `sprint-breakdown.md` before adding a file; use the next free version.
- `spring.jpa.hibernate.ddl-auto` is `validate`. Hibernate must never create or alter tables.
- Foreign keys and unique constraints belong in the migration, not just in annotations.

**REST**

- Paths under `/api/...`, plural nouns, JSON only. Use proper statuses: 200, 201, 204, 400, 401, 403, 404, 409 (duplicates), 422 if needed.
- Lists that can grow are paginated.
- Errors come from one `@RestControllerAdvice` and always have the same JSON shape (status, message, field errors when relevant).
- A duplicate email must return 409 (catch the unique-constraint violation too, not just `existsByEmail`).

**Security**

- Stateless JWT. Public: `/api/auth/**` and `/api/health`. Everything else needs a valid token.
- Roles: `APPLICANT` and `ADMIN`. Admin endpoints (`/api/admin/**`) require `ADMIN`. Users cannot choose their own role at registration.
- **Ownership checks are mandatory:** an applicant can only read or change their own profile, applications, documents, plans and sessions. Check ownership in the service, not only in the UI.
- Passwords hashed with BCrypt. Secrets only from environment variables.
- File uploads: validate type and size, store outside the web root, never trust the original file name.

**Calling the AI service**

- Only through `AiClientService`. Set timeouts, handle failure with a clear error (not a stack trace), and never send more personal data than the feature needs.

## 6. Frontend rules (View)

- Follow `view/DESIGN.md` for every visual decision: tokens, text styles, icons, motion and states. It maps `SKILL.md` onto this codebase, so read it before styling anything.
- TypeScript strict mode. No `any`. Types in `types/` mirror the backend DTOs.
- All HTTP goes through the single axios instance in `api/client.ts` (base URL from `VITE_API_URL`, token attached by an interceptor, logout on 401). Never call `fetch` or axios directly inside components.
- Pages are named after the requirements (`ProfilePage`, `UniversityPage`, `DocumentPage`, ...). Reusable pieces go in `components/`.
- Auth state in `AuthContext`; protected pages wrapped in `ProtectedRoute`.
- Every page handles **loading, error and empty** states.
- No business rules in the UI. Calculations like scores, funding gaps and progress come from the backend.
- Keep it minimal and fast. The approved styling stack is already set up in `view/`: Tailwind CSS v4, Radix UI primitives, `class-variance-authority`, `clsx` + `tailwind-merge`, Phosphor icons and Fontsource. Use those; don't add another UI framework or component library without asking. Make layouts responsive from the start.
- Never put secrets in frontend code or `VITE_` variables.

## 7. AI service rules (Python)

- FastAPI with Pydantic request/response models. Keep it stateless.
- Planned endpoints:
  - `POST /ai/documents/generate` — profile data and document type in, generated text out
  - `POST /ai/interview/next` — conversation so far and visa context in, next question out
  - `POST /ai/interview/feedback` — full conversation in, score and feedback out
- The model provider API key lives only in this service's environment variables.
- Don't log personal data or full prompts. Return clear errors with proper HTTP statuses so the backend can handle them.
- No database access and no calls to the frontend.

## 8. Current state and where to look

- **Sprints 0–3 are done.** Sprint 0 and 1: skeletons, auth, F1 profile, F21 reference data, F4 occupations, F3 universities, F6 scholarships, F5 hospitals (`V1`–`V6`). Sprint 2: F9 documents, F7 timeline, F18 progress tracking, F8 reminders, F17 appointments and F10 document validation (`V7`–`V9`, `V10` aligning `documents` with the committed V7, `V11` appointments; F10 needed no migration). Sprint 3: F12 financial planning (`V12`), F13 proof of funds (no migration), F2 readiness (no migration), F14 visa risk (`V13`), F11 AI document generation (`V14`, `GeneratedDocument`, `DocumentGenerationService`, `DocumentGeneratorPage`) and F15 mock visa interviews (`V15`, `InterviewSession`, `InterviewService`, `InterviewPage`).
- **Sprint 4 features are done:** F16 readiness review (no migration), F19 departure and F20 arrival planning (`V16`), F23 information collection (`V17`), F24 source verification (`V18`) and F22 usage monitoring (`V19`). Application status changes (F18) and end-to-end testing are done too. What is left in `sprint-breakdown.md` is hosting (see `docs/deployment.md`) and the report. The Python AI service is running in `ai-service/` (FastAPI document generation and interview endpoints; `AI_API_KEY` enables the provider, otherwise deterministic local fallback). See `docs/ai-service-contract.md`.
- Features are built **one at a time as vertical slices**: migration → entity → repository → service → controller → React page → test.
- The feature order, dependencies and per-feature task lists are in `sprint-breakdown.md`. The classes, relationships, enums and endpoints are in `class-info.md`. If code and these files disagree, tell the developer rather than silently changing either.

## 9. Commands (verify against the repo)

```
Backend     ./mvnw test                                # from repo root; runs model + controller tests
            docker start passageai-test-db             # needed by the tests; first-time setup: docs/database-migrations.md section 7
            ./mvnw -pl controller -am spring-boot:run  # http://localhost:8080
Frontend    cd view && npm install && npm run dev      # http://localhost:5173
            cd view && npm run build
AI service  cd ai-service && uvicorn app.main:app --reload --port 8000
Health      GET http://localhost:8080/api/health
```

## 10. Git workflow

- Branches: `main` (stable), `develop` (integration), `feature/F<ID>-<short-name>` per feature.
- Never commit directly to `main`. Never commit `.env`, secrets, or build output.
- Small commits with clear messages (`feat(F1): add profile entity and migration`).
- A feature is done only when it works end to end from the UI, validation and errors are handled, it is tested, and it is merged to `develop`.

## 11. Working style with the developer

The developer is a student who **wants to write the code themselves**. Default behavior:

1. **Guide, don't take over.** Explain what to build and why, in small steps, in the order of the sprint plan. Don't create or modify project files unless asked to.
2. **Review what they paste.** Say what the code does, whether it has bugs, and what to improve. Be specific and honest, including when something is wrong or risky.
3. **Show minimal snippets** only when needed to unblock them (a tricky annotation, a config line). Prefer explaining the idea.
4. **Explain trade-offs and errors.** When something fails, help them read the error and find the cause rather than just handing over a fix.
5. **Keep to the plan.** Don't add features, dependencies or architecture changes that aren't in the sprint plan without asking first.
6. If asked explicitly to write or generate something, do it, following all the rules above.

## 12. Don'ts

- Don't return JPA entities from controllers.
- Don't put business logic in controllers or in React components.
- Don't let the frontend call the AI service, or let the AI service touch the database.
- Don't edit an applied Flyway migration, or let Hibernate change the schema.
- Don't skip ownership or role checks on an endpoint.
- Don't log or return passwords, password hashes, JWTs or API keys.
- Don't commit secrets or `.env` files.
- Don't add libraries or restructure packages without asking.
- Don't mark work as done if it hasn't been run and tested.
