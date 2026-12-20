-- F8 Automated Reminders: in-app reminders generated for upcoming tasks.
-- A reminder always belongs to a user and may point at the task that caused it.
-- Appointments are not part of this sprint, so that link is added with F17.

CREATE TABLE reminders (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    task_id UUID,
    message VARCHAR(500) NOT NULL,
    remind_at TIMESTAMPTZ NOT NULL,
    channel VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reminders_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_reminders_task FOREIGN KEY (task_id)
        REFERENCES tasks (id) ON DELETE CASCADE,
    CONSTRAINT uk_reminders_task_remind_at UNIQUE (task_id, remind_at),
    CONSTRAINT chk_reminders_channel CHECK (channel IN ('IN_APP', 'EMAIL')),
    CONSTRAINT chk_reminders_status CHECK (status IN ('PENDING', 'SENT', 'DISMISSED'))
);

CREATE INDEX idx_reminders_user_status ON reminders (user_id, status);
CREATE INDEX idx_reminders_status_remind_at ON reminders (status, remind_at);
