# Passage AI — Sprint Breakdown

Four sprints plus a finished Sprint 0. Features are listed in **build order** inside each sprint. Each sprint ends with a demo-able increment.

## Overview

| Sprint | Goal | Features | Count |
|---|---|---|---|
| 0 (done) | Project setup, User entity, authentication | — | — |
| 1 (done) | Profile, reference data and search | F1, F21, F4, F3, F6, F5 | 6 |
| 2 (done) | Documents, timeline and tracking | F9, F7, F18, F8, F17, F10 | 6 |
| 3 (done) | Finance, visa risk and AI | F12, F13, F2, F14, F11, F15 | 6 |
| 4 (features done) | Planning, admin tools and release | F16, F19, F20, F23, F24, F22 | 6 |

## Migration ledger

Applied migrations live in `model/src/main/resources/db/migration/` and must never be edited.

| Version | Table(s) | Feature | Status |
|---|---|---|---|
| `V1` | `users` | Sprint 0 | applied |
| `V2` | `applicant_profiles`, `educations`, `work_experiences`, `language_tests` | F1 | applied |
| `V3` | reference data tables | F21 | applied |
| `V4` | reference data seed | F21 | applied |
| `V5` | `university_shortlist` | F3 | applied |
| `V6` | `scholarship_shortlist` | F6 | applied |
| `V7` | `documents` | F9 | applied |
| `V8` | `applications`, `timelines`, `tasks` | F7 | applied |
| `V9` | `reminders` | F8 | applied |
| `V10` | `documents` alignment (`application_id`, column widths, CHECKs) | F9 correction | applied |
| `V11` | `appointments` (and `reminders.appointment_id`) | F17 | applied |
| `V12` | `financial_plans` | F12 | applied |
| `V13` | `visa_risk_assessments`, `visa_risk_assessment_factors` | F14 | applied |
| `V14` | `generated_documents` | F11 | applied |
| `V15` | `interview_sessions`, `interview_messages` | F15 | applied |
| `V16` | `applications` travel dates (`departure_date`, `arrival_date`) | F19, F20 | in repo, auto-applies on next start |
| `V17` | `reference_sources`, `collected_updates` | F23 | in repo, auto-applies on next start |
| `V18` | `verification_records` | F24 | in repo, auto-applies on next start |
| `V19` | `users.last_login_at` | F22 | in repo, auto-applies on next start |

**Next free number is `V20`.** Check the migration folder before adding a file; if the plan and the folder disagree, the folder wins and the plan gets renumbered. See `docs/database-migrations.md` before touching the schema.

## Sprint 0 — Done

- [x] Spring Boot backend running (Maven, PostgreSQL on Neon, `.env` config)
- [x] React + TypeScript frontend skeleton (axios)
- [x] `User` entity, `Role` enum, `RegisterRequest` DTO
- [x] Authentication (register, login, JWT)
- [x] Landing page

---

## Sprint 1 — Done: profile, reference data and search

**Goal:** an applicant creates a profile and searches universities, occupations, scholarships and hospitals. An admin manages the data behind them.

| Order | ID | Feature | Actor | Model | View | Controller | Depends on |
|---|---|---|---|---|---|---|---|
| 1 | F1 | Applicant Profile Management | Applicant | ApplicantProfile, Education, WorkExperience, LanguageTest | ProfilePage | ApplicantController | User, auth |
| 2 | F21 | Reference Data Management | Admin | University, Program, Scholarship, Occupation, Hospital, Department, VisaRequirement | AdminDashboard | AdminController | auth, ADMIN role |
| 3 | F4 | Occupation Search | Applicant | Occupation | CareerPage | CareerController | F21 data |
| 4 | F3 | University Search and Comparison | Applicant | University, Program | UniversityPage | UniversityController | F21 data |
| 5 | F6 | Scholarship Management | Applicant | Scholarship, University | ScholarshipPage | ScholarshipController | F21 data, F3 |
| 6 | F5 | Hospital Department Search | Applicant | Hospital, Department | HospitalPage | HealthcareController | F21 data |

### Tasks

**F1 Applicant Profile Management** (build first, it sets the pattern for every other feature)
- [x] Flyway `V2`: `applicant_profiles`, `educations`, `work_experiences`, `language_tests`
- [x] Entities, repositories, DTOs, `ApplicantService`
- [x] Endpoints: get my profile, create/update profile, add/edit/delete education, work experience, language test
- [x] React `ProfilePage` with sections for personal, academic, professional info and a completion percentage

**F21 Reference Data Management**
- [x] Flyway `V3`: reference tables (university, program, scholarship, occupation, hospital, department, visa_requirement)
- [x] Admin-only CRUD endpoints (secured by `ADMIN` role)
- [x] Seed SQL or CSV with sample data so search features can be demoed
- [x] React `AdminDashboard` with a table and form per entity

**F4 Occupation Search**
- [x] Search and filter endpoint (keyword, skill, qualification, demand level) with pagination
- [x] `CareerPage` with search box, filters, results list, detail view
- [x] Compare two or more occupations side by side

**F3 University Search and Comparison**
- [x] Search by country, city, program, tuition range, eligibility
- [x] Shortlist endpoints (add, remove, list) using the applicant's shortlist table
- [x] Compare endpoint and `UniversityPage` comparison view
- [x] Eligibility check against the applicant's profile (GPA, language score)

**F6 Scholarship Management**
- [x] Search and filter by eligibility, funding type, deadline
- [x] Shortlist add/remove/list, comparison view
- [x] Deadline sorting, and highlight those closing soon

**F5 Hospital Department Search**
- [x] Search hospitals and departments by city, department, service
- [x] Hospital detail view with departments, and a comparison view

### Definition of done (sprint demo)
- [x] Applicant registers, logs in, completes a profile
- [x] Admin adds a university, program, scholarship, occupation and hospital through the dashboard
- [x] Applicant searches and compares each of them, and shortlists universities and scholarships
- [x] All endpoints tested in Postman; migrations apply cleanly on a fresh database

**Risk:** F3 and F6 are the largest features here. If time runs short, ship search first and comparison second.

---

## Sprint 2 — Done: documents, timeline and tracking

**Goal:** an applicant uploads documents, gets a timeline, sees reminders and progress, and books appointments. This sprint introduces `Application`, `Timeline`, `Task` and `Document`.

| Order | ID | Feature | Actor | Model | View | Controller | Depends on |
|---|---|---|---|---|---|---|---|
| 1 | F9 | Document Management | Applicant | Document | DocumentPage | DocumentController | auth |
| 2 | F7 | Timeline Generation | Applicant | Application, Timeline, Task | TimelinePage | ApplicationController | F1, F3 (chosen university/program) |
| 3 | F18 | Application Progress Tracking | Applicant | Application, Timeline, Task | ApplicationTrackingPage | ApplicationController | F7, F9 |
| 4 | F8 | Automated Reminders | System / Applicant | Reminder, Task | ReminderPage | ApplicationController | F7 |
| 5 | F17 | Appointment Management | Applicant | Appointment | AppointmentPage | ApplicationController | Application |
| 6 | F10 | Document Validation | Applicant / System | Document | DocumentValidationPage | DocumentController | F9, F21 (VisaRequirement) |

### Tasks

**F9 Document Management**
- [x] Decide file storage (local folder for dev, cloud storage later) and size/type limits
- [x] Flyway `V7`: `documents`
- [x] Upload, list, download, rename/organize by type, delete endpoints
- [x] Only the owner can access a document
- [x] React `DocumentPage` with upload and per-type listing

**F7 Timeline Generation**
- [x] Flyway `V8`: `applications`, `timelines`, `tasks`
- [x] Create an `Application` (applicant, university, program, intake)
- [x] Generate tasks from deadlines and requirements (rule-based `TimelineService`)
- [x] React `TimelinePage` with tasks ordered by due date

**F18 Application Progress Tracking**
- [x] Task status updates (to do, in progress, done)
- [x] Progress percentage and application status endpoint
- [x] React `ApplicationTrackingPage` with progress bar and task list

**F8 Automated Reminders**
- [x] Flyway `V9`: `reminders`
- [x] Scheduled job (`@Scheduled`) that finds due reminders and marks them sent
- [x] In-app reminders first, email later if time allows
- [x] React `ReminderPage` and a notification indicator in the navbar

**F17 Appointment Management**
- [x] Flyway `V11`: `appointments`, plus `reminders.appointment_id`
- [x] Create, view, update, cancel endpoints
- [x] Auto-create a reminder when an appointment is created
- [x] Reminder moved on reschedule and dismissed on complete/cancel
- [x] React `AppointmentPage` with scheduling, rescheduling and cancellation

**F10 Document Validation**
- [x] Rule-based checks: file type, size, required types present, expiry date
- [x] Compare uploaded types against the `VisaRequirement` document list
- [x] Show validation status and notes on `DocumentValidationPage`
- [x] `POST /api/documents/{id}/validate` persists the result; metadata edits reset it
- [x] No migration needed — `documents.validation_*` and `visa_requirements` already existed

### Definition of done (sprint demo)
- [x] Applicant uploads documents and sees what is missing
- [x] Creating an application generates a timeline with tasks
- [x] Completing tasks updates progress; a due task produces a reminder
- [x] Appointment can be booked and shows up with a reminder

**Verified end to end** against the running stack: creating an application
returns a timeline with tasks; moving a task to done raises the completed count
and progress percentage; a task inside the 7-day lookahead window gets an
in-app reminder from the scheduled job; an appointment creates, moves and
dismisses its reminder; the document check moves from missing to complete.

**Risk (retrospective):** this was the heaviest sprint in logic. F10 shipped last and needed no migration, so the risk never had to be exercised.

---

## Sprint 3 — Done: Finance, visa risk and AI

**Goal:** an applicant estimates costs, checks proof of funds and visa risk, gets a readiness score, generates documents with AI, and practices a mock interview. The Python AI service is built in this sprint.

| Order | ID | Feature | Actor | Model | View | Controller | Depends on |
|---|---|---|---|---|---|---|---|
| 1 | F12 | Relocation Cost Estimation | Applicant | FinancialPlan | FinancialPlanningPage | FinancialController | F3 (tuition), Application |
| 2 | F13 | Proof of Funds Assessment | Applicant | FinancialPlan, VisaRequirement | FinancialAssessmentPage | FinancialController | F12, F6, F21 |
| 3 | F2 | Readiness Assessment | Applicant | ApplicantProfile | ReadinessPage | ApplicantController | F1, F9, F13 |
| 4 | F14 | Visa Risk Assessment | Applicant | VisaRiskAssessment, VisaRequirement | VisaRiskPage | VisaController | F1, F9, F13 |
| 5 | F11 | AI Document Generation | Applicant | GeneratedDocument, ApplicantProfile | DocumentGeneratorPage | GeneratedDocumentController | F1, Python AI service |
| 6 | F15 | Mock Visa Interview | Applicant | InterviewSession | InterviewPage | InterviewController | F14, Python AI service |

### Tasks

**F12 Relocation Cost Estimation** — done. `PUT/GET /api/applications/{id}/financial-plan` returns a persisted plan or a non-persisted draft prefilled from the programme; the backend calculates the total and funding gap; the page follows `view/DESIGN.md` and handles loading, error, empty and save states.
- [x] Flyway `V12`: `financial_plans`
- [x] Cost categories: tuition, accommodation, transportation, living, insurance, visa fees, other
- [x] Endpoint to create/update a plan, with total calculated server-side
- [x] React `FinancialPlanningPage` with editable cost lines and a total

**F13 Proof of Funds Assessment** — done. `GET /api/applications/{id}/financial-plan/assessment` compares available funds and scholarships with the plan total and the destination `VisaRequirement` minimum (no migration needed); `FinancialAssessmentPage` shows the gaps, visa check and pass/fail verdict and saves funding through the F12 endpoint.
- [x] Enter available funds and scholarship amounts
- [x] Compare against the plan total and the `VisaRequirement` minimum funds
- [x] Return the funding gap and a pass/fail result

**F2 Readiness Assessment** — done. `GET /api/applicants/me/readiness` calculates a 0–100 score from profile completeness (40), required documents (25), a current language test (15) and the latest application's saved proof of funds result (20), and returns actionable missing items plus the per-block breakdown. `ReadinessPage` shows the score, breakdown tiles and checklist; no migration was needed.
- [x] `ReadinessService` computes a score from profile completeness, documents, language test, funds
- [x] Return the score plus a list of missing items
- [x] React `ReadinessPage` with score and a missing-items checklist

**F14 Visa Risk Assessment** — done. `POST /api/applications/{id}/visa-risk` runs the rules and saves a new row; `GET` returns the latest saved result or 404 before the first run. The score covers funds, documents, study gap, ties and language, with per-factor severity and recommendations; `VisaRiskPage` runs the check and shows the latest result with loading, error and empty states.
- [x] Flyway `V13`: `visa_risk_assessments`, `visa_risk_assessment_factors`
- [x] Rule-based risk factors (low funds, gaps in study, missing documents, weak ties)
- [x] Risk level (low / medium / high) with recommendations

**F11 AI Document Generation** (introduces the Python service) — done. The Python AI service exposes `POST /ai/documents/generate`, using a clear provider prompt when `AI_API_KEY` is configured and a deterministic local fallback otherwise. Spring Boot calls it only through `AiClientService` from `/api/generated-documents` (`POST`, `GET`, `GET /{id}`, `PATCH /{id}`), stores each version with the exact request snapshot, and lets the applicant edit or mark a version final. `DocumentGeneratorPage` selects a type and application, generates a draft, edits and saves it, marks it final, and browses saved versions.
- [x] Python service (FastAPI) with a document generation endpoint
- [x] Spring Boot calls it over REST with profile data; API keys stay in environment variables
- [x] Flyway `V14`: `generated_documents`; save each version
- [x] React `DocumentGeneratorPage` with type selection, preview, edit, save

**F15 Mock Visa Interview** — done. `POST /api/applications/{id}/interviews` starts a session with the AI interviewer's first question, `GET` lists the application's sessions newest first, `GET /api/interviews/{id}` returns the ordered transcript, `POST /api/interviews/{id}/answer` appends the answer and next question, and `POST /api/interviews/{id}/finish` stores the score and feedback (409 when already completed, 400 when no answer was given yet). `InterviewPage` runs the chat-style session with session history, score and feedback; the Python service exposes `/ai/interview/next` and `/ai/interview/feedback` with deterministic fallbacks when no provider key is set.
- [x] Flyway `V15`: `interview_sessions`, `interview_messages`
- [x] Python endpoints: next question and feedback on an answer
- [x] React `InterviewPage` as a chat-style session with final feedback

### Definition of done (sprint demo)
- [x] Applicant builds a cost plan, sees the funding gap and a funds verdict
- [x] Readiness score and visa risk show clear missing items and recommendations
- [x] AI generates an SOP from the profile; a mock interview runs and gives feedback

**Risk:** the AI features depend on an external API and on prompt quality. Build a simple working version first, and handle API errors and timeouts.

---

## Sprint 4 — Planning, admin tools and release

**Goal:** cover the full journey from readiness review to arrival, add admin automation, and finish the project.

| Order | ID | Feature | Actor | Model | View | Controller | Depends on |
|---|---|---|---|---|---|---|---|
| 1 | F16 | Application Readiness Review | Applicant | Application, Document, VisaRequirement | ReadinessReviewPage | ApplicationController | F2, F10, F13, F14, F18 |
| 2 | F19 | Departure Planning | Applicant | Application, Task, Document | DeparturePlanningPage | ApplicationController | F7, F9, F17 |
| 3 | F20 | Arrival Planning | Applicant | Application, Task | ArrivalPlanningPage | ApplicationController | F19 |
| 4 | F23 | Automated Information Collection | System / Admin | ReferenceSource | AdminDashboard | AdminController (DataCollectionService) | F21 |
| 5 | F24 | Information Source Verification | Admin / System | ReferenceSource, VerificationRecord | AdminDashboard | AdminController | F23 |
| 6 | F22 | Platform Usage Monitoring | Admin | User, VerificationRecord | AdminDashboard | AdminController | auth, all features |

### Tasks

**F16 Application Readiness Review** *(proposed description: review overall readiness before submission by combining profile, documents, financial and visa assessments)*
- [x] Aggregate results from F2, F10, F13, F14, F18 into one review
- [x] Final checklist with blockers vs. warnings
- [x] React `ReadinessReviewPage`
- [x] No migration needed — the review is calculated on demand

**F19 Departure Planning**
- [x] Flyway `V16`: `applications.departure_date` and `arrival_date` (plan change: the checklist needs a date)
- [x] Task templates (category `DEPARTURE`) generated for an application
- [x] Checklist for travel prep, documents to carry, accommodation, transport
- [x] Timeline regeneration and progress leave travel tasks alone
- [x] React `DeparturePlanningPage` reuses the task list component from F18

**F20 Arrival Planning**
- [x] Task templates (category `ARRIVAL`) generated for an application
- [x] Checklist for accommodation, transport, registration and essential services
- [x] React `ArrivalPlanningPage` reuses the task list component from F18

**F23 Automated Information Collection**
- [x] Flyway `V17`: `reference_sources` and `collected_updates` (plan change: pending updates need a table)
- [x] `DataCollectionService` with a scheduled job fetching JSON feeds from configured sources
- [x] Updates go to a pending state for admin review instead of overwriting live data
- [x] React `AdminSourcesPage` (own page under `/admin/sources`, not a tab of `AdminDashboard`)

**F24 Information Source Verification**
- [x] Flyway `V18`: `verification_records`
- [x] Track source URL, last retrieved date, verification status, who verified
- [x] Admin screen to mark data verified or outdated (`AdminVerificationPage`)
- [x] Daily job marks checks older than 180 days outdated

**F22 Platform Usage Monitoring**
- [x] Flyway `V19`: `users.last_login_at` (plan change: needed to count active users)
- [x] Counts: users, applications by status, documents, active users
- [x] Charts on the admin dashboard

### Release and wrap-up (reserve time for this)
- [x] Application status past `IN_PROGRESS`: `PATCH /api/applications/{id}/status` and the step buttons on the tracking page. Steps only move forward: submitted, offer received, visa applied, visa approved, completed, with rejected after submitted or visa applied. Closed applications create no new reminders
- [x] Bug fixing and end-to-end testing of the main user journey
- [x] Dockerfiles, `docker-compose.yml`, `README.md` and `docs/deployment.md`
- [ ] Deployment of backend, frontend and the Python service (follow `docs/deployment.md`)
- [ ] Final report, diagrams and demo preparation

**Cut order if time runs short:** F22, then F24, then F23. Nothing else depends on them.

---

## Dependency map

```
Auth ─► F1 Profile ─┬─► F3 University ─► F6 Scholarship
                    │        ▲
F21 Reference Data ─┴────────┴─► F4, F5
                    └─► F10 (VisaRequirement), F13, F14

F9 Documents ─► F10 Validation ─► F16 Review
F7 Timeline ─► F8 Reminders, F18 Tracking ─► F19 Departure ─► F20 Arrival
F12 Cost ─► F13 Funds ─► F2 Readiness, F14 Visa Risk ─► F15 Mock Interview
F23 Collection ─► F24 Verification
```

## Working agreements

- **One feature at a time, as a vertical slice:** migration → entity → repository → service → controller → React page → test.
- **Branches:** `main` (stable), `develop` (integration), `feature/F<ID>-<name>` per feature. Merge a feature only when it meets the definition of done.
- **Migrations:** one new Flyway file per change. Never edit an applied migration.
- **Each sprint:** planning (pick stories, write acceptance criteria), a short daily check, a demo at the end, and a retrospective (what to keep, change, stop).
- **Definition of done for any feature:** works end to end from the UI, tested, validation and error handling in place, merged to `develop`, demo-able.
