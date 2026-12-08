# F9 — Document Management: 4-Step Plan

F9 is Sprint 2, order 1. An applicant uploads identity, academic, financial and
visa documents, lists them by type, downloads them, renames or re-types them,
and deletes them. Every document is private to its owner.

| Step | Outcome | Status |
| --- | --- | --- |
| 1 | Storage foundation, migration, entity and repository | Done |
| 2 | Upload/list/download/update/delete API with tests | Done |
| 3 | `DocumentPage` UI | Done |
| 4 | Verification and merge to `develop` | In progress |

Endpoints (from `class-info.md`):

```
POST   /api/documents            (multipart)
GET    /api/documents?type=&page=&size=
GET    /api/documents/{id}/download
PATCH  /api/documents/{id}
DELETE /api/documents/{id}
```

`POST /api/documents/{id}/validate` and `GET /api/applications/{id}/document-check`
belong to F10 and are left for that feature.

---

## Step 1 — Storage foundation, migration and entity

- [x] Flyway `V7__create_documents.sql`: `documents` with `owner_id` (FK to
      `users`, cascading), `type`, `file_name`, `content_type`, `size_bytes`,
      `storage_path`, `expiry_date`, `validation_status`, `validation_notes`,
      audit timestamps; indexes on owner and `(owner, type)`.
- [x] `Document` entity with the class-info fields plus `isExpired()`;
      `ValidationStatus` enum (`NOT_VALIDATED`, `VALID`, `INVALID`,
      `NEEDS_REVIEW`).
- [x] `DocumentRepository`: list by owner (optionally type) and find by
      id + owner so ownership is enforced in the query.
- [x] `DocumentStorage`: writes files under a configurable directory outside the
      web root, generates a random storage key, resolves keys safely (no path
      traversal), loads and deletes files.
- [x] Config: `app.documents.storage-dir` (default `storage/documents`), 10 MB
      multipart limit, and the storage directory ignored by git.

**Decision:** the optional `application` link from the class diagram is added
in F7, when the `applications` table exists. F9 documents belong to the user, so
uploading does not require creating an application first.

---

## Step 2 — REST API, validation and tests

- [x] `POST /api/documents` accepts `multipart/form-data` with `file`, `type`
      and an optional `expiryDate`; returns 201 with `DocumentResponse`.
- [x] Allowed files: PDF, JPEG and PNG up to 10 MB and at least 1 byte. Reject
      empty, oversized or unsupported uploads with a clear 400/413 message.
- [x] Never trust the client file name: strip paths and control characters,
      keep a display name in the database, and store under a generated key.
      The storage path is never returned by the API.
- [x] `GET /api/documents` paginates and filters by type; newest first.
- [x] `GET /api/documents/{id}/download` streams the file with the stored
      content type and a safe `Content-Disposition`.
- [x] `PATCH /api/documents/{id}` renames the file, changes its type and/or sets
      an expiry date; an empty patch is a 400.
- [x] `DELETE /api/documents/{id}` removes the row and the stored file.
- [x] Ownership is checked in every query; a document owned by someone else is a
      404, never a leak.
- [x] Map `MaxUploadSizeExceededException` to 413 and a missing multipart part
      to 400 in the global handler.
- [x] Unit tests: storage round-trip and traversal rejection; upload validation,
      name sanitisation and cleanup on save failure; list ordering/filtering;
      update rules; delete; download ownership and missing files; expiry flag.

**Decision:** uploads are also checked against the file's magic bytes, not only
the declared content type, so renaming an executable to `.pdf` is rejected.
The displayed name keeps the extension for the stored type, so a rename without
an extension still downloads with a sensible name.

---

## Step 3 — `DocumentPage` UI

- [x] `types/document.ts`, `api/documents.ts` using the shared axios client.
- [x] `DocumentPage` at `/documents`:
      - upload card with file input, document type and optional expiry date,
      - filter by type and a per-type list of documents,
      - file size, upload date, expiry and validation status per row,
      - download, rename/re-type dialog, and delete confirmation dialog,
      - loading skeletons, error alert with retry, and an explicit empty state.
- [x] Follow `view/DESIGN.md`; reuse `Card`, `Input`, `Select`, `Dialog`,
      `Badge`, `EmptyState` and `Alert`.
- [x] Add the page to `AppHeader` and `App.tsx` under `ProtectedRoute`.
- [x] Check: `npm run build` passes and the page works against the backend.

---

## Step 4 — Verification and merge

- [x] `./mvnw test` passes with no other Maven run active.
- [x] HTTP smoke suite covers upload, list, filter, download content, rename,
      delete, ownership (second user gets 404), empty/oversized/wrong-type
      uploads and unauthenticated access.
- [x] `npm run build` passes.
- [ ] Merge `feature/F9-document-management` into `develop` and mark F9 done in
      `sprint-breakdown.md`.

## Risks / watch-outs

- **Ownership:** always resolve documents with owner id from the JWT principal.
- **Disk and database diverge:** delete the stored file when the row is removed;
  if a file is already gone, still report the document as missing on download.
- **Local storage is for development:** the interface keeps a future move to
  object storage contained in one class.
- **Filenames:** the original name is untrusted input, so it is display-only.
