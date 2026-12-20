PassageAI/
├── AGENTS.md
├── sprint-breakdown.md
├── class-info.md
├── pom.xml                               Maven parent (builds model + controller)
├── model/
│ └── src/main/java/com/PassageAI/backend/
│   ├── entity/                           the Model: JPA entities and enums
│   └── repository/                       Spring Data JPA interfaces
│ └── src/main/resources/db/migration/    Flyway: V1__..., V2__...
│ └── src/test/java/com/PassageAI/backend/entity/
├── controller/                           Spring Boot app (depends on model)
│ ├── .env / .env.example
│ └── src/main/java/com/PassageAI/backend/
│   ├── config/                           CORS, security configuration
│   ├── controller/                       REST endpoints only
│   ├── service/                          business logic
│   ├── dto/                              request/response records
│   ├── security/                         JwtService, JwtAuthFilter
│   └── exception/                        global error handling
│ └── src/main/resources/application.properties
│ └── src/test/java/com/PassageAI/backend/{service,dto}/
├── view/
│ └── src/
│   ├── api/                              axios client + one file per backend area
│   ├── context/                          AuthContext
│   ├── components/                       reusable UI
│   ├── pages/                            one page per feature (ProfilePage, UniversityPage, ...)
│   ├── routes/                           ProtectedRoute, route table
│   └── types/                            TypeScript types mirroring backend DTOs
└── ai-service/
  ├── app/                                FastAPI app, routers, schemas, services
  └── requirements.txt
