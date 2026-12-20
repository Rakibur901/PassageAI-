# F10 — Document Validation: phased plan

F10 is Sprint 2, order 6. It turns the document store from F9 into something that
answers two questions:

1. **Is this file usable?** — per document: type, size, the stored file, and the
   expiry date.
2. **Does this application have everything it needs?** — per application: the
   applicant's documents compared with the destination country's
   `VisaRequirement.requiredDocuments`.

The result is shown on `DocumentValidationPage`.

| Phase | Outcome | Status |
| --- | --- | --- |
| 1 | Validation rules, `DocumentValidationService`, repository queries | Done |
| 2 | DTOs: per-document result and the application checklist | Done |
| 3 | Endpoints: `POST /api/documents/{id}/validate`, `GET /api/applications/{id}/document-check` | Done |
| 4 | Backend tests | Done |
| 5 | Frontend types, API client, status helpers | Done |
| 6 | `DocumentValidationPage`, route, navigation | Done |
| 7 | End-to-end verification, docs update, merge to `develop` | Done |

## Scope from the plan documents

`sprint-breakdown.md`, F10 — **no Flyway line, and none is needed**:

- Rule-based checks: file type, size, required types present, expiry date
- Compare uploaded types against the `VisaRequirement` document list
- Show validation status and notes on `DocumentValidationPage`

Everything it needs already exists:

| Need | Where it lives |
| --- | --- |
| Per-document result | `documents.validation_status`, `documents.validation_notes`, `documents.expiry_date` |
| Accepted types and the 10 MB limit | `DocumentService.ALLOWED_TYPES`, `MAX_FILE_BYTES` |
| Required documents per country | `visa_requirements` + `visa_requirement_documents` (seeded in `V4`) |
| Storage check | `DocumentStorage` |

`V12` therefore stays reserved for `financial_plans` (F12). No renumbering.

## Decisions taken up front

| Question | Decision | Why |
| --- | --- | --- |
| Which controller? | `POST /api/documents/{id}/validate` stays in `DocumentController`; `GET /api/applications/{id}/document-check` goes in `ApplicationController` | `class-info.md` lists both under `DocumentController`, but a class level `/api/documents` prefix cannot produce `/api/applications/...`. The path belongs to the applications resource, so `ApplicationController` owns it. Same reasoning used for `TaskController` (F18) and `AppointmentController` (F17). |
| Does F10 map `documents.application_id`? | **No** | F9 stores documents per owner, and the whole point of this feature is "does this applicant have everything", which is owner scoped. Mapping the column would force an upload/contract change (`applicationId` on upload) that the sprint plan does not ask for. The column stays unused and documented as such. |
| Does a document with the right type satisfy a requirement? | Only when it is **`VALID` and not expired** | Otherwise the checklist would be green before anything was checked. The row still says *why* it is not satisfied (missing, expired, not validated, invalid). |
| Overwriting F9's status on edit | Renaming, retyping or changing the expiry resets the document to `NOT_VALIDATED` | A validation result about different metadata is a lie. |
| Writing a validation result | Only through `POST /api/documents/{id}/validate` | The application check stays a read (`GET`), so it never mutates while rendering. |
| Re-validating an already valid document | Allowed, and the page offers "Re-check all" | A passport that was valid in March expires in April; re-running is how that is caught. |
| Clock | `java.time.Clock` injected, as in `ReminderService` | Expiry rules must be testable without waiting for a real date. |

## Rules

**Per document** — every rule produces a sentence in `validationNotes`.

| Rule | Fails when | Status |
| --- | --- | --- |
| Supported type | `contentType` is not `application/pdf`, `image/jpeg` or `image/png` | `INVALID` |
| Size | `sizeBytes <= 0` or `> 10 MB` | `INVALID` |
| File present | the stored key has no file on disk | `INVALID` |
| Expiry | `expiryDate` is in the past | `INVALID` |
| Expiry recorded | the type is `PASSPORT`, `LANGUAGE_CERTIFICATE`, `BANK_STATEMENT` or `VISA_FORM` and `expiryDate` is null | `NEEDS_REVIEW` |

Worst result wins: any `INVALID` → `INVALID`; else any review → `NEEDS_REVIEW`;
else `VALID`.

**Per application**

```
require the application through the caller's profile (foreign id → 404)
requirement = first visa requirement for the application's university country
documents   = the caller's documents, newest first
```

- No requirement row → `NO_REQUIREMENTS`, and only the per-document results are
  shown.
- For each required type, the satisfying document is the newest `VALID`,
  non-expired document of that type. The row carries the reason otherwise:
  *"No document uploaded"*, *"Expired on 2 Mar 2026"*, *"Not validated yet"*,
  *"Invalid: …"*.
- Overall status: `MISSING_DOCUMENTS` if any required type is unsatisfied,
  else `NEEDS_ATTENTION` if any document is `INVALID` or expired, else
  `COMPLETE`.

## Endpoints

```
POST /api/documents/{id}/validate              200  validate one document, returns it
GET  /api/applications/{id}/document-check     200  the checklist for one application
```

Both require `APPLICANT`. Ownership is in the query / through the profile, so
another applicant's id is a `404`.

The check response, so the page needs one request:

```json
{
  "applicationId": "…", "universityName": "…", "programName": "…",
  "country": "United Kingdom", "visaType": "Student Visa (Tier 4)",
  "status": "MISSING_DOCUMENTS", "summary": "2 of 6 required documents are ready…",
  "requiredCount": 6, "satisfiedCount": 2, "missingCount": 4,
  "invalidDocumentCount": 0, "unvalidatedDocumentCount": 1,
  "requirements": [ { "type": "PASSPORT", "satisfied": true, "documentId": "…",
                      "fileName": "passport.pdf", "note": "Valid until 12 Apr 2031" } ],
  "documents": [ DocumentResponse, … ]
}
```

---

## Phase 1 — Rules and service

- `DocumentValidationService` (new): `validate(userId, documentId)` and
  `check(userId, applicationId)`.
- `DocumentValidationService` needs `DocumentRepository`, `UserRepository`,
  `VisaRequirementRepository`, `DocumentStorage`, `Clock`.
- `DocumentStorage.exists(key)` — a non-throwing file check, the counterpart of
  `load`.
- `DocumentRepository.findByOwnerIdOrderByCreatedAtDesc(UUID)` for the
  application check (bounded by the applicant's own documents).
- `VisaRequirementRepository.findFirstByCountryIgnoreCase(String)`.
- `Document.updateMetadata` resets the validation result.

## Phase 2 — DTOs

- `DocumentCheckStatus`: `COMPLETE`, `NEEDS_ATTENTION`, `MISSING_DOCUMENTS`,
  `NO_REQUIREMENTS`.
- `RequiredDocumentStatus`: `type`, `satisfied`, `documentId`, `fileName`, `note`.
- `DocumentCheckResponse`: identity of the application, visa context, status,
  summary sentence, the five counts, the requirement rows and the document list.
- The per-document endpoint reuses `DocumentResponse`; no new DTO.

## Phase 3 — Endpoints

- `DocumentController`: `POST /{id}/validate`.
- `ApplicationController`: `GET /{id}/document-check`, delegating to
  `DocumentValidationService`. No business logic in either controller.

## Phase 4 — Tests

`DocumentValidationServiceTest`:

1. a clean PDF with a future expiry is `VALID`;
2. an unsupported content type is `INVALID`;
3. an oversized or empty file is `INVALID`;
4. a missing stored file is `INVALID`;
5. an expired document is `INVALID` and says so;
6. a passport without an expiry date is `NEEDS_REVIEW`;
7. another applicant's document is a `404`;
8. the check reports `NO_REQUIREMENTS` when the country has no requirement row;
9. the check marks satisfied, missing, expired and not-validated rows correctly;
10. the check reports `MISSING_DOCUMENTS` / `NEEDS_ATTENTION` / `COMPLETE` at the
    right moments, with matching counts and summary;
11. the check rejects an application the caller does not own (`404`);
12. metadata edits reset the stored result (`DocumentServiceTest`).

`DocumentStorageTest`: `exists()` for a stored and a missing key.

## Phase 5 — Frontend data layer

- `types/document.ts`: `DocumentCheckStatus`, `RequiredDocumentStatus`,
  `DocumentCheck`.
- `api/documents.ts`: `validateDocument(id)`, `getDocumentCheck(applicationId)`.
- `lib/document-options.ts`: labels and tones for the four check statuses.

## Phase 6 — `DocumentValidationPage`

- Application picker on the left, identical pattern to the other applicant pages.
- Summary card: status badge, the backend summary sentence, and four counts
  (ready, missing, invalid, unchecked).
- Visa requirements list: one row per required type with a satisfied/unsatisfied
  icon, the file that satisfies it and the reason when it does not.
- Documents list: type, name, expiry, validation status, the backend notes, and a
  `Validate` button per row; a `Re-check all documents` action validates every
  document in sequence and then reloads the check.
- Empty, loading and error states on every fetch; a link to `/documents` to upload.
- Route `/document-check` inside `ApplicantRoute`, nav entry in `AppHeader`.

## Phase 7 — Verification and documentation

- `./mvnw test` (from the repo root)
- `cd view && npm run typecheck && npm run build`
- Live check: upload a PDF as a passport with a future expiry, validate it, then
  read the application check for a UK/US application and confirm the checklist
  moves from `MISSING_DOCUMENTS` toward `COMPLETE`; upload an unsupported file and
  confirm it cannot be stored (F9 rule) and that an expired document is flagged.
- Update `sprint-breakdown.md` (F10 checkboxes; no ledger change), `class-info.md`
  (DocumentValidationService built, endpoints, and the `application_id` decision),
  `AGENTS.md` §8 (F10 merged, next is Sprint 3 / F12).
- Commit on `feature/F10-document-validation`, merge to `develop`.

## Risks

| Risk | Mitigation |
| --- | --- |
| Checklist green before anything was validated | Only `VALID` documents satisfy a requirement; unvalidated ones are listed with "Not validated yet". |
| Existence of the file not checked | `DocumentStorage.exists` is part of every validation run. |
| A stale `VALID` after an edit | Metadata edits reset the status, and "Re-check all" is one click. |
| Country name mismatch between `universities.country` and `visa_requirements.country` | Case-insensitive lookup, and an explicit `NO_REQUIREMENTS` answer instead of a false failure. |
| N+1 when the applicant has many documents | One query for the caller's documents, one for the requirement. |

## Verification record

- `./mvnw test` — **220 tests, 0 failures, 0 errors** (17 new: 10 per-document
  rules, 6 application-check cases, 1 metadata-reset case).
- `npm run typecheck` and `npm run build` — pass. `npm run lint` still cannot run
  in this environment: the `oxlint` binary dies with `Illegal instruction`, even
  for `--version`. CI runs it.
- Live API smoke test on Neon, UK application (6 required types):
  - empty checklist → `MISSING_DOCUMENTS`, 0/6, "No document uploaded yet" vs
    "Uploaded but not checked yet" after an upload;
  - validating a good PDF → `VALID`, `PDF, 69 B. Expires 12 Apr 2031.`;
  - checklist moves 0 → 1 → 5 → 6 of 6 as the remaining types are added;
  - an expired extra CV → `INVALID`, checklist becomes `NEEDS_ATTENTION` with
    `invalidDocumentCount = 1` while all 6 requirements stay satisfied;
  - editing the passport expiry resets it to `NOT_VALIDATED` with null notes;
  - no token → `401`; unknown app/document → `404`; another applicant on the
    check and on validate → `404`; admin on both → `403`.
- Frontend dev server serves `/document-check` and Vite transforms the new page
  and components without error.
- Smoke-test users, applications and stored files were deleted afterwards, so
  the shared database and storage directory are back to their previous state.
