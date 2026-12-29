# Deployment

Each part has a Dockerfile and can run on any host that builds containers. Deploy in this order, because each part needs the address of the one before it.

| Order | Part | Build context | Dockerfile |
|---|---|---|---|
| 1 | AI service | `ai-service/` | `ai-service/Dockerfile` |
| 2 | Backend | repository root | `controller/Dockerfile` |
| 3 | Frontend | `view/` | `view/Dockerfile` |

## 1. AI service

Set `AI_API_KEY` for real AI answers. Without it the service returns fixed fallback text. It has no authentication, so keep it on a private network that only the backend can reach.

## 2. Backend

| Variable | Value |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL. For Neon: `jdbc:postgresql://<host>/<db>?sslmode=require` |
| `JWT_SECRET` | New random value, not the one used in development |
| `CORS_ALLOWED_ORIGINS` | Exact frontend address, without a trailing slash |
| `AI_SERVICE_URL` | Address of the AI service |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | First admin. Remove the password after the first start |

- Mount a persistent volume at `/data/documents`, or uploaded files are lost on every deploy. It must be writable by the `passage` user.
- Run one instance only. The reminder and collection jobs run inside the backend, so a second instance would run them twice.
- The first start applies pending Flyway migrations. Take a Neon branch or backup first.
- Health check: `GET /api/health`.

## 3. Frontend

Set the build argument `VITE_API_URL` to the backend address including `/api`. It is built into the bundle, so changing it needs a new build. On a static host without the Dockerfile, send every unknown path to `index.html`.

## Check after deploying

1. Register, save a profile and create an application.
2. Upload a document, redeploy the backend and download it again.
3. Generate a document and answer one interview question.
4. Sign in as admin and open the usage page.
