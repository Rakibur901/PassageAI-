PassageAI/
├── AGENTS.md
├── sprint-breakdown.md
├── class-info.md
├── backend/
│ └── src/main/java/com/PassageAI/backend/
│ ├── config/ CORS, security configuration
│ ├── controller/ REST endpoints only
│ ├── service/ business logic
│ ├── repository/ Spring Data JPA interfaces
│ ├── entity/ the Model: JPA entities and enums
│ ├── dto/ request/response records
│ ├── security/ JwtService, JwtAuthFilter
│ └── exception/ global error handling
│ └── src/main/resources/db/migration/ Flyway: V1**..., V2**...
├── view/
│ └── src/
│ ├── api/ axios client + one file per backend area
│ ├── context/ AuthContext
│ ├── components/ reusable UI
│ ├── pages/ one page per feature (ProfilePage, UniversityPage, ...)
│ ├── routes/ ProtectedRoute, route table
│ └── types/ TypeScript types mirroring backend DTOs
└── ai-service/
├── app/ FastAPI app, routers, schemas, services
└── requirements.txt
