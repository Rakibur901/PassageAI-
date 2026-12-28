# F2 Readiness Assessment — build plan

Branch: `feature/F2-readiness-assessment`.

F2 has no migration. `ReadinessReport` is a DTO calculated on demand; the
database stays as it is after `V12`.

## Endpoint

`GET /api/applicants/me/readiness` in `ApplicantController`.

Response: `ReadinessReport` with `score`, `missingItems`, `breakdown`.

## Score (weights live in `ReadinessService`)

| Block | Max | Rule |
|---|---|---|
| Profile | 40 | `round(profile.getCompletionPercent() * 40 / 100)`. |
| Documents | 25 | Required types come from the destination `VisaRequirement`; if none is on file, use `PASSPORT`, `TRANSCRIPT`, `LANGUAGE_CERTIFICATE`, `CV`. A type counts only when a document of that type is `VALID` and not expired on `LocalDate.now(clock)` (the F10 rule). Score `round(ready / required * 25)`. |
| Language | 15 | 15 when at least one language test exists whose expiry is absent or not before today; otherwise 0. |
| Funds | 20 | Take the applicant's most recent application and call `FinancialService.assessProofOfFunds(userId, applicationId)` (F13). 20 only when a plan is saved and `passed` is true; otherwise 0. |

`breakdown` keys: `profile`, `documents`, `language`, `funds`. `score` is their
sum clamped to 0–100.

Missing items are actionable strings, one per problem, for example:

- incomplete personal details and missing education/work entries
- the missing required document type names
- a missing or expired language test
- no application, an unsaved financial plan, or a failed proof of funds check

## Steps

### 1. Backend

- `controller/src/main/java/com/PassageAI/backend/dto/ReadinessReport.java`
- `controller/src/main/java/com/PassageAI/backend/service/ReadinessService.java`
  - `@Transactional(readOnly = true) calculateReadiness(UUID userId)`
  - profile via `ApplicantProfileRepository.findByUserId`; missing profile is 404
  - inject `Clock` and use `LocalDate.now(clock)`
  - documents via `DocumentRepository.findByOwnerIdOrderByCreatedAtDesc(userId)`
  - latest application via `ApplicationRepository.findByProfileId` page 0 size 1 sorted by `createdAt` descending
  - reuse `FinancialService`, no duplicated gap logic
- add the endpoint to `ApplicantController` (class already requires `APPLICANT`)

### 2. Frontend

- `view/src/types/readiness.ts`
- `view/src/api/readiness.ts` with `getReadiness()`
- `view/src/pages/ReadinessPage.tsx` at `/readiness` inside `ApplicantRoute`
  - score and progress bar, four breakdown tiles, missing-items checklist
  - links to `/profile`, `/documents`, `/financial-plan`
  - loading skeleton, error alert with retry, empty state on 404
  - no scoring logic in React
- route in `view/src/App.tsx`
- dashboard tool card in `view/src/pages/DashboardPage.tsx`
- drawer link in `view/src/components/layout/AppSidebar.tsx`

### 3. Tests

`controller/src/test/java/com/PassageAI/backend/service/ReadinessServiceTest.java`
with Mockito and a fixed `Clock`:

- no profile is 404
- fresh profile scores only the profile block and lists every missing item
- complete profile + valid documents + valid language test + passed plan is 100
- expired or invalid documents lower the documents block; another valid copy still counts
- unknown target country uses the core document set
- language test with future expiry and with no expiry both count; only expired tests do not
- no application, unsaved plan and failed plan each score funds 0 with the right item
- breakdown sums to score and score stays 0–100

## Done when

The page works with real data for a fresh and a complete account, the 404 path
shows the empty state, `./mvnw test` and `npm run build` pass, the branch is
merged to `develop`, and the F2 tasks are ticked in `sprint-breakdown.md`.
