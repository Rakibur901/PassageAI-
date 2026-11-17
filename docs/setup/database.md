# Database migrations, backups and recovery

From the repo root run `docker compose up -d postgres`; from `backend/`
run `../mvnw spring-boot:run`. Spring runs Flyway V1–V3, then Hibernate
`ddl-auto=validate`. The deterministic V3 fixture is **fictional PENDING
demo data**, not a verified claim. Check:

```sh
docker compose exec postgres psql -U passageai -d passageai -c \
  "SELECT installed_rank, version, success FROM flyway_schema_history ORDER BY installed_rank;"
docker compose exec postgres psql -U passageai -d passageai -c \
  "SELECT canonical_url, verification_status FROM source_snapshots;"
```

Integration tests use an isolated disposable `pgvector/pgvector:0.8.0-pg16`
Testcontainers PostgreSQL instance. `cd backend && ../mvnw verify` exercises
Flyway on an empty database, Hibernate validation, deterministic seed,
FK/unique/index and review immutability checks. Docker must be available in
local development and CI; do **not** point tests at a shared dev database.
V3 is a once-only Flyway data migration; repeat startup does not duplicate it.
To inspect pgvector on a new local Compose volume use
`docker compose exec postgres psql -U passageai -d passageai -c '\dx vector'`.
Vector tables are deferred until Stage 8 chooses a real model dimension.

## Backup before any deployment migration

Example local-only procedure. Store encrypted backups **outside Git**,
restrict access and set retention per deployment policy (not decided yet).
Use a migration-compatible DB role; take an application write pause or
consistent snapshot for production and verify backup integrity. Replace
the path with a protected location:

```sh
docker compose exec -T postgres pg_dump -U passageai -Fc passageai \
  > /tmp/opencode/passageai-before-migration.dump
```

Restore **to a newly created scratch database**, not over the active one:

```sh
docker compose exec -T postgres createdb -U passageai passageai_restore
docker compose exec -T postgres pg_restore -U passageai -d passageai_restore \
  --no-owner < /tmp/opencode/passageai-before-migration.dump
docker compose exec postgres psql -U passageai -d passageai_restore -c \
  'SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;'
```

Check table counts/FKs and run the app against the scratch restore with
`DATABASE_URL=jdbc:postgresql://localhost:5432/passageai_restore` (using a
separate port if the normal backend is running). Do not run Flyway `clean`,
drop a populated database, use `docker compose down -v`, or edit applied
migrations to "roll back". Failed migrations: stop writes, diagnose the
failure, repair via a **new forward migration** and re-run tests. For an
irrecoverable deployment, stop the app, confirm the correct backup and
environment, restore to a new database, switch app credentials/connection,
and validate before reopening traffic. A live production recovery, encryption,
retention and restore drill are still future operations work, not claimed
here.
