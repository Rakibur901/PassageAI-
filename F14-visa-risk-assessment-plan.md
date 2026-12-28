# F14 Visa Risk Assessment — build plan

Branch: `feature/F14-visa-risk-assessment`.

Build after F2 is merged. F14 reads the F13 financial assessment and the F10
document checklist through their services.

## Endpoints

In a new `VisaController`:

- `POST /api/applications/{applicationId}/visa-risk` → 201, runs and stores a new assessment.
- `GET /api/applications/{applicationId}/visa-risk` → 200 latest assessment, or 404 `No assessment yet`.

Both require `APPLICANT`; ownership is resolved through the caller's profile so
another applicant's application is a 404.

## Risk rules (constants in `VisaRiskService`)

| Factor | Weight | Rule |
|---|---|---|
| Funds | 30 | `FinancialService.assessProofOfFunds`: no saved plan → 15 (unknown, not worst case); saved but failed → 30; passed → 0. |
| Documents | 25 | `DocumentValidationService.check`: no requirement on file → 15 (unknown). Otherwise `round(missingCount / requiredCount * 25)`, plus 5 when `invalidDocumentCount > 0`, capped at 25. Fully ready → 0. |
| Study gap | 15 | No education → 15. Ongoing education (`endDate == null`) is not a gap. Otherwise, if the latest education ended more than 24 months before today and no work experience started after that end date → 15. |
| Ties | 15 | No work experience → 10. Nationality differs from country of residence, or nationality is missing → 5. Ties are a proxy: the model has no property, family or job-tie fields; state this in the Javadoc. |
| Language | 15 | No language test → 15. Only expired tests → 10. Any non-expired test (no expiry counts as non-expired) → 0. |

A factor is stored and returned only when its weight is above 0.

- `riskScore` = sum of weights, clamped 0–100.
- `riskLevel`: LOW 0–24, MEDIUM 25–54, HIGH 55–100.
- Factor `severity`: weight ≥ 20 → HIGH, 10–19 → MEDIUM, otherwise LOW.
- `recommendations`: one short action per triggered factor, joined into the
  stored text; a clean result gets a maintenance sentence.
- All five categories assessed with no issue gives score 0.

## Steps

### 1. Database

`model/src/main/resources/db/migration/V13__create_visa_risk_assessments.sql`
(confirm `V13` is still free before creating it; read
`docs/database-migrations.md` first):

- `visa_risk_assessments`: `id UUID PK`, `application_id UUID NOT NULL`
  FK to `applications(id)` `ON DELETE CASCADE`, `risk_score INTEGER NOT NULL`
  with CHECK 0–100, `risk_level VARCHAR(10) NOT NULL` CHECK LOW/MEDIUM/HIGH,
  `recommendations TEXT NOT NULL`, `assessed_at TIMESTAMPTZ NOT NULL`,
  `created_at` / `updated_at`. Index `(application_id, assessed_at DESC)`.
- `visa_risk_assessment_factors`: `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`,
  `assessment_id UUID NOT NULL` FK to assessments `ON DELETE CASCADE`,
  `position INTEGER NOT NULL`, `category VARCHAR(40) NOT NULL`,
  `description VARCHAR(500) NOT NULL`, `severity VARCHAR(10) NOT NULL` CHECK
  LOW/MEDIUM/HIGH. Index on `assessment_id`. The generated default lets JPA
  insert element-collection rows without mapping the surrogate key.

Never edit V1–V12.

### 2. Model and repository

- `model/.../entity/RiskLevel.java`: `LOW, MEDIUM, HIGH`.
- `model/.../entity/RiskFactor.java`: `@Embeddable` with `category`,
  `description`, `severity` (enum stored as string).
- `model/.../entity/VisaRiskAssessment.java`: extends `BaseEntity`, `@ManyToOne`
  application, `riskScore`, `@Enumerated(STRING) RiskLevel`,
  `@ElementCollection` `List<RiskFactor>` mapped to
  `visa_risk_assessment_factors` with `@OrderColumn(name = "position")`,
  `recommendations`, `assessedAt`. Protected no-arg constructor.
- `model/.../repository/VisaRiskAssessmentRepository.java`:
  `findFirstByApplicationIdOrderByAssessedAtDesc(UUID applicationId)` with an
  `@EntityGraph` for `application.university` and `application.program`.

### 3. Backend

- `controller/.../dto/RiskFactorResponse.java` and `VisaRiskResponse.java`.
  Response includes `id`, `applicationId`, university/program names, `riskScore`,
  `riskLevel`, `riskFactors`, `recommendations`, `assessedAt`.
- `controller/.../service/VisaRiskService.java`
  - `@Transactional assess(UUID userId, UUID applicationId)`
  - `@Transactional(readOnly = true) latest(UUID userId, UUID applicationId)`
  - ownership via profile + `applicationRepository.findByIdAndProfileId`
  - reuse `FinancialService` and `DocumentValidationService`
  - private method per factor returning a small `(weight, category, description, recommendation)` value
  - `assessedAt = Instant.now(clock)`; use `LocalDate.now(clock)` for expiry and study gap
  - package-private static `levelFor(int score)` so tests can cover exact boundaries
- `controller/.../controller/VisaController.java` with both endpoints,
  `@PreAuthorize("hasRole('APPLICANT')")`, POST `@ResponseStatus(CREATED)`.

### 4. Frontend

- `view/src/types/visaRisk.ts`
- `view/src/api/visaRisk.ts`: `getLatestVisaRisk`, `runVisaRiskAssessment`
- `view/src/pages/VisaRiskPage.tsx` at `/visa-risk` inside `ApplicantRoute`
  - application selector patterned after `FinancialAssessmentPage`
  - load `GET` latest on selection; a 404 means "No assessment yet", not an error
  - "Run assessment" button: `POST`, disabled while in flight, shows the result
  - score, level badge with distinct tones, factor cards with severity, recommendations, assessed time
  - loading skeleton, error alert with retry, empty states for no applications / no assessment
  - no risk rules in React
- route in `view/src/App.tsx`
- dashboard tool card in `view/src/pages/DashboardPage.tsx`
- drawer link in `view/src/components/layout/AppSidebar.tsx`

### 5. Tests

`controller/src/test/java/com/PassageAI/backend/service/VisaRiskServiceTest.java`
(Mockito + fixed `Clock`; mock `FinancialService` and `DocumentValidationService`):

- `levelFor`: 0, 24 LOW; 25, 54 MEDIUM; 55, 100 HIGH
- score 0 when everything is clean; score 100 and clamp when everything is wrong
- funds: saved passed 0, saved failed 30, unsaved 15
- documents: complete 0, all missing 25, partial missing rounds, invalid adds 5 capped at 25, no requirement 15
- study gap: no education, old education without later work, old education with later work, recent/ongoing education
- ties: no work, nationality mismatch, missing nationality, both
- language: no test, only expired, valid, no expiry
- ownership: another applicant's application is 404; `latest` returns 404 when empty
- `assess` saves the assessment with the computed score, level, factors, recommendations and clock time

## Done when

Two POSTs store two rows and the page shows the latest with matching level and
factors, `./mvnw test` and `npm run build` pass, the branch is merged to
`develop`, and the F14 tasks plus the V13 ledger row are updated in
`sprint-breakdown.md`.
