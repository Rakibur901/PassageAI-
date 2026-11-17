CREATE TABLE countries (
    id UUID PRIMARY KEY,
    country_code CHAR(2) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT countries_code_format CHECK (country_code ~ '^[A-Z]{2}$')
);

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(320) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT users_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT users_role CHECK (role IN ('APPLICANT', 'ADMIN'))
);

CREATE TABLE applicant_profiles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE RESTRICT,
    full_name VARCHAR(200),
    nationality_country_id UUID REFERENCES countries(id) ON DELETE RESTRICT,
    current_country_id UUID REFERENCES countries(id) ON DELETE RESTRICT,
    birth_date DATE,
    education_level VARCHAR(100),
    field_of_study VARCHAR(200),
    gpa NUMERIC(4,2),
    experience_years NUMERIC(4,1),
    skills JSONB,
    preferred_destination_country_id UUID REFERENCES countries(id) ON DELETE RESTRICT,
    preferred_level VARCHAR(100),
    timezone VARCHAR(100) NOT NULL DEFAULT 'UTC',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT applicant_profiles_gpa CHECK (gpa IS NULL OR gpa >= 0),
    CONSTRAINT applicant_profiles_experience CHECK (experience_years IS NULL OR experience_years >= 0)
);

CREATE INDEX applicant_profiles_nationality_idx ON applicant_profiles(nationality_country_id);
CREATE INDEX applicant_profiles_current_country_idx ON applicant_profiles(current_country_id);
CREATE INDEX applicant_profiles_destination_idx ON applicant_profiles(preferred_destination_country_id);
