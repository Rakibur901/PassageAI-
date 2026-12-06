-- F3 university shortlist. One row per applicant/university pair; removing a
-- university or profile cleans the rows up automatically.

CREATE TABLE university_shortlist (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL,
    university_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_university_shortlist_profile FOREIGN KEY (profile_id)
        REFERENCES applicant_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_university_shortlist_university FOREIGN KEY (university_id)
        REFERENCES universities (id) ON DELETE CASCADE,
    CONSTRAINT uk_university_shortlist UNIQUE (profile_id, university_id)
);

CREATE INDEX idx_university_shortlist_profile ON university_shortlist (profile_id);
