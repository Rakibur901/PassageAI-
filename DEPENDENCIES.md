# Dependency and toolchain policy

This file is the shared source of truth for Stage 1's local toolchain. Runtime major/minor versions are pinned in the root version files, application dependencies are pinned in manifests, and exact npm/Python transitive resolutions are committed as lockfiles. Do not edit a lockfile by hand.

## Required versions

| Component | Pinned version | Pin / lock location | Notes |
| --- | --- | --- | --- |
| Java | 25 (Temurin recommended) | `.java-version`, `backend/pom.xml`, CI | Java 25 is the shared LTS runtime selected for this Stage 1 baseline. CI and Maven enforce the same version. |
| Maven | 3.9.9 | `.mvn/wrapper/maven-wrapper.properties` | Use `./mvnw`; do not rely on a separately installed Maven. |
| Node.js | 22.23.1 | `.node-version`, CI | Install via a version manager or the official Node.js distribution. |
| npm | 10.9.8 | `frontend/package.json` + `frontend/package-lock.json` | Use npm 10.9.8 and `npm ci`; lockfile version 3. |
| Python | 3.12.10 | `.python-version`, CI | Use this interpreter for the AI service virtual environment. |
| Python lock generator | uv 0.8.0 | Lock regeneration command below | Only needed to regenerate the Python lockfile; app installs use pip. |
| PostgreSQL | 16 + pgvector 0.8.0 | `docker-compose.yml` image tag | Local development only; PostgreSQL data is in a named volume. |
| MinIO | `bitnamilegacy/minio:2025.7.23-debian-12-r5` | `docker-compose.yml` image tag | Local S3-compatible development storage; the Bitnami Legacy image is frozen and no longer maintained upstream. Review the image source before changing it. |
| Spring Boot | 3.5.3 | `backend/pom.xml` parent | Maven's Spring Boot BOM fixes the compatible Spring and plugin dependency versions. |
| Frontend | React 19.1.0, Vite 6.4.6, TypeScript 5.8.3, Tailwind CSS 3.4.17, ESLint 10.15.0, Vitest 5.1.0 | `frontend/package.json` + `frontend/package-lock.json` | shadcn/ui-compatible Tailwind and Radix utility setup. |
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

# Node.js 22.23.1 / npm 10.9.8
cd frontend && npm ci && cd ..

# Java 25 and Maven 3.9.9
cd backend && ../mvnw --version && cd ..

# PostgreSQL 16 + pgvector 0.8.0 and MinIO
docker compose up -d
```

Maven Wrapper downloads the pinned Maven distribution on first use. Docker downloads the pinned development service images on first use. Hosted PostgreSQL and S3-compatible object storage are intentionally deployment choices; the project plan names Neon and Cloudflare R2/Amazon S3 as options but does not choose credentials or a production provider.

To deliberately update Python dependencies, pin uv 0.8.0 and regenerate (never hand-edit) the lock:

```sh
python -m pip install uv==0.8.0
cd ai-service
uv pip compile --python-version 3.12 --generate-hashes requirements.txt --output-file requirements.lock
```
