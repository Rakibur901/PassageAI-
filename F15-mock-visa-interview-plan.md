# F15 Mock Visa Interview — build plan

Branch: `feature/F15-mock-visa-interview`. Work in the dedicated worktree
created for this feature; do not merge to `develop` (the orchestrator reviews
and merges).

Depends on the shared foundation already on `develop`:

- `ai-service/` FastAPI skeleton (`app/main.py`, `app/config.py`, `app/llm.py`,
  placeholder `app/routers/interview.py`)
- `controller/.../service/AiClientService.java` + `dto/Ai*.java` wire DTOs
- `docs/ai-service-contract.md` — the exact JSON contract. Follow it; do not
  rename fields or change the client contract.

F14 is already merged: reuse `VisaRiskAssessmentRepository` to include the
latest risk assessment in the interview context (optional — no assessment yet
means null risk fields). Read `AGENTS.md`, `docs/database-migrations.md`,
`view/DESIGN.md`, `sprint-breakdown.md` (§ F15, migration ledger) and
`class-info.md` (`InterviewSession`, `InterviewMessage`, planned endpoints)
before editing.

## Endpoints (Spring Boot)

New `InterviewController` (`@RestController @RequestMapping("/api")`,
`@PreAuthorize("hasRole('APPLICANT')")`, `@Validated`) — thin, service only:

- `POST /api/applications/{applicationId}/interviews` → 201. Starts a session
  and returns `InterviewSessionResponse` with the first interviewer question.
- `GET /api/applications/{applicationId}/interviews?page=0&size=10` → 200
  `PageResponse<InterviewSessionSummaryResponse>` (newest first, caller's
  owned application only).
- `GET /api/interviews/{id}` → 200 `InterviewSessionResponse` with messages
  ordered by sequence, or 404 when not owned.
- `POST /api/interviews/{id}/answer` → 200 `InterviewSessionResponse` with the
  applicant's answer and the next interviewer question appended. Body
  `InterviewAnswerRequest` (`content` `@NotBlank @Size(max = 2000)`).
- `POST /api/interviews/{id}/finish` → 200 `InterviewSessionResponse` with
  status `COMPLETED`, `endedAt`, `overallScore`, `feedback`.

Ownership: resolve the profile from `principal.id()`; application via
`applicationRepository.findByIdAndProfileId` or 404 `Application not found`;
session via `findByIdAndApplicationProfileUserId` or 404 `Interview session not
found`. Answering/finishing a `COMPLETED` session → `409 CONFLICT` with a
clear message; finishing with no applicant answer yet → `400 BAD_REQUEST`.
Never return entities.

## 1. Database — `V15__create_interview_sessions.sql`

Confirm the folder's next free number is `V15` before creating the file (if the
folder disagrees, the folder wins and renumber the ledger note). Never edit
`V1`–`V14`. Read `docs/database-migrations.md` first.

`model/src/main/resources/db/migration/V15__create_interview_sessions.sql`:

- `interview_sessions`: `id UUID PRIMARY KEY`,
  `application_id UUID NOT NULL` FK `applications(id)` `ON DELETE CASCADE`,
  `status VARCHAR(20) NOT NULL` CHECK `IN_PROGRESS, COMPLETED`,
  `started_at TIMESTAMPTZ NOT NULL`, `ended_at TIMESTAMPTZ NULL`,
  `overall_score INTEGER NULL` CHECK `overall_score BETWEEN 0 AND 100`,
  `feedback TEXT NULL`, `created_at` / `updated_at TIMESTAMPTZ NOT NULL
  DEFAULT now()`. Index `(application_id, started_at DESC)`.
- `interview_messages`: `id UUID PRIMARY KEY`,
  `session_id UUID NOT NULL` FK `interview_sessions(id)` `ON DELETE CASCADE`,
  `sequence INTEGER NOT NULL` CHECK `sequence >= 0`,
  `speaker VARCHAR(20) NOT NULL` CHECK `INTERVIEWER, APPLICANT`,
  `content TEXT NOT NULL`, `feedback TEXT NULL`,
  `created_at` / `updated_at TIMESTAMPTZ NOT NULL DEFAULT now()`.
  Unique `(session_id, sequence)`; index `(session_id)`.

## 2. Model and repository

- `model/.../entity/InterviewStatus.java`: `IN_PROGRESS, COMPLETED`.
- `model/.../entity/Speaker.java`: `INTERVIEWER, APPLICANT`.
- `model/.../entity/InterviewSession.java` extends `BaseEntity`:
  `@ManyToOne(optional = false) Application application`,
  `@Enumerated(STRING) InterviewStatus status`, `startedAt`, `endedAt`,
  `Integer overallScore`, `feedback`,
  `@OneToMany(mappedBy = "session", cascade = ALL, orphanRemoval = true)
  @OrderBy("sequence ASC") List<InterviewMessage> messages`, constructor for a
  new in-progress session, `addMessage(Speaker, String content)` (assigns the
  next sequence and attaches to the session), `finish(int score, String
  feedback, Instant endedAt)`, getters.
- `model/.../entity/InterviewMessage.java` extends `BaseEntity`:
  `@ManyToOne(optional = false) InterviewSession session`, `sequence`,
  `@Enumerated(STRING) Speaker speaker`, `content` (`TEXT`), `feedback`
  (`TEXT`, nullable), package-private/public constructor, getters.
- `model/.../repository/InterviewSessionRepository.java`:
  `findByIdAndApplicationProfileUserId(UUID id, UUID userId)` with
  `@EntityGraph(attributePaths = {"application", "application.university",
  "application.program", "messages"})`, and
  `Page<InterviewSession> findByApplicationIdAndApplicationProfileUserIdOrderByStartedAtDesc(...)`.

## 3. Backend

- DTO records: `InterviewAnswerRequest`, `InterviewMessageResponse`,
  `InterviewSessionResponse`, `InterviewSessionSummaryResponse` in
  `controller/.../dto/`.
- `controller/.../service/InterviewService.java`:
  - `@Transactional start(UUID userId, UUID applicationId)`: owned application;
    build the `visaContext` map per the contract (`destinationCountry` from
    the university, `universityName`, `programName`, `targetIntake`,
    `riskLevel`, `riskRecommendations`, `riskFactors` list of
    `{category, description, severity}` from the latest
    `VisaRiskAssessment` if any); call
    `aiClientService.nextQuestion(new AiInterviewRequest(context, List.of()))`;
    create the session at `Instant.now(clock)`, add the first `INTERVIEWER`
    message with sequence 0, save, return the full response. If the AI call
    fails nothing is saved.
  - `@Transactional answer(UUID userId, UUID interviewId, InterviewAnswerRequest
    request)`: owned session; only `IN_PROGRESS`; trim content and reject blank
    with `ApiException(BAD_REQUEST, "Answer cannot be blank")`; append the
    `APPLICANT` message; rebuild the conversation from all messages (speaker
    enum name + content) and context; call `nextQuestion`; append the
    `INTERVIEWER` reply; save; return full response.
  - `@Transactional finish(UUID userId, UUID interviewId)`: owned session; only
    `IN_PROGRESS`; require at least one applicant answer; call
    `aiClientService.interviewFeedback(...)` with the full conversation and
    context; `session.finish(score, feedback, Instant.now(clock))`; save;
    return full response.
  - `@Transactional(readOnly = true) get(UUID userId, UUID interviewId)` and
    `list(UUID userId, UUID applicationId, int page, int size)` (ownership via
    application first → 404 if not owned).
  - Map entities to DTOs inside the transaction (messages lazy). `AiClientService`
    failures propagate as `ApiException`; never log prompts or messages.
- `controller/.../controller/InterviewController.java` with the five endpoints.

## 4. Python AI service

Implement `ai-service/app/routers/interview.py` (keep router prefix
`/ai/interview`, add `POST /next` and `POST /feedback`):

- Pydantic models matching the contract: `RiskFactor`, `VisaContext` (all
  fields optional/nullable), `InterviewMessage` (`speaker` literal
  `INTERVIEWER|APPLICANT`, `content`), `InterviewRequest`, `NextQuestionResponse`
  `{ "question": str }`, `FeedbackResponse` `{ "score": int, "feedback": str }`.
- `/next`: when the provider is configured, build a system prompt (strict,
  realistic visa officer conducting a mock student-visa interview; ask one
  short question at a time; never answer for the applicant) and a user prompt
  from the visa context + conversation; call `await chat_completion(...)` and
  return the stripped text as `question`. Otherwise return a deterministic
  fallback question based on how many `APPLICANT` messages exist, cycling
  through a fixed question bank (first question should reference the
  university/program/destination when present; later ones cover funding, plans
  after graduation, ties to home country, work/study history, language
  ability, and any risk factors). It must be non-empty and must not repeat the
  same question back-to-back.
- `/feedback`: when the provider is configured, ask for strict JSON
  `{"score": 0-100 integer, "feedback": "..."}` and parse it from the reply
  (strip code fences; invalid JSON/shape raises
  `LLMError("The AI provider returned an unexpected response.", 502)`);
  otherwise return a deterministic score (0–100, based on answer count/length)
  and a short constructive feedback sentence referencing the number of answers
  and context. Score is always an integer clamped 0–100; feedback non-empty.
- Do not log prompts or profile data. Let `LLMError` propagate (handled in
  `main.py`).

## 5. Frontend

- `view/src/types/interview.ts` and `view/src/api/interview.ts`
  (`listInterviewSessions`, `startInterview`, `getInterviewSession`,
  `answerInterview`, `finishInterview`) using the shared `api` client only.
- `view/src/pages/InterviewPage.tsx` at `/interview` inside `ApplicantRoute` in
  `view/src/App.tsx`:
  - app page shell per `view/DESIGN.md` (AppHeader, header block, shared
    components/tokens only).
  - application selector patterned after `VisaRiskPage`; load sessions for it;
    `Start interview` button (`POST`), disabled while in flight.
  - chat-style transcript for the open session (interviewer and applicant
    bubbles, distinct tones, accessible text), answer textarea + Send button
    (disabled while sending or when completed); `Finish interview` button.
  - completed session shows score card and feedback, transcript read-only;
    past sessions list lets the applicant reopen one.
  - loading skeletons, error `Alert variant="destructive"` with retry,
    empty states for no applications/no sessions; AI service errors from the
    API shown clearly; no business rules in React.
- Add the workspace navigation item in
  `view/src/components/layout/AppSidebar.tsx` and a tool card in
  `view/src/pages/DashboardPage.tsx`.

## 6. Tests

- `controller/src/test/java/com/PassageAI/backend/service/InterviewServiceTest.java`
  (Mockito + fixed `Clock`; mock repositories, `AiClientService`,
  `VisaRiskAssessmentRepository`):
  - start creates an `IN_PROGRESS` session at clock time with the first
    `INTERVIEWER` message sequence 0 and passes a visa context containing
    university/program/risk data; ownership 404; AI failure saves nothing.
  - answer appends `APPLICANT` then `INTERVIEWER` messages with sequential
    numbers, trims content, and sends the full conversation to the AI client;
    blank answer 400; other applicant's session 404; completed session 409.
  - finish calls feedback, sets `COMPLETED`, `endedAt`, `overallScore`,
    `feedback`; finishing twice 409; finishing with no answers 400; get other
    applicant's session 404; list returns only the owned application's
    sessions.
- `ai-service/tests/test_interview.py` using `unittest.TestCase` +
  `fastapi.testclient.TestClient` with `AI_API_KEY` unset (stub mode):
  - `/next` returns a non-empty question and advances with conversation
    length; `/feedback` returns an integer score 0–100 and non-empty feedback;
    invalid speaker/document payload returns 422.
- Run from the worktree: `./mvnw test`, `cd view && npm run build` (and `npm
  run lint`), `cd ai-service && python3 -m unittest discover -s tests`. Also
  confirm `app.main` imports and routes are registered.

## 7. Docs and commit

- Update `sprint-breakdown.md`: tick the F15 tasks and mark the `V15` ledger
  row `in repo, auto-applies on next start`.
- Update `class-info.md`: mirror the new entities/enums, repository,
  `InterviewService`, `InterviewController`, and move the interview endpoints
  to the Built section. Do **not** edit `AGENTS.md`.
- Do not edit `.env` files or any applied migration. Do not merge the branch.
- Commit on the feature branch in small clear commits (e.g.
  `feat(F15): add interview session model and migration`, `feat(F15): add
  interview service and endpoints`, `feat(F15): add mock interview page`,
  `feat(F15): add AI service interview endpoints`).
- Final report: commands run and their results, files changed, any assumptions
  or anything left unverified.
