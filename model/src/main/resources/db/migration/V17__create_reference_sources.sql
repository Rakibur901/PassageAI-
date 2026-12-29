-- F23 automated information collection. A source is a URL that returns reference
-- records as JSON. Collected records never touch the live tables: each new or
-- changed record waits in collected_updates until an admin approves it.

CREATE TABLE reference_sources (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    url VARCHAR(500) NOT NULL,
    data_type VARCHAR(30) NOT NULL,
    refresh_interval_days INTEGER NOT NULL,
    last_retrieved_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL,
    last_error VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_reference_sources_url_type UNIQUE (url, data_type),
    CONSTRAINT chk_reference_sources_data_type CHECK (data_type IN (
        'UNIVERSITY', 'SCHOLARSHIP', 'OCCUPATION', 'HOSPITAL', 'VISA_REQUIREMENT')),
    CONSTRAINT chk_reference_sources_interval CHECK (refresh_interval_days BETWEEN 1 AND 365),
    CONSTRAINT chk_reference_sources_status CHECK (status IN ('ACTIVE', 'PAUSED', 'FAILED'))
);

CREATE TABLE collected_updates (
    id UUID PRIMARY KEY,
    source_id UUID NOT NULL,
    record_key VARCHAR(400) NOT NULL,
    label VARCHAR(400) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    target_id UUID,
    reviewed_by UUID,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_collected_updates_source FOREIGN KEY (source_id)
        REFERENCES reference_sources (id) ON DELETE CASCADE,
    CONSTRAINT fk_collected_updates_reviewer FOREIGN KEY (reviewed_by)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_collected_updates_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE INDEX idx_collected_updates_status ON collected_updates (status, created_at);

-- Collecting again refreshes the waiting update instead of queueing a second one.
CREATE UNIQUE INDEX uk_collected_updates_pending
    ON collected_updates (source_id, record_key) WHERE status = 'PENDING';
