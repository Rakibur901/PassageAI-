CREATE TABLE reference_sources (
    id UUID PRIMARY KEY,
    base_url TEXT NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    organization VARCHAR(200) NOT NULL,
    source_type VARCHAR(40) NOT NULL,
    terms_checked_at TIMESTAMPTZ,
    allowed_for_collection BOOLEAN NOT NULL DEFAULT FALSE,
    review_interval_days INTEGER NOT NULL,
    active BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID REFERENCES users(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT reference_sources_review_interval CHECK (review_interval_days > 0),
    CONSTRAINT reference_sources_collection_terms CHECK (NOT allowed_for_collection OR terms_checked_at IS NOT NULL)
);
CREATE INDEX reference_sources_created_by_idx ON reference_sources(created_by);

CREATE TABLE source_snapshots (
    id UUID PRIMARY KEY,
    source_id UUID NOT NULL REFERENCES reference_sources(id) ON DELETE RESTRICT,
    canonical_url TEXT NOT NULL,
    retrieved_at TIMESTAMPTZ NOT NULL,
    content_hash CHAR(64) NOT NULL,
    content_storage_key TEXT,
    published_at TIMESTAMPTZ,
    valid_from DATE,
    valid_until DATE,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    verified_at TIMESTAMPTZ,
    verified_by UUID REFERENCES users(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT source_snapshots_unique_content UNIQUE (source_id, canonical_url, content_hash),
    CONSTRAINT source_snapshots_hash_format CHECK (content_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT source_snapshots_status CHECK (verification_status IN ('PENDING', 'APPROVED', 'REJECTED', 'STALE')),
    CONSTRAINT source_snapshots_validity CHECK (valid_until IS NULL OR valid_from IS NOT NULL AND valid_until > valid_from),
    CONSTRAINT source_snapshots_verified_pair CHECK (
        (verified_at IS NULL AND verified_by IS NULL) OR (verified_at IS NOT NULL AND verified_by IS NOT NULL)
    ),
    CONSTRAINT source_snapshots_pending_unreviewed CHECK (
        verification_status <> 'PENDING' OR verified_at IS NULL
    ),
    CONSTRAINT source_snapshots_reviewed_state CHECK (
        verification_status = 'PENDING' OR (verified_at IS NOT NULL AND verified_by IS NOT NULL)
    )
);
CREATE INDEX source_snapshots_source_idx ON source_snapshots(source_id);
CREATE INDEX source_snapshots_reviewer_idx ON source_snapshots(verified_by);
CREATE INDEX source_snapshots_status_retrieved_idx ON source_snapshots(verification_status, retrieved_at);

CREATE TABLE verification_records (
    id UUID PRIMARY KEY,
    snapshot_id UUID NOT NULL REFERENCES source_snapshots(id) ON DELETE RESTRICT,
    reviewer_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    decision VARCHAR(20) NOT NULL,
    reason TEXT NOT NULL,
    reviewed_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT verification_records_decision CHECK (decision IN ('APPROVED', 'REJECTED', 'STALE')),
    CONSTRAINT verification_records_reason CHECK (length(trim(reason)) > 0)
);
CREATE INDEX verification_records_snapshot_reviewed_idx ON verification_records(snapshot_id, reviewed_at);
CREATE INDEX verification_records_reviewer_idx ON verification_records(reviewer_id);

-- Historical evidence cannot be silently rewritten. A new fetch creates a new snapshot.
CREATE FUNCTION protect_snapshot_evidence() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF (OLD.source_id, OLD.canonical_url, OLD.retrieved_at, OLD.content_hash,
        OLD.content_storage_key, OLD.published_at, OLD.valid_from, OLD.valid_until)
       IS DISTINCT FROM
       (NEW.source_id, NEW.canonical_url, NEW.retrieved_at, NEW.content_hash,
        NEW.content_storage_key, NEW.published_at, NEW.valid_from, NEW.valid_until) THEN
        RAISE EXCEPTION 'snapshot evidence is immutable';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER source_snapshot_evidence_immutable
    BEFORE UPDATE ON source_snapshots FOR EACH ROW EXECUTE FUNCTION protect_snapshot_evidence();

CREATE FUNCTION guard_snapshot_review_transition() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.verification_status IS DISTINCT FROM OLD.verification_status AND NOT (
        OLD.verification_status = 'PENDING' AND NEW.verification_status IN ('APPROVED', 'REJECTED')
        OR OLD.verification_status = 'APPROVED' AND NEW.verification_status = 'STALE'
    ) THEN
        RAISE EXCEPTION 'invalid snapshot review transition';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER source_snapshot_review_transition
    BEFORE UPDATE ON source_snapshots FOR EACH ROW EXECUTE FUNCTION guard_snapshot_review_transition();

CREATE FUNCTION protect_verification_history() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'verification history is append-only';
END;
$$;
CREATE TRIGGER verification_records_append_only
    BEFORE UPDATE OR DELETE ON verification_records
    FOR EACH ROW EXECUTE FUNCTION protect_verification_history();

-- A status change and its review history must be committed together, even if the
-- application writes them in either order within one transaction.
CREATE FUNCTION require_verification_record() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.verification_status <> 'PENDING'
       AND NOT EXISTS (
           SELECT 1 FROM verification_records r
           JOIN users u ON u.id = r.reviewer_id
           WHERE r.snapshot_id = NEW.id
             AND r.reviewer_id = NEW.verified_by
             AND r.reviewed_at = NEW.verified_at
             AND r.decision = NEW.verification_status
             AND u.role = 'ADMIN'
       ) THEN
        RAISE EXCEPTION 'reviewed snapshot requires a matching verification record';
    END IF;
    RETURN NEW;
END;
$$;
CREATE CONSTRAINT TRIGGER source_snapshot_review_required
    AFTER INSERT OR UPDATE ON source_snapshots
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION require_verification_record();
