-- F9 document storage. Files live on disk; this table keeps the metadata and
-- the generated storage key. Ownership is the user, not the applicant profile,
-- so a document can exist before a profile is completed.

CREATE TABLE documents (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    type VARCHAR(30) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    expiry_date DATE,
    validation_status VARCHAR(20) NOT NULL,
    validation_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_documents_owner FOREIGN KEY (owner_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_documents_storage_path UNIQUE (storage_path)
);

CREATE INDEX idx_documents_owner ON documents (owner_id);
CREATE INDEX idx_documents_owner_type ON documents (owner_id, type);
