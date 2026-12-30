# Deployment

Each part has a Dockerfile and can run on any host that builds containers. Deploy in this order, because each part needs the address of the one before it.

| Order | Part | Build context | Dockerfile |
|---|---|---|---|
| 1 | AI service | `ai-service/` | `ai-service/Dockerfile` |
| 2 | Backend | repository root | `controller/Dockerfile` |
| 3 | Frontend | `view/` | `view/Dockerfile` |

## 1. AI service

Set `AI_API_KEY` for real AI answers. Without it the service returns fixed fallback text.

Set `AI_INTERNAL_API_KEY` to a long random secret and give the exact same value to the backend (`AI_INTERNAL_API_KEY`). Every `/ai/*` endpoint requires that secret in the `X-Internal-Api-Key` header, so the AI service can safely run on a public free host (such as Render) without letting strangers spend your AI quota. `/health` stays open for platform health checks.

For zero-cost AI, either free OpenAI-compatible provider works out of the box:
- **Google Gemini (free tier):** `AI_BASE_URL=https://generativelanguage.googleapis.com/v1beta/openai`, `AI_MODEL=gemini-2.5-flash`
- **Groq (free tier):** `AI_BASE_URL=https://api.groq.com/openai/v1`, `AI_MODEL=llama-3.3-70b-versatile`

## 2. Backend

| Variable | Value |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL. For Neon: `jdbc:postgresql://<host>/<db>?sslmode=require` |
| `JWT_SECRET` | New random value (32+ chars), not the one used in development |
| `CORS_ALLOWED_ORIGINS` | Exact frontend address, without a trailing slash |
| `FRONTEND_BASE_URL` | Same frontend address, used inside password-reset links |
| `EMAIL_PROVIDER` | `brevo` (300 free emails/day, works with verified Gmail) or `resend` (100/day) |
| `EMAIL_API_KEY` | Free API key from Brevo or Resend (leave blank in local dev to log links) |
| `EMAIL_FROM_EMAIL` | Verified sender email address in Brevo or Resend |
| `AI_SERVICE_URL` | Address of the AI service |
| `AI_INTERNAL_API_KEY` | Same shared secret configured on the AI service |
| `AI_DAILY_DOCUMENT_LIMIT` | Per-user daily SOP/cover-letter generation cap (default `10`) |
| `AI_DAILY_INTERVIEW_TURN_LIMIT` | Per-user daily mock-interview start/answer cap (default `30`) |
| `SUPABASE_STORAGE_URL` | Optional cloud storage project URL (e.g. `https://<project-ref>.supabase.co`) |
| `SUPABASE_STORAGE_KEY` | Supabase `service_role` key for private bucket uploads/downloads |
| `SUPABASE_STORAGE_BUCKET` | Private bucket name (default `documents`) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | First admin. Remove the password after the first start |

- **Uploaded files (F9):** Configure `SUPABASE_STORAGE_URL` and `SUPABASE_STORAGE_KEY` (1 GB free on Supabase) so uploads survive free-tier container restarts and redeploys. If those are left blank, files are written to local disk at `DOCUMENT_STORAGE_PATH` (mount a persistent volume at `/data/documents` in Docker if not using cloud storage).
- Run one instance only. The reminder and collection jobs run inside the backend, so a second instance would run them twice.
- The first start applies pending Flyway migrations. Take a Neon branch or backup first.
- Health check: `GET /api/health`.

## 3. Frontend

Set the build argument / environment variable `VITE_API_URL` to the backend address including `/api`. It is built into the bundle, so changing it needs a new build. On a static host without the Dockerfile (Cloudflare Pages, Vercel, Netlify), send every unknown path to `index.html`.

## Zero-cost ($0/month) hosting setup

| Layer | Free Service | Root / Dockerfile | Notes |
|---|---|---|---|
| Database | Neon PostgreSQL (Free) | — | 0.5 GB storage, always-on free tier |
| File storage | Supabase Storage (Free) | — | Create one **Private** bucket named `documents` |
| Email | Brevo (Free) or Resend (Free) | — | Brevo gives 300 emails/day with a verified Gmail (no custom domain needed) |
| AI provider | Google AI Studio (Gemini) or Groq | — | Free API key, no credit card needed |
| AI service | Render Web Service (Free) | `ai-service/` (`ai-service/Dockerfile`) | Set `AI_API_KEY`, `AI_BASE_URL`, `AI_MODEL`, `AI_INTERNAL_API_KEY` |
| Backend | Render Web Service (Free) | repo root (`controller/Dockerfile`) | Set Neon, Supabase, Brevo/Resend, `JWT_SECRET`, `AI_SERVICE_URL`, `AI_INTERNAL_API_KEY`, `CORS_ALLOWED_ORIGINS`, `FRONTEND_BASE_URL` |
| Frontend | Cloudflare Pages or Vercel (Free) | `view/` (`npm run build`, output `dist`) | Set `VITE_API_URL=https://<your-backend>.onrender.com/api` |

> Free Render services sleep after 15 minutes of inactivity (~30–60 s cold start on first request). A free uptime monitor (such as UptimeRobot) pinging `/api/health` and the AI service `/health` every 14 minutes keeps them warm during active hours.

## Check after deploying

1. Open `/universities` and `/scholarships` while logged out to confirm public browsing works.
2. Register, save a profile and create an application.
3. Click **Forgot password?** on `/login` and confirm the reset email opens `/reset-password` and updates your password.
4. Open `/security` to test password change (revoking prior sessions) and JSON data export.
5. Upload a document, redeploy the backend and download it again.
6. Generate a document and answer one interview question.
7. Sign in as admin and open the usage page.
