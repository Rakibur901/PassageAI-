# Dependency and toolchain policy

This file is the shared source of truth for Stage 1's local toolchain. Runtime major/minor versions are pinned in the root version files, application dependencies are pinned in manifests, and exact npm/Python transitive resolutions are committed as lockfiles. Do not edit a lockfile by hand.

## Required versions

| Component | Pinned version | Pin / lock location | Notes |
| --- | --- | --- | --- |
| Java | 21 (Temurin recommended) | `.java-version`, `backend/pom.xml`, CI | Backend compiles for Java 21. Any JDK 21+ should be compatible; CI validates with 21. |
| Maven | 3.9.9 | `.mvn/wrapper/maven-wrapper.properties` | Use `./mvnw`; do not rely on a separately installed Maven. |
| Node.js | 22.14.0 | `.node-version`, CI | Install via a version manager or the official Node.js distribution. |
| npm | 10.9.2 | `frontend/package-lock.json` | Use npm 10.9.2 and `npm ci`; lockfile version 3. |
| Python | 3.12.10 | `.python-version`, CI | Use this interpreter for the AI service virtual environment. |
| PostgreSQL | 16 + pgvector 0.8.0 | `docker-compose.yml` image tag | Local development only; PostgreSQL data is in a named volume. |
| MinIO | `RELEASE.2025-02-07T23-21-09Z` | `docker-compose.yml` image tag | Local S3-compatible development storage. |
| Spring Boot | 3.5.3 | `backend/pom.xml` parent | Maven's Spring Boot BOM fixes the compatible Spring and plugin dependency versions. |
| Frontend | React 19.1.0, Vite 6.3.5, TypeScript 5.8.3, Tailwind CSS 3.4.17 | `frontend/package.json` + `frontend/package-lock.json` | shadcn/ui-compatible Tailwind and Radix utility setup. |
| Python service | FastAPI 0.115.13, Pydantic 2.11.7, Uvicorn 0.34.3 | `ai-service/requirements.txt` + `ai-service/requirements.lock` | The lock captures exact transitive Python dependencies. |

Dependency update rules:

1. Discuss runtime or framework upgrades with the team before changing shared pins.
2. Update the manifest and lockfile together; review the resolved dependency diff and run all affected checks.
3. Use committed lockfiles for onboarding and CI (`npm ci`, `pip install -r requirements.lock`, `./mvnw verify`).
4. Do not add a floating image tag, wildcard dependency range, or developer-specific path to shared configuration.
5. Store real credentials outside version control. The checked-in `.env.example` files contain local-only sample values, not production credentials.

## Fresh-clone installation

See [RUNBOOK.md](RUNBOOK.md) for the complete service commands. Install in this order:

```sh
# Python 3.12.10
python3.12 -m venv ai-service/.venv
ai-service/.venv/bin/python -m pip install -r ai-service/requirements.lock

# Node.js 22.14.0 / npm 10.9.2
cd frontend && npm ci && cd ..

# Java 21 and Maven 3.9.9
cd backend && ../mvnw --version && cd ..

# PostgreSQL 16 + pgvector 0.8.0 and MinIO
docker compose up -d
```

Maven Wrapper downloads the pinned Maven distribution on first use. Docker downloads the pinned development service images on first use. Hosted PostgreSQL and S3-compatible object storage are intentionally deployment choices; the project plan names Neon and Cloudflare R2/Amazon S3 as options but does not choose credentials or a production provider.
