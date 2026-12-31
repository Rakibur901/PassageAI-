-- Standardized academic tests (SAT, GRE, GMAT, ACT) alongside language tests.
CREATE TABLE standardized_tests (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL,
    test_type VARCHAR(16) NOT NULL,
    total_score NUMERIC(6, 2) NOT NULL,
    verbal_score NUMERIC(5, 2),
    quant_score NUMERIC(5, 2),
    writing_score NUMERIC(3, 1),
    test_date DATE NOT NULL,
    expiry_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_standardized_tests_profile FOREIGN KEY (profile_id) REFERENCES applicant_profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_standardized_tests_type CHECK (test_type IN ('SAT', 'GRE', 'GMAT', 'ACT')),
    CONSTRAINT chk_standardized_tests_total CHECK (total_score > 0),
    CONSTRAINT chk_standardized_tests_dates CHECK (expiry_date IS NULL OR expiry_date > test_date)
);

CREATE INDEX idx_standardized_tests_profile_id ON standardized_tests (profile_id);
