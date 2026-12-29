# Passage AI — Class Info (text class diagram)

Proposed design for every class in the system. Attributes are a starting point: refine them as each sprint begins. Sprint tags show when a class is built.

## 1. Notation

```
-  private        +  public        #  protected
A 1 ──── 1 B      one-to-one
A 1 ──── * B      one-to-many
A * ──── * B      many-to-many (join table)
A ◆───── B        composition (B cannot exist without A)
A ◇───── B        aggregation (B exists independently)
A ◁───── B        inheritance (B extends A)
«enum»            enumeration
«abstract»        abstract class
```

## 2. Architecture and package layout

```
View (React + TypeScript)  →  Controller  →  Service  →  Repository  →  Model (Entity)  →  PostgreSQL
                                   ▲
                       DTOs cross the controller boundary
                       (entities are never returned directly)

Service ──REST──► Python AI service (FastAPI): document generation, mock interview

com.PassageAI.backend
├── config/        CORS, security config
├── controller/
├── service/
├── repository/
├── entity/        model classes and enums
├── dto/           request and response objects
├── security/      JwtService, JwtAuthFilter
└── exception/     global error handler
```

## 3. Relationship overview

```
User 1 ── 1 ApplicantProfile
ApplicantProfile ◆── * Education
ApplicantProfile ◆── * WorkExperience
ApplicantProfile ◆── * LanguageTest
ApplicantProfile * ── * University        (shortlist)
ApplicantProfile * ── * Scholarship       (shortlist)

University ◇── * Program
University 1 ── * Scholarship             (optional link)
Hospital   ◇── * Department

ApplicantProfile 1 ── * Application
University 1 ── * Application
Program    1 ── * Application
Application 1 ── 1 Timeline
Timeline    ◆── * Task
Application ◆── * Task
Application 1 ── * Document        (per owner; documents.application_id is unused)
Application 1 ── * Appointment     (F17)
Task        1 ── * Reminder
Appointment 1 ── * Reminder
Application 1 ── 1 FinancialPlan
Application 1 ── * VisaRiskAssessment
Application 1 ── * InterviewSession
InterviewSession ◆── * InterviewMessage
ApplicantProfile 1 ── * GeneratedDocument
ReferenceSource 1 ── * CollectedUpdate      (F23)
ReferenceSource 1 ── * VerificationRecord
VisaRequirement: reference data used by F10, F13, F14, F16
```

### Mermaid version (renders on GitHub and in VS Code with a Mermaid preview extension)

```mermaid
classDiagram
    User "1" --> "1" ApplicantProfile
    ApplicantProfile "1" *-- "*" Education
    ApplicantProfile "1" *-- "*" WorkExperience
    ApplicantProfile "1" *-- "*" LanguageTest
    ApplicantProfile "*" --> "*" University : shortlists
    ApplicantProfile "*" --> "*" Scholarship : shortlists
    University "1" o-- "*" Program
    University "1" --> "*" Scholarship
    Hospital "1" o-- "*" Department
    ApplicantProfile "1" --> "*" Application
    University "1" --> "*" Application
    Program "1" --> "*" Application
    Application "1" --> "1" Timeline
    Timeline "1" *-- "*" Task
    Application "1" *-- "*" Task
    Application "1" --> "*" Document : per owner, column unused
    Application "1" --> "*" Appointment : F17
    Task "1" --> "*" Reminder
    Appointment "1" --> "*" Reminder
    Application "1" --> "1" FinancialPlan
    Application "1" --> "*" VisaRiskAssessment
    Application "1" --> "*" InterviewSession
    InterviewSession "1" *-- "*" InterviewMessage
    ApplicantProfile "1" --> "*" GeneratedDocument
    ReferenceSource "1" --> "*" CollectedUpdate
    ReferenceSource "1" --> "*" VerificationRecord
```

### Build order (Sprint 0 → Sprint 1)

`sprint-breakdown.md` is the source of truth for order and status; this is the short version.

| # | ID | Feature | Why this order |
|---|---|---|---|
| 0 | — | Auth and project skeleton | Everything needs a logged-in user |
| 1 | F1 | Applicant Profile Management | Almost every later feature reads the profile |
| 2 | F21 | Reference Data Management (moved up) | Universities, occupations, scholarships and hospitals need data. Start with seed data and basic admin CRUD |
| 3 | F4 | Occupation Search | Simplest search, sets the search/filter pattern |
| 4 | F3 | University Search and Comparison | Reuses the search pattern and adds comparison and eligibility |
| 5 | F6 | Scholarship Management | CRUD on the reference data; F13 needs scholarship amounts later |
| 6 | F5 | Hospital Department Search | Last of the reference-data search features |

## 4. Common base

```
┌──────────────────────────────────────┐
│ «abstract» BaseEntity                │
├──────────────────────────────────────┤
│ - id: UUID                           │
│ - createdAt: Instant                 │
│ - updatedAt: Instant                 │
├──────────────────────────────────────┤
│ + getId(): UUID                      │
│ + getCreatedAt(): Instant            │
│ + getUpdatedAt(): Instant            │
└──────────────────────────────────────┘
```

All entities below extend `BaseEntity` unless noted. `User` was written before this base class existed. Keep it as is, or move it onto `BaseEntity` later.

## 5. Model classes

### Sprint 0 — Identity (done)

```
┌──────────────────────────────────────┐
│ User                                 │
├──────────────────────────────────────┤
│ - id: UUID                           │
│ - email: String            (unique)  │
│ - passwordHash: String               │
│ - role: Role                         │
│ - createdAt: Instant                 │
│ - lastLoginAt: Instant               │
├──────────────────────────────────────┤
│ + recordLogin(at)                    │
│ + getId(): UUID                      │
│ + getEmail(): String                 │
│ + getPasswordHash(): String          │
│ + getRole(): Role                    │
│ + getCreatedAt(): Instant            │
└──────────────────────────────────────┘
```

The requirements table lists an `Applicant` model. Use `User` (role `APPLICANT`) plus `ApplicantProfile` instead, so there are no two overlapping identity tables.

### Sprint 1 — Profile (F1) — done

```
┌──────────────────────────────────────┐
│ ApplicantProfile                     │
├──────────────────────────────────────┤
│ - user: User                (1:1)    │
│ - fullName: String                   │
│ - dateOfBirth: LocalDate             │
│ - nationality: String                │
│ - countryOfResidence: String         │
│ - phone: String                      │
│ - targetCountry: String              │
│ - targetDegreeLevel: DegreeLevel     │
│ - targetField: String                │
│ - intendedIntake: String             │
│ - yearlyBudget: BigDecimal           │
│ - budgetCurrency: String             │
│ - educations: List<Education>        │
│ - workExperiences: List<WorkExperience> │
│ - languageTests: List<LanguageTest>  │
├──────────────────────────────────────┤
│ + getCompletionPercent(): int        │
│ + isComplete(): boolean              │
│ + addEducation(e: Education)         │
│ + removeEducation(e: Education)      │
│ + addWorkExperience(w: WorkExperience) │
│ + removeWorkExperience(w: WorkExperience) │
│ + addLanguageTest(t: LanguageTest)   │
│ + removeLanguageTest(t: LanguageTest) │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Education                            │
├──────────────────────────────────────┤
│ - profile: ApplicantProfile          │
│ - institution: String                │
│ - degreeLevel: DegreeLevel           │
│ - fieldOfStudy: String               │
│ - country: String                    │
│ - startDate: LocalDate               │
│ - endDate: LocalDate                 │
│ - gpa: BigDecimal                    │
│ - gradingScale: BigDecimal           │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ WorkExperience                       │
├──────────────────────────────────────┤
│ - profile: ApplicantProfile          │
│ - employer: String                   │
│ - jobTitle: String                   │
│ - startDate: LocalDate               │
│ - endDate: LocalDate       (nullable)│
│ - current: boolean                   │
│ - description: String                │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ LanguageTest                         │
├──────────────────────────────────────┤
│ - profile: ApplicantProfile          │
│ - testType: LanguageTestType         │
│ - overallScore: BigDecimal           │
│ - testDate: LocalDate                │
│ - expiryDate: LocalDate              │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ ShortlistedUniversity                │
├──────────────────────────────────────┤
│ - profile: ApplicantProfile          │
│ - university: University             │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ ShortlistedScholarship               │
├──────────────────────────────────────┤
│ - profile: ApplicantProfile          │
│ - scholarship: Scholarship           │
└──────────────────────────────────────┘
```

Shortlists are **not** fields on `ApplicantProfile` (an earlier draft had `Set<University>` there). They are two separate join entities, `ShortlistedUniversity` and `ShortlistedScholarship`, each holding a `(profile, university|scholarship)` pair with a unique constraint, managed by `ShortlistService` and `ScholarshipShortlistService`. The tables are `university_shortlist` and `scholarship_shortlist` (singular "shortlist"; renaming them would need a new migration and is not scheduled).

### Sprint 1 — Reference data (F21, F3, F4, F5, F6) — done

```
┌──────────────────────────────────────┐
│ University                           │
├──────────────────────────────────────┤
│ - name: String                       │
│ - country: String                    │
│ - city: String                       │
│ - website: String                    │
│ - ranking: Integer                   │
│ - description: String                │
│ - active: boolean                    │
│ - programs: List<Program>            │
│ - scholarships: List<Scholarship>    │
├──────────────────────────────────────┤
│ + addProgram(p: Program)             │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Program                              │
├──────────────────────────────────────┤
│ - university: University             │
│ - name: String                       │
│ - degreeLevel: DegreeLevel           │
│ - field: String                      │
│ - durationMonths: int                │
│ - tuitionPerYear: BigDecimal         │
│ - currency: String                   │
│ - minGpa: BigDecimal                 │
│ - minLanguageScore: BigDecimal       │
│ - intake: String                     │
│ - applicationDeadline: LocalDate     │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Scholarship                          │
├──────────────────────────────────────┤
│ - name: String                       │
│ - provider: String                   │
│ - country: String                    │
│ - university: University   (optional)│
│ - fundingType: FundingType           │
│ - amount: BigDecimal                 │
│ - currency: String                   │
│ - degreeLevel: DegreeLevel           │
│ - eligibility: String                │
│ - deadline: LocalDate                │
│ - link: String                       │
├──────────────────────────────────────┤
│ + isOpen(): boolean                  │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Occupation                           │
├──────────────────────────────────────┤
│ - title: String                      │
│ - code: String                       │
│ - description: String                │
│ - requiredSkills: List<String>       │
│ - minQualification: DegreeLevel      │
│ - demandLevel: DemandLevel           │
│ - averageSalary: BigDecimal          │
│ - currency: String                   │
│ - country: String                    │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Hospital                             │
├──────────────────────────────────────┤
│ - name: String                       │
│ - country: String                    │
│ - city: String                       │
│ - address: String                    │
│ - website: String                    │
│ - departments: List<Department>      │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Department                           │
├──────────────────────────────────────┤
│ - hospital: Hospital                 │
│ - name: String                       │
│ - description: String                │
│ - services: String                   │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ VisaRequirement                      │
├──────────────────────────────────────┤
│ - country: String                    │
│ - visaType: String                   │
│ - minFundsPerYear: BigDecimal        │
│ - currency: String                   │
│ - requiredDocuments: Set<DocumentType> │
│ - processingTimeDays: int            │
│ - interviewRequired: boolean         │
│ - notes: String                      │
└──────────────────────────────────────┘
```

Eligibility is **not** a method on `Program`. `EligibilityEvaluator` compares an `ApplicantProfile` (latest education GPA, best language score) with a `Program`'s `minGpa` / `minLanguageScore` and is used by `UniversityService` and the comparison endpoint.

### Sprint 2 — Application core (F7, F8, F9, F10, F17, F18) — done

```
┌──────────────────────────────────────┐
│ Application                          │
├──────────────────────────────────────┤
│ - profile: ApplicantProfile          │
│ - university: University             │
│ - program: Program                   │
│ - targetIntake: String               │
│ - status: ApplicationStatus          │
│ - submittedAt: Instant               │
│ - departureDate: LocalDate           │
│ - arrivalDate: LocalDate             │
│ - timeline: Timeline                 │
│ - tasks: List<Task>                  │
├──────────────────────────────────────┤
│ + calculateProgress(): int           │
│ + changeStatus(s: ApplicationStatus) │
│ + getNextDueTask(): Optional<Task>   │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Timeline                             │
├──────────────────────────────────────┤
│ - application: Application           │
│ - startDate: LocalDate               │
│ - targetDate: LocalDate              │
│ - generatedAt: Instant               │
│ - tasks: List<Task>                  │
├──────────────────────────────────────┤
│ + getNextDueTask(): Task             │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Task                                 │
├──────────────────────────────────────┤
│ - application: Application           │
│ - timeline: Timeline       (optional)│
│ - category: TaskCategory             │
│ - title: String                      │
│ - description: String               │
│ - dueDate: LocalDate                 │
│ - priority: Priority                 │
│ - status: TaskStatus                 │
│ - completedAt: Instant               │
├──────────────────────────────────────┤
│ + markDone()                         │
│ + isOverdue(): boolean               │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Reminder                             │
├──────────────────────────────────────┤
│ - user: User                         │
│ - task: Task               (optional)│
│ - appointment: Appointment (optional)│
│ - message: String                    │
│ - remindAt: Instant                  │
│ - channel: ReminderChannel           │
│ - status: ReminderStatus             │
│ - sentAt: Instant                    │
├──────────────────────────────────────┤
│ + markSent()                         │
│ + dismiss()                          │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Document                             │
├──────────────────────────────────────┤
│ - owner: User                        │
│ - type: DocumentType                 │
│ - fileName: String                   │
│ - contentType: String                │
│ - sizeBytes: long                    │
│ - storagePath: String                │
│ - expiryDate: LocalDate              │
│ - validationStatus: ValidationStatus │
│ - validationNotes: String            │
├──────────────────────────────────────┤
│ + isExpired(): boolean               │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ Appointment                          │
├──────────────────────────────────────┤
│ - application: Application           │
│ - type: AppointmentType              │
│ - title: String                      │
│ - location: String                   │
│ - scheduledAt: Instant               │
│ - status: AppointmentStatus          │
│ - notes: String                      │
├──────────────────────────────────────┤
│ + reschedule(newTime: Instant)       │
│ + cancel()                           │
└──────────────────────────────────────┘
```

`Document` has an `application_id UUID` column on the table (added by `V10__align_documents_with_v7.sql` to match the committed V7) that is **still not mapped** on the entity. F10 deliberately left it unused: documents are stored per owner, and the check answers "does this applicant have every required document", so mapping the column would force an upload contract change the sprint plan does not ask for. If the team later wants documents tied to one application, that is a new feature: map the field and add the foreign key in a migration.

### Sprint 3 — Finance, visa and AI (F2, F11, F12, F13, F14, F15)

```
┌──────────────────────────────────────┐
│ FinancialPlan                        │
├──────────────────────────────────────┤
│ - application: Application           │
│ - currency: String                   │
│ - durationYears: int                 │
│ - tuitionPerYear: BigDecimal         │
│ - accommodation: BigDecimal          │
│ - transportation: BigDecimal         │
│ - livingCost: BigDecimal             │
│ - insurance: BigDecimal              │
│ - visaFees: BigDecimal               │
│ - otherCosts: BigDecimal             │
│ - availableFunds: BigDecimal         │
│ - scholarshipAmount: BigDecimal      │
├──────────────────────────────────────┤
│ + calculateTotal(): BigDecimal       │
│ + calculateFundingGap(): BigDecimal  │
│ + meetsProofOfFunds(v: VisaRequirement): boolean │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ VisaRiskAssessment                   │
├──────────────────────────────────────┤
│ - application: Application           │
│ - riskScore: int            (0-100)  │
│ - riskLevel: RiskLevel               │
│ - riskFactors: List<RiskFactor>      │
│ - recommendations: String            │
│ - assessedAt: Instant                │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ RiskFactor          (embedded value) │
├──────────────────────────────────────┤
│ - category: String                   │
│ - description: String                │
│ - severity: RiskLevel                │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ GeneratedDocument                    │
├──────────────────────────────────────┤
│ - profile: ApplicantProfile          │
│ - application: Application (optional)│
│ - docType: GeneratedDocType          │
│ - inputs: String            (JSON)   │
│ - content: String                    │
│ - version: int                       │
│ - status: GenerationStatus           │
│ - generatedAt: Instant               │
├──────────────────────────────────────┤
│ + updateContent(content, status)     │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ InterviewSession                     │
├──────────────────────────────────────┤
│ - application: Application           │
│ - status: InterviewStatus            │
│ - startedAt: Instant                 │
│ - endedAt: Instant                   │
│ - overallScore: int                  │
│ - feedback: String                   │
│ - messages: List<InterviewMessage>   │
├──────────────────────────────────────┤
│ + addMessage(speaker, content)       │
│ + finish(score, feedback, endedAt)   │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ InterviewMessage                     │
├──────────────────────────────────────┤
│ - session: InterviewSession          │
│ - sequence: int                      │
│ - speaker: Speaker                   │
│ - content: String                    │
│ - feedback: String                   │
└──────────────────────────────────────┘
```

`ReadinessReport` (F2) is a DTO, not an entity: `score: int`, `missingItems: List<String>`, `breakdown: Map<String,int>`. The score is calculated on demand by `ReadinessService`. Persist it only if you want history.

### Sprint 4 — Admin and data reliability (F22, F23, F24)

```
┌──────────────────────────────────────┐
│ ReferenceSource                      │
├──────────────────────────────────────┤
│ - name: String                       │
│ - url: String                        │
│ - dataType: ReferenceDataType        │
│ - refreshIntervalDays: int           │
│ - lastRetrievedAt: Instant           │
│ - status: SourceStatus               │
│ - lastError: String                  │
├──────────────────────────────────────┤
│ + isDueForRefresh(now): boolean      │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ CollectedUpdate                      │
├──────────────────────────────────────┤
│ - source: ReferenceSource            │
│ - recordKey: String                  │
│ - label: String                      │
│ - payload: String (JSON)             │
│ - status: CollectedUpdateStatus      │
│ - targetId: UUID                     │
│ - reviewedBy: User                   │
│ - reviewedAt: Instant                │
├──────────────────────────────────────┤
│ + approve(targetId, reviewer, at)    │
│ + reject(reviewer, at)               │
└──────────────────────────────────────┘

┌──────────────────────────────────────┐
│ VerificationRecord                   │
├──────────────────────────────────────┤
│ - source: ReferenceSource            │
│ - verifiedBy: User     (null = system)│
│ - targetType: ReferenceDataType      │
│ - targetId: UUID                     │
│ - status: VerificationStatus         │
│ - verifiedAt: Instant                │
│ - notes: String                      │
├──────────────────────────────────────┤
│ + check(status, admin, at, notes)    │
│ + expire(notes)                      │
└──────────────────────────────────────┘
```

`UsageStatsResponse` (F22) is a DTO built from counts of users, applications, documents and verification records: `totalUsers`, `activeUsers`, `activeWindowDays`, `totalApplications`, `applicationsByStatus`, `documentsUploaded`, `referenceRecordsByVerification`.

## 6. Enumerations

```
«enum» Role                  APPLICANT, ADMIN
«enum» DegreeLevel           HIGH_SCHOOL, DIPLOMA, BACHELOR, MASTER, PHD
«enum» LanguageTestType      IELTS, TOEFL, PTE, DUOLINGO, OTHER
«enum» FundingType           FULL, PARTIAL, STIPEND
«enum» DemandLevel           LOW, MEDIUM, HIGH
«enum» ApplicationStatus     DRAFT, IN_PROGRESS, SUBMITTED, OFFER_RECEIVED,
                             VISA_APPLIED, VISA_APPROVED, COMPLETED, REJECTED
«enum» TaskCategory          APPLICATION, DOCUMENT, FINANCIAL, VISA, DEPARTURE, ARRIVAL, OTHER
«enum» TaskStatus            TODO, IN_PROGRESS, DONE, OVERDUE
«enum» Priority              LOW, MEDIUM, HIGH
«enum» ReminderChannel       IN_APP, EMAIL
«enum» ReminderStatus        PENDING, SENT, DISMISSED
«enum» DocumentType          PASSPORT, TRANSCRIPT, CV, SOP, RECOMMENDATION_LETTER,
                             BANK_STATEMENT, LANGUAGE_CERTIFICATE, VISA_FORM, PHOTO, OTHER
«enum» ValidationStatus      NOT_VALIDATED, VALID, INVALID, NEEDS_REVIEW
«enum» AppointmentType       EMBASSY, BIOMETRICS, LANGUAGE_TEST, MEDICAL, UNIVERSITY_INTERVIEW, OTHER
«enum» AppointmentStatus     SCHEDULED, COMPLETED, CANCELLED
«enum» RiskLevel             LOW, MEDIUM, HIGH
«enum» GeneratedDocType      SOP, COVER_LETTER, MOTIVATION_LETTER, OTHER
«enum» GenerationStatus      DRAFT, FINAL
«enum» InterviewStatus       IN_PROGRESS, COMPLETED
«enum» Speaker               INTERVIEWER, APPLICANT
«enum» ReferenceDataType     UNIVERSITY, SCHOLARSHIP, OCCUPATION, HOSPITAL, VISA_REQUIREMENT
«enum» SourceStatus          ACTIVE, PAUSED, FAILED
«enum» CollectedUpdateStatus PENDING, APPROVED, REJECTED
«enum» VerificationStatus    PENDING, VERIFIED, OUTDATED
```

## 7. Controllers (endpoints are suggestions)

### Built (matches the code)

```
AuthController                     /api/auth
  POST /register    POST /login

UserController                     /api/users
  GET /me

HealthController                   /api
  GET /health

ApplicantController                /api/applicants            (F1, F2)
  GET /me    PUT /me
  GET /me/readiness                 (F2)
  POST /me/educations               PUT/DELETE /me/educations/{educationId}
  POST /me/work-experiences         PUT/DELETE /me/work-experiences/{workExperienceId}
  POST /me/language-tests           PUT/DELETE /me/language-tests/{languageTestId}

UniversityController               /api/universities          (F3)
  GET ?country=&program=&maxTuition=   GET /filters   GET /{id}   GET /compare?ids=

ShortlistController                /api/applicants/me/shortlist/universities   (F3)
  GET    POST /{universityId}    DELETE /{universityId}

ScholarshipController              /api/scholarships          (F6)
  GET ?...   GET /filters   GET /{id}   GET /compare?ids=

ScholarshipShortlistController     /api/applicants/me/shortlist/scholarships   (F6)
  GET    POST /{scholarshipId}    DELETE /{scholarshipId}

CareerController                   /api/occupations           (F4)
  GET ?skill=&qualification=   GET /filters   GET /{id}   GET /compare?ids=

HealthcareController               /api/hospitals             (F5)
  GET ?city=&department=   GET /filters   GET /hospitals/{id}   GET /departments/compare?ids=

AdminController                    /api/admin                 (F21, F22, ADMIN only)
  GET /stats    GET /usage (F22)
  CRUD /universities|programs|scholarships|occupations|hospitals|departments|visa-requirements

DataSourceController               /api/admin                 (F23, F24, ADMIN only)
  GET, POST /sources    PUT, DELETE /sources/{id}    POST /sources/{id}/collect
  GET /collected-updates    PATCH /collected-updates/{id}
  GET /verifications?type=  PATCH /verifications/{type}/{targetId}   (F24)

ApplicationController              /api/applications          (F7, F10, F18)
  GET    POST
  GET /{id}   GET /{id}/progress
  PATCH /{id}/status                 (F18, forward only, 409 otherwise)
  POST /{id}/timeline    GET /{id}/timeline
  GET /{id}/document-check           (F10)
  GET /{id}/readiness-review         (F16)
  GET, POST /{id}/departure-plan     (F19)
  GET, POST /{id}/arrival-plan       (F20)

TaskController                     /api/tasks                 (F18)
  PATCH /{id}/status

ReminderController                 /api/reminders             (F8)
  GET    PATCH /{id}/dismiss

AppointmentController              /api/applications/{id}/appointments   (F17)
  GET    POST
  GET    PATCH /api/appointments/{id}    PATCH /api/appointments/{id}/status

DocumentController                 /api/documents             (F9, F10)
  POST (multipart)   GET   GET /{id}/download   PATCH /{id}   DELETE /{id}
  POST /{id}/validate                (F10)

FinancialController                /api/applications/{id}/financial-plan   (F12, F13)
  GET    PUT
  GET /assessment                    (F13)

VisaController                     /api/applications/{id}/visa-risk        (F14)
  POST (runs and saves)    GET (latest saved)

GeneratedDocumentController        /api/generated-documents                (F11)
  POST    GET    GET /{id}    PATCH /{id}

InterviewController                /api/applications/{id}/interviews       (F15)
  POST (start session)    GET (list sessions)
  GET /api/interviews/{id}    POST /api/interviews/{id}/answer
  POST /api/interviews/{id}/finish
```

## 8. Services

### Built

```
AuthService               register(), login()
JwtService                generateToken(), validate(), extractClaims()   (security/)
UserService               current user lookup
HealthService             health check
ApplicantService          getProfile(), updateProfile(), education / work / language test CRUD
UniversityService         search(), compare()
ScholarshipService        search(), compare()
ShortlistService          list(), add(), remove() for the university shortlist
ScholarshipShortlistService  list(), add(), remove() for the scholarship shortlist
OccupationService         search(), compare()
HospitalService           search(), compare()
EligibilityEvaluator      profile vs. a program's minGpa / minLanguageScore
ApplicationService        createApplication(), list(), get(), progress, updateStatus(), timeline
TimelineService           generateTimeline(application)
TaskService               updateStatus(), findOverdue()
ReminderService           createDueReminders(), sendDueReminders()   (scheduled jobs)
AppointmentService        schedule(), update(), changeStatus()        (F17)
DocumentService           upload(), download(), list(), update(), delete()
DocumentValidationService validate(documentId), check(applicationId)  (F10)
DocumentStorage           local disk storage outside the web root
AdminReferenceService     admin CRUD for reference entities
FinancialService          getPlan(), savePlan() (F12), assessProofOfFunds() (F13)
ReadinessService          calculateReadiness(userId) → ReadinessReport          (F2)
VisaRiskService           assess(userId, applicationId), latest(...), findLatest(...)  (F14)
PlanningService           departurePlan(), saveDeparturePlan() (F19), arrivalPlan(), saveArrivalPlan() (F20)
DataCollectionService     source CRUD, collect(), collectDueSources() (scheduled), listPendingUpdates(), review()  (F23)
UsageStatsService         buildStats()                                                 (F22)
VerificationService       list(), check(), recordApproval(), expireOldChecks() (scheduled)  (F24)
SourceFetcher             fetch(url) with size, time and private-address limits  (F23)
ReferenceCatalog          maps a collected record to the admin request of its data type  (F23)
ReadinessReviewService    buildReview(userId, applicationId)   combines F2/F10/F13/F14/F18  (F16)
AiClientService           generateDocument(), nextQuestion(), interviewFeedback() (F11, F15)
DocumentGenerationService generate(userId, request), list(...), get(...), update(...) (F11)
InterviewService          start(), answer(), finish(), get(), list() → uses AiClientService  (F15)
```

## 9. Repositories (Spring Data JPA)

```
UserRepository               findByEmail, existsByEmail
ApplicantProfileRepository   findByUserId
EducationRepository, WorkExperienceRepository, LanguageTestRepository
UniversityRepository         search queries
ProgramRepository, ScholarshipRepository, OccupationRepository
HospitalRepository, DepartmentRepository, VisaRequirementRepository
ShortlistedUniversityRepository, ShortlistedScholarshipRepository   (shortlists)
ApplicationRepository        findByProfileId, findByIdAndProfileId
TimelineRepository, TaskRepository (findByApplicationId, findByIdAndApplicationProfileUserId, findUnfinishedDueBy)
ReminderRepository           findByUserIdAndStatus(Not), findByIdAndUserId, findByStatusAndRemindAtLessThanEqual, existsByTaskIdAndRemindAt, findFirstByAppointmentIdOrderByCreatedAtDesc
DocumentRepository           findByOwnerId, findByOwnerIdAndType, findByIdAndOwnerId
AppointmentRepository        findByApplicationId, findByIdAndApplicationProfileUserId
FinancialPlanRepository      findByApplicationId
VisaRiskAssessmentRepository findFirstByApplicationIdOrderByAssessedAtDesc   (F14)
GeneratedDocumentRepository findByProfileId, findByProfileIdAndDocType,
                            findByProfileIdAndApplicationId,
                            findByProfileIdAndDocTypeAndApplicationId,
                            findByIdAndProfileId,
                            findFirstByProfileIdAndDocTypeOrderByVersionDesc   (F11)
InterviewSessionRepository findByIdAndApplicationProfileUserId, findByApplicationIdAndApplicationProfileUserIdOrderByStartedAtDesc   (F15)
ReferenceSourceRepository, CollectedUpdateRepository   (F23)
VerificationRecordRepository findByTargetTypeAndTargetId, findByTargetTypeAndTargetIdIn   (F24)
```

## 10. Python AI service (FastAPI)

```
POST /ai/documents/generate     in:  profile data, document type, extra notes
                                out: generated text
POST /ai/interview/next         in:  conversation so far, visa context
                                out: next question
POST /ai/interview/feedback     in:  full conversation
                                out: score and written feedback
```

Spring Boot calls these through `AiClientService`. The API key lives only in the Python service's environment variables.

## 11. Notes

- **Soft vs hard delete:** use hard deletes with `ON DELETE CASCADE` on child tables to keep things simple.
- **Ownership checks:** every applicant endpoint must verify the record belongs to the logged-in user. Admin endpoints require the `ADMIN` role.
- **DTOs:** never return entities directly. Use request/response DTOs with validation annotations, like `RegisterRequest`.
- **Schema changes:** add each sprint's tables in new Flyway migrations. Never edit one that has already been applied.
