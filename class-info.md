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
Application 1 ── * Document
Application 1 ── * Appointment
Task        1 ── * Reminder
Appointment 1 ── * Reminder
Application 1 ── 1 FinancialPlan
Application 1 ── * VisaRiskAssessment
Application 1 ── * InterviewSession
InterviewSession ◆── * InterviewMessage
ApplicantProfile 1 ── * GeneratedDocument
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
    Application "1" --> "*" Document
    Application "1" --> "*" Appointment
    Task "1" --> "*" Reminder
    Appointment "1" --> "*" Reminder
    Application "1" --> "1" FinancialPlan
    Application "1" --> "*" VisaRiskAssessment
    Application "1" --> "*" InterviewSession
    InterviewSession "1" *-- "*" InterviewMessage
    ApplicantProfile "1" --> "*" GeneratedDocument
    ReferenceSource "1" --> "*" VerificationRecord
```

0 Auth and project skeleton Everything needs a logged-in user
1 F1 Applicant Profile Management Almost every later feature reads the profile
2 F21 Reference Data Management (moved up) Universities, occupations, scholarships and hospitals need data. Start with seed data and basic admin CRUD
3 F4 Occupation Search Simplest search, sets the search/filter pattern
4 F6 Scholarship Management CRUD on top of your reference data, and F13 needs it later
5 F3 University Search and Comparison Reuses the search pattern and adds the comparison logic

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
├──────────────────────────────────────┤
│ + getId(): UUID                      │
│ + getEmail(): String                 │
│ + getPasswordHash(): String          │
│ + getRole(): Role                    │
│ + getCreatedAt(): Instant            │
└──────────────────────────────────────┘
```

The requirements table lists an `Applicant` model. Use `User` (role `APPLICANT`) plus `ApplicantProfile` instead, so there are no two overlapping identity tables.

### Sprint 1 — Profile (F1)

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
│ - shortlistedUniversities: Set<University> │
│ - shortlistedScholarships: Set<Scholarship> │
├──────────────────────────────────────┤
│ + getCompletionPercent(): int        │
│ + isComplete(): boolean              │
│ + addEducation(e: Education)         │
│ + addWorkExperience(w: WorkExperience) │
│ + addLanguageTest(t: LanguageTest)   │
│ + shortlist(u: University)           │
│ + shortlist(s: Scholarship)          │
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
```

### Sprint 1 — Reference data (F21, F3, F4, F5, F6)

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
├──────────────────────────────────────┤
│ + isEligible(p: ApplicantProfile): boolean │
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

### Sprint 2 — Application core (F7, F8, F9, F10, F17, F18)

```
┌──────────────────────────────────────┐
│ Application                          │
├──────────────────────────────────────┤
│ - applicant: ApplicantProfile        │
│ - university: University             │
│ - program: Program                   │
│ - targetIntake: String               │
│ - status: ApplicationStatus          │
│ - submittedAt: Instant               │
│ - timeline: Timeline                 │
│ - tasks: List<Task>                  │
│ - documents: List<Document>          │
│ - appointments: List<Appointment>    │
├──────────────────────────────────────┤
│ + calculateProgress(): int           │
│ + changeStatus(s: ApplicationStatus) │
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
│ - application: Application (optional)│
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
│ + addMessage(m: InterviewMessage)    │
│ + finish()                           │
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
├──────────────────────────────────────┤
│ + isDueForRefresh(): boolean         │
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
└──────────────────────────────────────┘
```

`UsageStats` (F22) is a DTO built from counts of users, applications, documents and verification records: `totalUsers`, `activeUsers`, `applicationsByStatus`, `documentsUploaded`.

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
«enum» VerificationStatus    PENDING, VERIFIED, OUTDATED
```

## 7. Controllers (endpoints are suggestions)

```
AuthController                      (done)
  POST /api/auth/register           POST /api/auth/login        GET /api/users/me

ApplicantController                 (F1, F2)
  GET/PUT /api/applicants/me
  POST/PUT/DELETE /api/applicants/me/educations[/{id}]
  POST/PUT/DELETE /api/applicants/me/work-experiences[/{id}]
  POST/PUT/DELETE /api/applicants/me/language-tests[/{id}]
  GET /api/applicants/me/readiness

UniversityController                (F3)
  GET /api/universities?country=&program=&maxTuition=
  GET /api/universities/{id}       GET /api/universities/compare?ids=
  GET/POST/DELETE /api/applicants/me/shortlist/universities[/{id}]

ScholarshipController               (F6)
  GET /api/scholarships?...        GET /api/scholarships/{id}      GET /api/scholarships/compare?ids=
  GET/POST/DELETE /api/applicants/me/shortlist/scholarships[/{id}]

CareerController                    (F4)
  GET /api/occupations?skill=&qualification=     GET /api/occupations/{id}     GET /api/occupations/compare?ids=

HealthcareController                (F5)
  GET /api/hospitals?city=&department=     GET /api/hospitals/{id}     GET /api/departments/compare?ids=

ApplicationController               (F7, F8, F16-F20)
  POST /api/applications           GET /api/applications/{id}
  POST /api/applications/{id}/timeline        GET /api/applications/{id}/timeline
  PATCH /api/tasks/{id}/status     GET /api/applications/{id}/progress
  GET /api/reminders               PATCH /api/reminders/{id}/dismiss
  CRUD /api/applications/{id}/appointments
  GET /api/applications/{id}/readiness-review
  GET/POST /api/applications/{id}/departure-plan        GET/POST /api/applications/{id}/arrival-plan

DocumentController                  (F9, F10, F11)
  POST /api/documents (multipart)  GET /api/documents      GET /api/documents/{id}/download
  PATCH /api/documents/{id}        DELETE /api/documents/{id}
  POST /api/documents/{id}/validate           GET /api/applications/{id}/document-check
  POST /api/generated-documents    GET /api/generated-documents/{id}

FinancialController                 (F12, F13)
  PUT/GET /api/applications/{id}/financial-plan
  GET /api/applications/{id}/financial-plan/assessment

VisaController                      (F14, F15)
  POST/GET /api/applications/{id}/visa-risk
  POST /api/applications/{id}/interviews       POST /api/interviews/{id}/answer       POST /api/interviews/{id}/finish

AdminController                     (F21-F24, ADMIN only)
  CRUD /api/admin/{universities|programs|scholarships|occupations|hospitals|departments|visa-requirements}
  GET /api/admin/stats
  CRUD /api/admin/sources          POST /api/admin/sources/{id}/collect
  GET/PATCH /api/admin/verifications
```

## 8. Services

```
AuthService               register(), login()
JwtService                generateToken(), validate(), extractClaims()
ApplicantService          getProfile(), updateProfile(), manage education / work / language tests
ReadinessService          calculateReadiness(profile) → ReadinessReport
UniversityService         search(), compare(), shortlist(), checkEligibility()
ScholarshipService        search(), compare(), shortlist()
OccupationService         search(), compare()
HospitalService           search(), compare()
ApplicationService        createApplication(), changeStatus(), calculateProgress()
TimelineService           generateTimeline(application)
TaskService               updateStatus(), findOverdue()
ReminderService           createReminder(), sendDueReminders()   (scheduled job)
AppointmentService        schedule(), reschedule(), cancel()
DocumentService           upload(), download(), delete(), listByApplication()
DocumentValidationService validate(document), checkAgainstRequirements(application)
FinancialService          estimate(), assessProofOfFunds()
VisaRiskService           assess(application)
ReadinessReviewService    buildReview(application)    (combines F2, F10, F13, F14, F18)
PlanningService           generateDepartureTasks(), generateArrivalTasks()
AiClientService           calls the Python AI service over REST
DocumentGenerationService generate(profile, type)     → uses AiClientService
InterviewService          start(), answer(), finish()  → uses AiClientService
ReferenceDataService      admin CRUD for reference entities
DataCollectionService     collectFromSources()         (scheduled job)
VerificationService       verify(), markOutdated()
UsageStatsService         buildStats()
```

## 9. Repositories (Spring Data JPA)

```
UserRepository               findByEmail, existsByEmail
ApplicantProfileRepository   findByUserId
EducationRepository, WorkExperienceRepository, LanguageTestRepository
UniversityRepository         search queries
ProgramRepository, ScholarshipRepository, OccupationRepository
HospitalRepository, DepartmentRepository, VisaRequirementRepository
ApplicationRepository        findByApplicantId
TimelineRepository, TaskRepository (findByApplicationId, findOverdue)
ReminderRepository           findByStatusAndRemindAtBefore
DocumentRepository           findByOwnerId, findByApplicationId
AppointmentRepository
FinancialPlanRepository, VisaRiskAssessmentRepository
GeneratedDocumentRepository, InterviewSessionRepository
ReferenceSourceRepository, VerificationRecordRepository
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
