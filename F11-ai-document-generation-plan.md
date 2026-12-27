# F11 AI Document Generation — build plan

Branch: `feature/F11-ai-document-generation`. Work in the dedicated worktree
created for this feature; do not merge to `develop` (the orchestrator reviews
and merges).

Depends on the shared foundation already on `develop`:

- `ai-service/` FastAPI skeleton (`app/main.py`, `app/config.py`, `app/llm.py`,
  placeholder `app/routers/documents.py`)
- `controller/.../service/AiClientService.java` + `dto/Ai*.java` wire DTOs
- `docs/ai-service-contract.md` — the exact JSON contract. Follow it; do not
  rename fields or change the client contract.

Read `AGENTS.md`, `docs/database-migrations.md`, `view/DESIGN.md`,
`sprint-breakdown.md` (§ F11, migration ledger) and `class-info.md`
(`GeneratedDocument` and F11 notes) before editing.

## Endpoints (Spring Boot)

New `GeneratedDocumentController` at `/api/generated-documents`,
`@PreAuthorize("hasRole('APPLICANT')")`, `@Validated`:

- `POST /api/generated-documents` → 201. Body `GenerateDocumentRequest`
  (`docType` `@NotNull GeneratedDocType`, optional `applicationId`,
  optional `extraNotes` `@Size(max = 1000)`). Calls AI, stores a new DRAFT row
  with the next version for that profile + doc type, returns
  `GeneratedDocumentResponse`.
- `GET /api/generated-documents?docType=&applicationId=&page=0&size=10` → 200
  `PageResponse<GeneratedDocumentResponse>` for the caller only, newest
  `generatedAt` first. `page` `@Min(0)`, `size` `@Min(1) @Max(50)`.
- `GET /api/generated-documents/{id}` → 200, or 404 when not owned.
- `PATCH /api/generated-documents/{id}` → 200. Body
  `UpdateGeneratedDocumentRequest` (optional `content` `@Size(max = 20000)`,
  optional `status`; at least one field required). Trims content, rejects blank
  content, returns the updated record.

Ownership: resolve the profile from `principal.id()`; an `applicationId` must
belong to that profile (`applicationRepository.findByIdAndProfileId`) or 404;
a document id uses `findByIdAndProfileId` or 404 `Generated document not found`.
Never return entities.

## 1. Database — `V14__create_generated_documents.sql`

Confirm the folder's next free number is `V14` before creating the file (if the
folder disagrees, the folder wins and renumber the ledger note). Never edit
`V1`–`V13`. Read `docs/database-migrations.md` first.

`model/src/main/resources/db/migration/V14__create_generated_documents.sql`:

- `generated_documents`: `id UUID PRIMARY KEY`,
  `profile_id UUID NOT NULL` FK `applicant_profiles(id)` `ON DELETE CASCADE`,
  `application_id UUID NULL` FK `applications(id)` `ON DELETE SET NULL`,
  `doc_type VARCHAR(30) NOT NULL` CHECK `SOP, COVER_LETTER, MOTIVATION_LETTER,
  OTHER`, `inputs TEXT NOT NULL` (JSON snapshot of exactly what was sent to the
  AI service), `content TEXT NOT NULL`, `version INTEGER NOT NULL` CHECK
  `version >= 1`, `status VARCHAR(20) NOT NULL` CHECK `DRAFT, FINAL`,
  `generated_at TIMESTAMPTZ NOT NULL`, `created_at` / `updated_at TIMESTAMPTZ
  NOT NULL DEFAULT now()`.
- Constraints/indexes: unique `(profile_id, doc_type, version)`; index
  `(profile_id, generated_at DESC)` and `(application_id)`.

## 2. Model and repository

- `model/.../entity/GeneratedDocType.java`: `SOP, COVER_LETTER,
  MOTIVATION_LETTER, OTHER`.
- `model/.../entity/GenerationStatus.java`: `DRAFT, FINAL`.
- `model/.../entity/GeneratedDocument.java` extends `BaseEntity`:
  `@ManyToOne(optional = false) ApplicantProfile profile`,
  `@ManyToOne(optional = true) Application application`,
  `@Enumerated(STRING) GeneratedDocType docType`, `inputs`, `content`,
  `int version`, `@Enumerated(STRING) GenerationStatus status`, `generatedAt`.
  Protected no-arg constructor + constructor for a generated document; an
  `updateContent` method (trimmed content, optional status change); getters.
- `model/.../repository/GeneratedDocumentRepository.java`: list by profile
  ordered by `generatedAt DESC` (optionally filtered by `docType` /
  `applicationId`), `findByIdAndProfileId`, and
  `findFirstByProfileIdAndDocTypeOrderByVersionDesc` to compute the next
  version. Add an `@EntityGraph` for `application`, `application.university`,
  `application.program` where needed.

## 3. Backend

- `controller/.../dto/GenerateDocumentRequest.java`,
  `UpdateGeneratedDocumentRequest.java`, `GeneratedDocumentResponse.java`
  (include `id`, `applicationId`, `universityName`, `programName`, `docType`,
  `content`, `version`, `status`, `generatedAt`, `createdAt`, `updatedAt`).
- `controller/.../service/DocumentGenerationService.java`
  - `@Transactional generate(UUID userId, GenerateDocumentRequest request)`:
    load profile (404 if missing, message `Create your profile before
    generating documents`), validate optional application ownership, build
    `AiDocumentRequest` from the profile + application maps exactly per
    `docs/ai-service-contract.md` (educations, workExperiences, languageTests
    with the contract's camelCase keys; null-safe lists), call
    `aiClientService.generateDocument(...)`, serialise the same request maps to
    JSON for `inputs`, set `generatedAt = Instant.now(clock)`, next version,
    `DRAFT`, save and map to response. Only send the profile/application data
    the feature needs; never log it.
  - `@Transactional(readOnly = true) list(UUID userId, GeneratedDocType docType,
    UUID applicationId, int page, int size)`.
  - `@Transactional(readOnly = true) get(UUID userId, UUID id)`.
  - `@Transactional update(UUID userId, UUID id, UpdateGeneratedDocumentRequest
    request)`: ownership 404, reject an empty patch or blank content with
    `ApiException(BAD_REQUEST, ...)`, save and return.
  - `AiClientService` failures propagate as `ApiException`; nothing is saved
    when the AI call fails.
- `controller/.../controller/GeneratedDocumentController.java` (thin, service
  only).

## 4. Python AI service

Implement `ai-service/app/routers/documents.py` (keep the existing router prefix
`/ai/documents`, add `POST /generate`):

- Pydantic request/response models matching the contract
  (`DocumentType` literal, profile/education/work/language models, optional
  application, optional `extraNotes`; response `{ "content": "..." }`).
- If `get_settings().provider_configured`: build a clear system prompt (expert
  study-abroad application writer, plain text only, no markdown fences) and a
  user prompt from the profile/application/notes, call
  `await chat_completion(...)`, return stripped text.
- Otherwise: deterministic local fallback template (different header and tone
  per document type) that uses the applicant name, latest education, target
  field/university/program and extra notes. It must be non-empty and must
  mention the university/program when provided, so the UI, tests and demos work
  with no API key.
- Do not log prompts or profile data. Let `LLMError` propagate (handled in
  `main.py`).

## 5. Frontend

- `view/src/types/generatedDocument.ts` and
  `view/src/api/generatedDocuments.ts` (`generateDocument`,
  `listGeneratedDocuments`, `getGeneratedDocument`,
  `updateGeneratedDocument`) using the shared `api` client only.
- `view/src/pages/DocumentGeneratorPage.tsx` at `/document-generator` inside
  `ApplicantRoute` in `view/src/App.tsx`:
  - app page shell per `view/DESIGN.md` (AppHeader, header block, tokens and
    shared components only).
  - form: document type select (`SOP`, `COVER_LETTER`, `MOTIVATION_LETTER`,
    `OTHER`), optional application select (from `listApplications`), optional
    extra notes textarea, Generate button with in-flight state.
  - preview: editable textarea with the generated content; Save changes
    (`PATCH` content) and Mark final (`PATCH` status `FINAL`); status badge and
    version.
  - saved documents list (filter by type optionally); selecting a saved row
    loads it into the preview.
  - loading skeletons, error `Alert variant="destructive"` with retry, empty
    states for no applications/no generated docs; no business rules in React.
- Add the workspace navigation item in
  `view/src/components/layout/AppSidebar.tsx` and a tool card in
  `view/src/pages/DashboardPage.tsx`.

## 6. Tests

- `controller/src/test/java/com/PassageAI/backend/service/DocumentGenerationServiceTest.java`
  (Mockito + fixed `Clock`; mock repositories and `AiClientService`):
  - generate saves a DRAFT v1 with the AI content, clock time, snapshot JSON
    and the expected profile/application fields in the request; second
    generation for the same doc type stores version 2.
  - missing profile 404; application owned by someone else 404; AI failure
    propagates and the repository is never saved.
  - get/update/other applicant's document 404; update trims content, rejects
    blank content / empty patch, can mark FINAL; list returns only the
    caller's records.
- `ai-service/tests/test_documents.py` using `unittest.TestCase` +
  `fastapi.testclient.TestClient` with `AI_API_KEY` unset (stub mode):
  - valid SOP request returns 200 and non-empty `content` mentioning the
    programme/university; every `documentType` value works; invalid/missing
    `documentType` returns 422; missing profile returns 422.
- Run from the worktree: `./mvnw test`, `cd view && npm run build` (and `npm
  run lint`), `cd ai-service && python3 -m unittest discover -s tests`. Also
  start the Python app briefly or import `app.main` to confirm `/health` and
  the route are registered.

## 7. Docs and commit

- Update `sprint-breakdown.md`: tick the F11 tasks and mark the `V14` ledger row
  `in repo, auto-applies on next start`.
- Update `class-info.md`: mirror the new entity fields/enums, repository,
  `DocumentGenerationService`, and move the generated-document endpoints to the
  Built section. Do **not** edit `AGENTS.md`.
- Do not edit `.env` files or any applied migration. Do not merge the branch.
- Commit on the feature branch in small clear commits (e.g.
  `feat(F11): add generated document model and migration`, `feat(F11): add
  document generation service and endpoints`, `feat(F11): add document
  generator page`, `feat(F11): add AI service document endpoint`).
- Final report: commands run and their results, files changed, any assumptions
  or anything left unverified.
