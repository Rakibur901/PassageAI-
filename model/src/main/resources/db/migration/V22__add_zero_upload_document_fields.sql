-- Zero-upload privacy mode for applicant documents: store only readiness metadata,
-- optional browser-computed SHA-256 fingerprints, and optional personal cloud links
-- so sensitive passports, NIDs, photos, and bank statements never leave the user's device.

ALTER TABLE documents
    ADD COLUMN local_only BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN file_sha256 VARCHAR(64),
    ADD COLUMN external_link VARCHAR(500);
