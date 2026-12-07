-- F6 scholarship shortlist. One row per applicant/scholarship pair; removing a
-- scholarship or profile cleans the rows up automatically.

CREATE TABLE scholarship_shortlist (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL,
    scholarship_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_scholarship_shortlist_profile FOREIGN KEY (profile_id)
        REFERENCES applicant_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_scholarship_shortlist_scholarship FOREIGN KEY (scholarship_id)
        REFERENCES scholarships (id) ON DELETE CASCADE,
    CONSTRAINT uk_scholarship_shortlist UNIQUE (profile_id, scholarship_id)
);

CREATE INDEX idx_scholarship_shortlist_profile ON scholarship_shortlist (profile_id);
