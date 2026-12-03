CREATE TABLE applicant_profiles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    date_of_birth DATE,
    nationality VARCHAR(80),
    country_of_residence VARCHAR(80),
    phone VARCHAR(30),
    target_country VARCHAR(80),
    target_degree_level VARCHAR(20),
    target_field VARCHAR(120),
    intended_intake VARCHAR(40),
    yearly_budget NUMERIC(12, 2),
    budget_currency VARCHAR(3),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_applicant_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_applicant_profiles_user UNIQUE (user_id),
    CONSTRAINT chk_applicant_profiles_degree_level
        CHECK (target_degree_level IN ('HIGH_SCHOOL', 'DIPLOMA', 'BACHELOR', 'MASTER', 'PHD')),
    CONSTRAINT chk_applicant_profiles_budget CHECK (yearly_budget >= 0)
);

CREATE TABLE educations (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL,
    institution VARCHAR(160) NOT NULL,
    degree_level VARCHAR(20) NOT NULL,
    field_of_study VARCHAR(120) NOT NULL,
    country VARCHAR(80),
    start_date DATE NOT NULL,
    end_date DATE,
    gpa NUMERIC(5, 2),
    grading_scale NUMERIC(5, 2),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_educations_profile FOREIGN KEY (profile_id) REFERENCES applicant_profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_educations_degree_level
        CHECK (degree_level IN ('HIGH_SCHOOL', 'DIPLOMA', 'BACHELOR', 'MASTER', 'PHD')),
    CONSTRAINT chk_educations_dates CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT chk_educations_gpa CHECK (gpa IS NULL OR gpa >= 0),
    CONSTRAINT chk_educations_grading_scale CHECK (grading_scale IS NULL OR grading_scale > 0)
);

CREATE INDEX idx_educations_profile_id ON educations (profile_id);

CREATE TABLE work_experiences (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL,
    employer VARCHAR(160) NOT NULL,
    job_title VARCHAR(120) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    current BOOLEAN NOT NULL DEFAULT FALSE,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_work_experiences_profile FOREIGN KEY (profile_id) REFERENCES applicant_profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_work_experiences_dates CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT chk_work_experiences_current CHECK (NOT current OR end_date IS NULL)
);

CREATE INDEX idx_work_experiences_profile_id ON work_experiences (profile_id);

CREATE TABLE language_tests (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL,
    test_type VARCHAR(20) NOT NULL,
    overall_score NUMERIC(5, 2) NOT NULL,
    test_date DATE NOT NULL,
    expiry_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_language_tests_profile FOREIGN KEY (profile_id) REFERENCES applicant_profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_language_tests_type
        CHECK (test_type IN ('IELTS', 'TOEFL', 'PTE', 'DUOLINGO', 'OTHER')),
    CONSTRAINT chk_language_tests_score CHECK (overall_score >= 0),
    CONSTRAINT chk_language_tests_dates CHECK (expiry_date IS NULL OR expiry_date > test_date)
);

CREATE INDEX idx_language_tests_profile_id ON language_tests (profile_id);
