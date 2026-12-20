-- V10: align `documents` with the committed V7 model on databases that applied
-- the ORIGINAL V7 (type VARCHAR(30), no application_id, no CHECK constraints).
--
-- Background: V7__create_documents.sql was edited after it had already been
-- applied on one environment, which is exactly what Flyway forbids. The file in
-- git is now the canonical target shape; this migration brings old databases up
-- to it without touching the V1-V9 files. Every statement is idempotent, so it
-- is also a safe no-op on databases that already match V7.

ALTER TABLE documents ADD COLUMN IF NOT EXISTS application_id UUID;

ALTER TABLE documents
    ALTER COLUMN type TYPE VARCHAR(40);

ALTER TABLE documents
    ALTER COLUMN content_type TYPE VARCHAR(150);

ALTER TABLE documents
    ALTER COLUMN validation_status TYPE VARCHAR(30);

ALTER TABLE documents
    ALTER COLUMN validation_status SET DEFAULT 'NOT_VALIDATED';

CREATE INDEX IF NOT EXISTS idx_documents_application ON documents (application_id);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_documents_size_non_negative'
    ) THEN
        ALTER TABLE documents
            ADD CONSTRAINT chk_documents_size_non_negative CHECK (size_bytes >= 0);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_documents_type'
    ) THEN
        ALTER TABLE documents
            ADD CONSTRAINT chk_documents_type CHECK (
                type IN (
                    'PASSPORT', 'TRANSCRIPT', 'CV', 'SOP', 'RECOMMENDATION_LETTER',
                    'BANK_STATEMENT', 'LANGUAGE_CERTIFICATE', 'VISA_FORM', 'PHOTO', 'OTHER'
                )
            );
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_documents_validation_status'
    ) THEN
        ALTER TABLE documents
            ADD CONSTRAINT chk_documents_validation_status CHECK (
                validation_status IN ('NOT_VALIDATED', 'VALID', 'INVALID', 'NEEDS_REVIEW')
            );
    END IF;
END $$;
