-- F12 Relocation Cost Estimation: one financial plan per application. The
-- plan stores the applicant's estimated cost lines and funding already arranged
-- so F13 can assess proof of funds without another migration. All money is in
-- one currency; totals and gaps are calculated by the backend, never stored.

CREATE TABLE financial_plans (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL,
    currency VARCHAR(3) NOT NULL,
    duration_years INTEGER NOT NULL,
    tuition_per_year NUMERIC(14, 2) NOT NULL DEFAULT 0,
    accommodation NUMERIC(14, 2) NOT NULL DEFAULT 0,
    transportation NUMERIC(14, 2) NOT NULL DEFAULT 0,
    living_cost NUMERIC(14, 2) NOT NULL DEFAULT 0,
    insurance NUMERIC(14, 2) NOT NULL DEFAULT 0,
    visa_fees NUMERIC(14, 2) NOT NULL DEFAULT 0,
    other_costs NUMERIC(14, 2) NOT NULL DEFAULT 0,
    available_funds NUMERIC(14, 2) NOT NULL DEFAULT 0,
    scholarship_amount NUMERIC(14, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_financial_plans_application FOREIGN KEY (application_id)
        REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT uk_financial_plans_application UNIQUE (application_id),
    CONSTRAINT chk_financial_plans_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT chk_financial_plans_duration CHECK (
        duration_years >= 1 AND duration_years <= 20
    ),
    CONSTRAINT chk_financial_plans_amounts CHECK (
        tuition_per_year >= 0
        AND accommodation >= 0
        AND transportation >= 0
        AND living_cost >= 0
        AND insurance >= 0
        AND visa_fees >= 0
        AND other_costs >= 0
        AND available_funds >= 0
        AND scholarship_amount >= 0
    )
);

CREATE INDEX idx_financial_plans_application ON financial_plans (application_id);
