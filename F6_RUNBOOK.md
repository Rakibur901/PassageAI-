# F6 Scholarship Management — Run Guide

## What was built

| Layer | Files Added |
|-------|------------|
| **DB Migration** | `backend/src/main/resources/db/migration/V1__init_core_and_scholarships.sql` |
| **JPA Models** | `Country`, `Scholarship`, `SavedScholarship`, `User` |
| **Repositories** | `CountryRepository`, `ScholarshipRepository`, `SavedScholarshipRepository`, `UserRepository` |
| **Service** | `ScholarshipService` (list, filter, compare, save/unsave) |
| **Controller** | `ScholarshipController` (REST endpoints) |
| **DTOs** | `ScholarshipResponse`, `PagedResponse` |
| **Exception** | `NotFoundException` |
| **Security** | Updated `SecurityConfig` (public GET, authenticated save) |
| **Frontend** | `ScholarshipsPage`, `ScholarshipCard`, `ScholarshipDetailModal`, `ScholarshipFilters`, `ScholarshipComparePage` |
| **Types** | `src/types/scholarship.ts` |
| **Service** | `src/services/scholarshipService.ts` |

---

## Step 1 — Set up the database (Neon)

1. Create a `.env` file in `backend/` by copying `.env.example`:
   ```
   DATABASE_URL=jdbc:postgresql://<your-neon-host>/<db>?sslmode=require
   DATABASE_USERNAME=<neon-username>
   DATABASE_PASSWORD=<neon-password>
   CORS_ALLOWED_ORIGINS=http://localhost:5173
   ```
2. Flyway will automatically run `V1__init_core_and_scholarships.sql` on first startup — this creates all tables and seeds 20 sample scholarships.

---

## Step 2 — Run the backend

```bash
cd backend
./mvnw spring-boot:run
```

The API starts on **http://localhost:8080**.

Verify with:
```
GET http://localhost:8080/api/v1/health      → {"status":"ok"}
GET http://localhost:8080/api/v1/scholarships → paginated list (no auth needed)
```

---

## Step 3 — Run the frontend

```bash
cd frontend
npm install          # first time only
npm run dev
```

Frontend runs on **http://localhost:5173**.

Click **"Scholarship discovery"** card on the home page to open F6.

---

## API Endpoints

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `GET` | `/api/v1/scholarships` | None | List/search/filter scholarships |
| `GET` | `/api/v1/scholarships/{id}` | None | Full scholarship detail |
| `GET` | `/api/v1/scholarships/compare?ids=...` | None | Compare 2–4 side by side |
| `GET` | `/api/v1/me/saved-scholarships` | Basic Auth | List saved scholarships |
| `POST` | `/api/v1/me/saved-scholarships/{id}` | Basic Auth | Save a scholarship |
| `DELETE` | `/api/v1/me/saved-scholarships/{id}` | Basic Auth | Remove from shortlist |

### Filter params for GET /scholarships
| Param | Example | Description |
|-------|---------|-------------|
| `country` | `US` | ISO-2 country code |
| `level` | `MASTER` | BACHELOR, MASTER, PHD, … |
| `fundingType` | `FULL` | FULL, PARTIAL, STIPEND, … |
| `search` | `Fulbright` | Partial name/provider match |
| `page` | `0` | 0-based page |
| `size` | `12` | Results per page (max 50) |

---

## Dev Login (for saving scholarships)

The migration seeds one admin user:

| Email | Password |
|-------|----------|
| `admin@passageai.dev` | `admin123` |

Use "Sign in to save" in the UI, or Basic Auth in Postman/curl:
```bash
curl -u admin@passageai.dev:admin123 \
  http://localhost:8080/api/v1/me/saved-scholarships
```

---

## Feature Checklist (CSE470 F6 acceptance criteria)

- [x] Filter/search scholarships by country, level, funding type, text
- [x] View full scholarship detail (eligibility, deadline, amount, official URL)
- [x] Save a scholarship to personal shortlist (authenticated)
- [x] Unsave a scholarship from shortlist
- [x] Compare 2–4 scholarships side by side
- [x] Deadline urgency warning (< 30 days highlighted red)
- [x] "All nationalities eligible" badge
- [x] Paginated results
- [x] MVC separation: Controller → Service → Repository → Entity
- [x] Owner isolation: saved scholarships are per-user
- [x] Public read, authenticated write
- [x] 20 seeded scholarships from real programs
