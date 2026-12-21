-- F14 Visa Risk Assessment: rule-based risk history per application. Each
-- run stores the computed score, level and triggered factors so the applicant
-- can compare later runs. The underlying facts (funds, documents, profile)
-- are read through F13 and F10 services and are never copied into these tables.

CREATE TABLE visa_risk_assessments (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL,
    risk_score INTEGER NOT NULL,
    risk_level VARCHAR(10) NOT NULL,
    recommendations TEXT NOT NULL,
    assessed_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_visa_risk_assessments_application FOREIGN KEY (application_id)
        REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT chk_visa_risk_assessments_score CHECK (
        risk_score >= 0 AND risk_score <= 100
    ),
    CONSTRAINT chk_visa_risk_assessments_level CHECK (
        risk_level IN ('LOW', 'MEDIUM', 'HIGH')
    )
);

CREATE INDEX idx_visa_risk_assessments_application_assessed
    ON visa_risk_assessments (application_id, assessed_at DESC);

CREATE TABLE visa_risk_assessment_factors (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    assessment_id UUID NOT NULL,
    position INTEGER NOT NULL,
    category VARCHAR(40) NOT NULL,
    description VARCHAR(500) NOT NULL,
    severity VARCHAR(10) NOT NULL,
    CONSTRAINT fk_visa_risk_assessment_factors_assessment FOREIGN KEY (assessment_id)
        REFERENCES visa_risk_assessments (id) ON DELETE CASCADE,
    CONSTRAINT uk_visa_risk_assessment_factors_position
        UNIQUE (assessment_id, position),
    CONSTRAINT chk_visa_risk_assessment_factors_severity CHECK (
        severity IN ('LOW', 'MEDIUM', 'HIGH')
    )
);

CREATE INDEX idx_visa_risk_assessment_factors_assessment
    ON visa_risk_assessment_factors (assessment_id);
