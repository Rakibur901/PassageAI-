-- F24 information source verification: the latest check of one reference record.
-- target_id points at a different table for each target_type, so it cannot be a
-- foreign key; the backend checks it and removes the row with its record.
-- A reference record without a row here has never been checked (PENDING).

CREATE TABLE verification_records (
    id UUID PRIMARY KEY,
    target_type VARCHAR(30) NOT NULL,
    target_id UUID NOT NULL,
    source_id UUID,
    status VARCHAR(20) NOT NULL,
    verified_by UUID,
    verified_at TIMESTAMPTZ,
    notes VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_verification_records_target UNIQUE (target_type, target_id),
    CONSTRAINT fk_verification_records_source FOREIGN KEY (source_id)
        REFERENCES reference_sources (id) ON DELETE SET NULL,
    CONSTRAINT fk_verification_records_user FOREIGN KEY (verified_by)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_verification_records_target_type CHECK (target_type IN (
        'UNIVERSITY', 'SCHOLARSHIP', 'OCCUPATION', 'HOSPITAL', 'VISA_REQUIREMENT')),
    CONSTRAINT chk_verification_records_status CHECK (status IN (
        'PENDING', 'VERIFIED', 'OUTDATED'))
);

CREATE INDEX idx_verification_records_status ON verification_records (status, verified_at);
