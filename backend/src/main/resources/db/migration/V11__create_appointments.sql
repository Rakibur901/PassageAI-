-- F17 Appointment Management: real-world appointments attached to one
-- application (embassy interview, biometrics, language test, medical,
-- university interview, other). Cancelling keeps the row and moves the status,
-- so the applicant still sees that they cancelled it.
--
-- V9 created `reminders` without the appointment link on purpose; F17 adds it
-- here. The guards make this file safe to replay on a database that already has
-- part of it (see docs/database-migrations.md).

CREATE TABLE appointments (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(180) NOT NULL,
    location VARCHAR(200),
    scheduled_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL,
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_appointments_application FOREIGN KEY (application_id)
        REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT chk_appointments_type CHECK (
        type IN (
            'EMBASSY', 'BIOMETRICS', 'LANGUAGE_TEST', 'MEDICAL',
            'UNIVERSITY_INTERVIEW', 'OTHER'
        )
    ),
    CONSTRAINT chk_appointments_status CHECK (
        status IN ('SCHEDULED', 'COMPLETED', 'CANCELLED')
    )
);

CREATE INDEX idx_appointments_application_scheduled
    ON appointments (application_id, scheduled_at);

CREATE INDEX idx_appointments_status_scheduled
    ON appointments (status, scheduled_at);

ALTER TABLE reminders ADD COLUMN IF NOT EXISTS appointment_id UUID;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_reminders_appointment'
    ) THEN
        ALTER TABLE reminders
            ADD CONSTRAINT fk_reminders_appointment FOREIGN KEY (appointment_id)
                REFERENCES appointments (id) ON DELETE CASCADE;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_reminders_appointment
    ON reminders (appointment_id);
