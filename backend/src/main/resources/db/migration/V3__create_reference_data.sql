-- F21 reference data: read-mostly catalog tables managed by admins and used by
-- the search features (F3, F4, F5, F6) and later by visa/finance rules (F10, F13, F14).

CREATE TABLE universities (
    id UUID PRIMARY KEY,
    name VARCHAR(180) NOT NULL,
    country VARCHAR(80) NOT NULL,
    city VARCHAR(80) NOT NULL,
    website VARCHAR(255),
    ranking INTEGER,
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_universities_name_country UNIQUE (name, country),
    CONSTRAINT chk_universities_ranking CHECK (ranking IS NULL OR ranking > 0)
);

CREATE INDEX idx_universities_country ON universities (country);
CREATE INDEX idx_universities_active ON universities (active);

CREATE TABLE programs (
    id UUID PRIMARY KEY,
    university_id UUID NOT NULL,
    name VARCHAR(180) NOT NULL,
    degree_level VARCHAR(20) NOT NULL,
    field VARCHAR(120) NOT NULL,
    duration_months INTEGER NOT NULL,
    tuition_per_year NUMERIC(12, 2) NOT NULL DEFAULT 0,
    currency VARCHAR(3) NOT NULL,
    min_gpa NUMERIC(3, 2),
    min_language_score NUMERIC(4, 1),
    intake VARCHAR(40),
    application_deadline DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_programs_university FOREIGN KEY (university_id)
        REFERENCES universities (id) ON DELETE CASCADE,
    CONSTRAINT chk_programs_degree_level
        CHECK (degree_level IN ('HIGH_SCHOOL', 'DIPLOMA', 'BACHELOR', 'MASTER', 'PHD')),
    CONSTRAINT chk_programs_duration CHECK (duration_months > 0),
    CONSTRAINT chk_programs_tuition CHECK (tuition_per_year >= 0),
    CONSTRAINT chk_programs_min_gpa CHECK (min_gpa IS NULL OR (min_gpa >= 0 AND min_gpa <= 4)),
    CONSTRAINT chk_programs_min_language CHECK (min_language_score IS NULL OR min_language_score >= 0)
);

CREATE INDEX idx_programs_university ON programs (university_id);
CREATE INDEX idx_programs_degree_field ON programs (degree_level, field);

CREATE TABLE scholarships (
    id UUID PRIMARY KEY,
    name VARCHAR(180) NOT NULL,
    provider VARCHAR(180) NOT NULL,
    country VARCHAR(80) NOT NULL,
    university_id UUID,
    funding_type VARCHAR(20) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    degree_level VARCHAR(20) NOT NULL,
    eligibility TEXT,
    deadline DATE NOT NULL,
    link VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_scholarships_university FOREIGN KEY (university_id)
        REFERENCES universities (id) ON DELETE SET NULL,
    CONSTRAINT chk_scholarships_funding_type
        CHECK (funding_type IN ('FULL', 'PARTIAL', 'STIPEND')),
    CONSTRAINT chk_scholarships_degree_level
        CHECK (degree_level IN ('HIGH_SCHOOL', 'DIPLOMA', 'BACHELOR', 'MASTER', 'PHD')),
    CONSTRAINT chk_scholarships_amount CHECK (amount >= 0)
);

CREATE INDEX idx_scholarships_country ON scholarships (country);
CREATE INDEX idx_scholarships_deadline ON scholarships (deadline);
CREATE INDEX idx_scholarships_university ON scholarships (university_id);

CREATE TABLE occupations (
    id UUID PRIMARY KEY,
    title VARCHAR(160) NOT NULL,
    code VARCHAR(40),
    description TEXT,
    min_qualification VARCHAR(20) NOT NULL,
    demand_level VARCHAR(20) NOT NULL,
    average_salary NUMERIC(12, 2),
    currency VARCHAR(3),
    country VARCHAR(80) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_occupations_title_country UNIQUE (title, country),
    CONSTRAINT chk_occupations_min_qualification
        CHECK (min_qualification IN ('HIGH_SCHOOL', 'DIPLOMA', 'BACHELOR', 'MASTER', 'PHD')),
    CONSTRAINT chk_occupations_demand_level
        CHECK (demand_level IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT chk_occupations_salary CHECK (average_salary IS NULL OR average_salary >= 0)
);

CREATE INDEX idx_occupations_country ON occupations (country);
CREATE INDEX idx_occupations_demand ON occupations (demand_level);

-- Occupation.requiredSkills is a List<String> in the model; a child table keeps
-- the values queryable for F4's skill filter without a Postgres-specific array.
CREATE TABLE occupation_skills (
    occupation_id UUID NOT NULL,
    skill VARCHAR(80) NOT NULL,
    CONSTRAINT fk_occupation_skills_occupation FOREIGN KEY (occupation_id)
        REFERENCES occupations (id) ON DELETE CASCADE,
    CONSTRAINT uk_occupation_skills UNIQUE (occupation_id, skill)
);

CREATE TABLE hospitals (
    id UUID PRIMARY KEY,
    name VARCHAR(180) NOT NULL,
    country VARCHAR(80) NOT NULL,
    city VARCHAR(80) NOT NULL,
    address VARCHAR(255),
    website VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_hospitals_name_city UNIQUE (name, city)
);

CREATE INDEX idx_hospitals_country_city ON hospitals (country, city);

CREATE TABLE departments (
    id UUID PRIMARY KEY,
    hospital_id UUID NOT NULL,
    name VARCHAR(160) NOT NULL,
    description TEXT,
    services TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_departments_hospital FOREIGN KEY (hospital_id)
        REFERENCES hospitals (id) ON DELETE CASCADE,
    CONSTRAINT uk_departments_hospital_name UNIQUE (hospital_id, name)
);

CREATE INDEX idx_departments_hospital ON departments (hospital_id);

CREATE TABLE visa_requirements (
    id UUID PRIMARY KEY,
    country VARCHAR(80) NOT NULL,
    visa_type VARCHAR(120) NOT NULL,
    min_funds_per_year NUMERIC(12, 2),
    currency VARCHAR(3),
    processing_time_days INTEGER,
    interview_required BOOLEAN NOT NULL DEFAULT FALSE,
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_visa_requirements_country_type UNIQUE (country, visa_type),
    CONSTRAINT chk_visa_requirements_funds
        CHECK (min_funds_per_year IS NULL OR min_funds_per_year >= 0),
    CONSTRAINT chk_visa_requirements_processing
        CHECK (processing_time_days IS NULL OR processing_time_days >= 0)
);

-- VisaRequirement.requiredDocuments is a Set<DocumentType>; one row per document.
CREATE TABLE visa_requirement_documents (
    visa_requirement_id UUID NOT NULL,
    document_type VARCHAR(40) NOT NULL,
    CONSTRAINT fk_vrd_visa FOREIGN KEY (visa_requirement_id)
        REFERENCES visa_requirements (id) ON DELETE CASCADE,
    CONSTRAINT uk_vrd UNIQUE (visa_requirement_id, document_type),
    CONSTRAINT chk_vrd_document_type
        CHECK (document_type IN ('PASSPORT', 'TRANSCRIPT', 'CV', 'SOP', 'RECOMMENDATION_LETTER',
                                 'BANK_STATEMENT', 'LANGUAGE_CERTIFICATE', 'VISA_FORM', 'PHOTO', 'OTHER'))
);
