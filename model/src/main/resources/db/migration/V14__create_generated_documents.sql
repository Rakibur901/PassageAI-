-- F11 AI Document Generation: versioned generated document drafts. Each
-- generation stores a fresh row with the exact request snapshot sent to the
-- Python AI service, so the applicant keeps every version and can edit or
-- finalise a draft later.

CREATE TABLE generated_documents (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL,
    application_id UUID,
    doc_type VARCHAR(30) NOT NULL,
    inputs TEXT NOT NULL,
    content TEXT NOT NULL,
    version INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL,
    generated_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_generated_documents_profile FOREIGN KEY (profile_id)
        REFERENCES applicant_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_generated_documents_application FOREIGN KEY (application_id)
        REFERENCES applications (id) ON DELETE SET NULL,
    CONSTRAINT uk_generated_documents_profile_type_version
        UNIQUE (profile_id, doc_type, version),
    CONSTRAINT chk_generated_documents_doc_type CHECK (
        doc_type IN ('SOP', 'COVER_LETTER', 'MOTIVATION_LETTER', 'OTHER')
    ),
    CONSTRAINT chk_generated_documents_version CHECK (version >= 1),
    CONSTRAINT chk_generated_documents_status CHECK (
        status IN ('DRAFT', 'FINAL')
    )
);

CREATE INDEX idx_generated_documents_profile_generated_at
    ON generated_documents (profile_id, generated_at DESC);

CREATE INDEX idx_generated_documents_application
    ON generated_documents (application_id);
