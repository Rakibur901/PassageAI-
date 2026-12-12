-- F9 Document Management: private applicant documents metadata.
-- Binary files live in local private storage (outside web root) referenced by storage_path.

CREATE TABLE documents (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    application_id UUID,
    type VARCHAR(40) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(150) NOT NULL,
    size_bytes BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    expiry_date DATE,
    validation_status VARCHAR(30) NOT NULL DEFAULT 'NOT_VALIDATED',
    validation_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_documents_owner FOREIGN KEY (owner_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_documents_storage_path UNIQUE (storage_path),
    CONSTRAINT chk_documents_size_non_negative CHECK (size_bytes >= 0),
    CONSTRAINT chk_documents_type CHECK (
        type IN (
            'PASSPORT', 'TRANSCRIPT', 'CV', 'SOP', 'RECOMMENDATION_LETTER',
            'BANK_STATEMENT', 'LANGUAGE_CERTIFICATE', 'VISA_FORM', 'PHOTO', 'OTHER'
        )
    ),
    CONSTRAINT chk_documents_validation_status CHECK (
        validation_status IN ('NOT_VALIDATED', 'VALID', 'INVALID', 'NEEDS_REVIEW')
    )
);

CREATE INDEX idx_documents_owner ON documents (owner_id);
CREATE INDEX idx_documents_owner_type ON documents (owner_id, type);
CREATE INDEX idx_documents_application ON documents (application_id);
