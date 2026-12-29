# AI service contract (F11, F15)

The Python service in `ai-service/` is stateless. Spring Boot reaches it only
through `AiClientService` (`controller/.../service/AiClientService.java`) and the
shared wire DTOs in `controller/.../dto/Ai*.java`. The frontend never calls it.

## Run and environment

```bash
cd ai-service
python3 -m uvicorn app.main:app --reload --port 8000
```

Environment variables (read in `ai-service/app/config.py`, never put the key in
the Spring Boot app or the frontend):

| Variable | Default | Purpose |
| --- | --- | --- |
| `AI_API_KEY` | empty | OpenAI-compatible provider key. **Blank = deterministic local fallback** so dev, tests and demos work without network. |
| `AI_BASE_URL` | `https://api.openai.com/v1` | OpenAI-compatible base URL. |
| `AI_MODEL` | `gpt-4o-mini` | Model name sent to the provider. |
| `AI_TIMEOUT_SECONDS` | `25` | Provider request timeout. Keep it below the backend read timeout. |

`app/llm.py` provides `get_settings()` and `async chat_completion(system_prompt,
user_prompt) -> str`; provider failures raise `LLMError(message, status_code)`
which `main.py` turns into `{"detail": "..."}` with status 502/504/503. Each
router checks `get_settings().provider_configured`: when true it calls
`chat_completion`, otherwise it returns a deterministic template so the feature
and its tests still work. Routers must return `LLMError`/FastAPI `HTTPException`
with clear messages and must not log profile data or prompts.

## Endpoints

### `POST /ai/documents/generate` (F11)

Request (camelCase keys, `null` fields allowed):

```json
{
  "documentType": "SOP | COVER_LETTER | MOTIVATION_LETTER | OTHER",
  "profile": {
    "fullName": "string|null",
    "nationality": "string|null",
    "countryOfResidence": "string|null",
    "targetCountry": "string|null",
    "targetDegreeLevel": "string|null",
    "targetField": "string|null",
    "intendedIntake": "string|null",
    "educations": [
      {
        "institution": "string",
        "degreeLevel": "string",
        "fieldOfStudy": "string",
        "country": "string|null",
        "startDate": "YYYY-MM-DD",
        "endDate": "YYYY-MM-DD|null",
        "gpa": 3.7,
        "gradingScale": 4.0
      }
    ],
    "workExperiences": [
      {
        "employer": "string",
        "jobTitle": "string",
        "startDate": "YYYY-MM-DD",
        "endDate": "YYYY-MM-DD|null",
        "current": true,
        "description": "string|null"
      }
    ],
    "languageTests": [
      {
        "testType": "IELTS|TOEFL|PTE|DUOLINGO|OTHER",
        "overallScore": 7.5,
        "testDate": "YYYY-MM-DD",
        "expiryDate": "YYYY-MM-DD|null"
      }
    ]
  },
  "application": {
    "universityName": "string|null",
    "programName": "string|null",
    "country": "string|null",
    "targetIntake": "string|null"
  },
  "extraNotes": "string|null"
}
```

Response `200`: `{ "content": "string" }` (non-empty generated text).

### `POST /ai/interview/next` (F15)

Request:

```json
{
  "visaContext": {
    "destinationCountry": "string|null",
    "universityName": "string|null",
    "programName": "string|null",
    "targetIntake": "string|null",
    "riskLevel": "LOW|MEDIUM|HIGH|null",
    "riskRecommendations": "string|null",
    "riskFactors": [
      { "category": "string", "description": "string", "severity": "string" }
    ]
  },
  "messages": [
    { "speaker": "INTERVIEWER|APPLICANT", "content": "string" }
  ]
}
```

Response `200`: `{ "question": "string" }` — the next interviewer question,
taking the conversation so far into account.

### `POST /ai/interview/feedback` (F15)

Request: same shape as `/ai/interview/next`.

Response `200`: `{ "score": 0..100, "feedback": "string" }`.

## Backend client (`AiClientService`)

- Methods: `generateDocument(AiDocumentRequest) -> String`,
  `nextQuestion(AiInterviewRequest) -> String`,
  `interviewFeedback(AiInterviewRequest) -> AiInterviewFeedbackResponse`.
- Base URL `app.ai.base-url` (`AI_SERVICE_URL`, default
  `http://localhost:8000`); connect/read timeouts from
  `app.ai.connect-timeout-ms` / `app.ai.read-timeout-ms`.
- Provider/network failures become `ApiException` 502/503 with a clear message;
  feedback score is clamped to 0–100 and blank text is rejected.
- Unit tests mock `AiClientService`; it owns the JSON contract.
