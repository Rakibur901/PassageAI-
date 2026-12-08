-- F7 applications and their generated timelines. An application belongs to an
-- applicant profile and targets one university program. A timeline has one row
-- per application, and its tasks are the rule-based checklist.

CREATE TABLE applications (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL,
    university_id UUID NOT NULL,
    program_id UUID NOT NULL,
    target_intake VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL,
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_applications_profile FOREIGN KEY (profile_id)
        REFERENCES applicant_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_university FOREIGN KEY (university_id)
        REFERENCES universities (id) ON DELETE CASCADE,
    CONSTRAINT fk_applications_program FOREIGN KEY (program_id)
        REFERENCES programs (id) ON DELETE CASCADE
);

CREATE INDEX idx_applications_profile ON applications (profile_id);

CREATE TABLE timelines (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL,
    start_date DATE NOT NULL,
    target_date DATE NOT NULL,
    generated_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_timelines_application FOREIGN KEY (application_id)
        REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT uk_timelines_application UNIQUE (application_id)
);

CREATE TABLE tasks (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL,
    timeline_id UUID,
    category VARCHAR(30) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description TEXT,
    due_date DATE NOT NULL,
    priority VARCHAR(10) NOT NULL,
    status VARCHAR(20) NOT NULL,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tasks_application FOREIGN KEY (application_id)
        REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_timeline FOREIGN KEY (timeline_id)
        REFERENCES timelines (id) ON DELETE CASCADE
);

CREATE INDEX idx_tasks_application_due ON tasks (application_id, due_date);
CREATE INDEX idx_tasks_timeline ON tasks (timeline_id);
