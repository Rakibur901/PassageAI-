# Database migrations — runbook

Everything about schema changes for Passage AI. Read this **before** touching
`model/src/main/resources/db/migration/`.

Flyway owns the schema. Hibernate is only allowed to validate it
(`spring.jpa.hibernate.ddl-auto=validate`). If the two disagree, the app refuses
to start — that is the safety net, not a bug.

---

## 1. Golden rules

1. **Never edit a migration that has already been applied anywhere.** Not a
   typo, not a comment, not whitespace. Flyway stores a CRC32 checksum per file;
   any byte change breaks every database that already ran it.
2. **One file per change.** Add the next free `V<n>__short_description.sql`.
3. **Never let Hibernate create or alter tables.** Keep `ddl-auto=validate`.
4. **Never run `flyway:clean` against the shared Neon database.** It drops the
   whole schema.
5. **A migration must be safe to run once, in order, on an empty database.**
   The repository is replayed from `V1` on every fresh environment and in CI.
6. **Deleting a table or column needs a deliberate decision**, not a cleanup
   commit.
7. If you discover an already-applied migration was edited, **stop and follow
   section 5** — do not "fix" it by editing again.

---

## 2. Environment

`controller/.env` (never committed) supplies the connection:

```
DB_URL=jdbc:postgresql://<host>/<db>?sslmode=require
DB_USERNAME=...
DB_PASSWORD=...
```

Flyway's Maven plugin does not read Spring config. Run `./mvnw -q -DskipTests install`
from the repo root once (and again after changing `model/`) so the `model` jar is
in your local Maven repository, then load the same values into Flyway's own
environment variables:

```bash
cd controller
set -a; . ./.env; set +a
export FLYWAY_URL="$DB_URL" FLYWAY_USER="$DB_USERNAME" FLYWAY_PASSWORD="$DB_PASSWORD"
```

The plugin version must match `flyway-core`. Find the current one from the repo
root with:

```bash
./mvnw -q dependency:tree -Dincludes=org.flywaydb:flyway-core
```

Use that version in every `flyway:` command below (currently `12.4.0`).

---

## 3. Everyday commands

```bash
# what is applied / pending / failed
../mvnw -q org.flywaydb:flyway-maven-plugin:12.4.0:info

# apply pending migrations without starting the app
../mvnw -q org.flywaydb:flyway-maven-plugin:12.4.0:migrate

# rewrite recorded checksums after an accidental edit (history only, no tables)
../mvnw -q org.flywaydb:flyway-maven-plugin:12.4.0:repair
```

Normal development does **not** need any of this — from the repo root,
`./mvnw -pl controller -am spring-boot:run` applies pending migrations on startup.
Spring Boot loads `controller/.env` through
`spring.config.import=optional:file:.env[.properties]`.

Verify with plain SQL when you want to see the truth:

```bash
URL="${DB_URL#jdbc:}"
PGPASSWORD="$DB_PASSWORD" psql "$URL" -U "$DB_USERNAME" -c \
  "select installed_rank, version, description, checksum, success
     from flyway_schema_history order by installed_rank;"
```

---

## 4. Adding a migration

1. Check the folder and the ledger in `sprint-breakdown.md`; take the next free
   number. As of this writing that is **`V17`**.
2. Name it `V<number>__<snake_case_description>.sql`.
3. Write plain PostgreSQL. No `IF EXISTS` needed on a fresh schema, but
   idempotent guards (`ADD COLUMN IF NOT EXISTS`, `CREATE INDEX IF NOT EXISTS`,
   `pg_constraint` checks) are encouraged when the change may run against a
   database that drifted.
4. Add foreign keys, unique constraints and CHECKs **in the migration**, not
   only in JPA annotations.
5. Run it against a scratch database or your own schema first.
6. Start the app and confirm `ddl-auto=validate` passes (that proves the entity
   and the table agree).
7. Update the ledger row in `sprint-breakdown.md` and the class diagram in
   `class-info.md` if the model changed.
8. Commit the migration together with the entity/repository/service that need it.

**Checklist before pushing a schema change**

- [ ] new file, next version number, descriptive name
- [ ] ran on a scratch DB, not only on the shared one
- [ ] `flyway:info` shows it applied and `success = t`
- [ ] app starts with `ddl-auto=validate`
- [ ] ledger + class-info updated
- [ ] no existing migration file was modified

---

## 5. When Flyway refuses to start

Startup fails with something like:

```
Validate failed: Migrations have failed validation
Migration checksum mismatch for migration version 7
-> Applied to database : -216744369
-> Resolved locally    : 1124127338
```

**Cause:** the file was edited after that database applied it. Flyway cannot
know whether the database matches the new file, so it stops.

**Do not** edit the file again, and do not set `validate-on-migrate=false` to
hide it.

### Step 1 — decide, with the team, which content is correct

- The file in `git` is the source of truth for the **target** schema.
- The database has whatever was applied at the time.

### Step 2 — rewrite the recorded checksum (`repair`)

`repair` only updates `flyway_schema_history`. It does **not** change tables.

```bash
cd controller
set -a; . ./.env; set +a
export FLYWAY_URL="$DB_URL" FLYWAY_USER="$DB_USERNAME" FLYWAY_PASSWORD="$DB_PASSWORD"
../mvnw -q org.flywaydb:flyway-maven-plugin:12.4.0:repair
```

### Step 3 — compare the real table with the file

```bash
URL="${DB_URL#jdbc:}"
PGPASSWORD="$DB_PASSWORD" psql "$URL" -U "$DB_USERNAME" -c \
  "select column_name, data_type, character_maximum_length
     from information_schema.columns
    where table_name='<table>' order by ordinal_position;"
```

If the table already matches the file, stop — you are done.

### Step 4 — if the table is behind, add a **forward** migration

Do not edit the old file. Write a new migration that brings the old database to
the target shape, with guards so it is a no-op on databases that already match:

```sql
ALTER TABLE documents ADD COLUMN IF NOT EXISTS application_id UUID;
CREATE INDEX IF NOT EXISTS idx_documents_application ON documents (application_id);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_example') THEN
        ALTER TABLE documents ADD CONSTRAINT chk_example CHECK (...);
    END IF;
END $$;
```

Then `migrate` and restart the app.

### Worked example (the V7 incident, Dec 2026)

- The Neon `neondb` database applied the **original** `V7__create_documents.sql`
  (`type VARCHAR(30)`, no `application_id`, no CHECKs).
- A later commit rewrote `V7` while working on a different schema
  (`passageai_f9`), so the file and that database disagreed.
- Fix: `repair` on `neondb` to record the committed file, then
  `V10__align_documents_with_v7.sql` (idempotent) to add `application_id`, widen
  the columns and add the CHECK constraints. `V9` (reminders) was applied at the
  same time because validation had been blocking it.
- Lesson: if you must correct a migration, do it as **the next version**, and
  tell the other contributors to run `repair` + `migrate`.

Because environments can disagree, **a checksum mismatch is a team event**:
post the version number and the two checksums, and let everyone repair.

---

## 6. New machine / new contributor

```bash
git clone <repo> && cd PassageAI
cp controller/.env.example controller/.env   # then fill in DB_* and JWT_SECRET
./mvnw -pl controller -am spring-boot:run     # Flyway replays V1..Vn
```

If the database already has history from someone else, run `flyway:info` first
and check for `Pending` or failed rows. If you see a checksum mismatch, follow
section 5 — do not delete the schema unless the team agrees (it drops their data).

To get an isolated workspace instead of sharing one database, create your own
schema and point `DB_URL` at it:

```
jdbc:postgresql://<host>/<db>?sslmode=require&currentSchema=<your_name>
```

---

## 7. CI

`.github/workflows/ci.yml` starts a throwaway `postgres:17` container and runs
`./mvnw verify`. `BackendApplicationTests` boots the full context, so **the whole
migration chain is replayed from `V1` on every push**. A migration that only
works because of a manual fix on the dev database will fail CI — that is
intentional.

Local tests never use `DB_URL` from `controller/.env`, so they cannot migrate the
shared Neon database. They use a local PostgreSQL with the same settings as CI.
Create it once:

```bash
docker run -d --name passageai-test-db -p 127.0.0.1:5432:5432 \
  -e POSTGRES_DB=passageai_test -e POSTGRES_USER=passageai \
  -e POSTGRES_PASSWORD=passageai postgres:17
```

Later, `docker start passageai-test-db` is enough. If it is not running,
`BackendApplicationTests` fails with "connection refused". After changing a
migration you have not shared yet, recreate the container (`docker rm -f
passageai-test-db`, then the command above) to replay the chain from `V1`.
To use another test database, set `TEST_DB_URL`, `TEST_DB_USERNAME` and
`TEST_DB_PASSWORD`; never point them at Neon.

---

## 8. Red flags

- “It works on my database” → the chain is not replayable; fix the migration.
- A migration file appears in `git diff` that was committed weeks ago → revert it.
- A PR that changes an old `V*.sql` file → reject it and ask for a new version.
- `ddl-auto` changed away from `validate` → reject it.
- A new migration without an entry in the `sprint-breakdown.md` ledger → ask for it.
