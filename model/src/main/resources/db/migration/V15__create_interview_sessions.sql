-- F15 Mock Visa Interview: per-application interview sessions and their
-- ordered transcript. Each message belongs to one session and carries its
-- sequence, speaker and content so the transcript can be replayed and sent to
-- the AI service without reconstructing state anywhere else.

CREATE TABLE interview_sessions (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL,
    started_at TIMESTAMPTZ NOT NULL,
    ended_at TIMESTAMPTZ NULL,
    overall_score INTEGER NULL,
    feedback TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_interview_sessions_application FOREIGN KEY (application_id)
        REFERENCES applications (id) ON DELETE CASCADE,
    CONSTRAINT chk_interview_sessions_status CHECK (
        status IN ('IN_PROGRESS', 'COMPLETED')
    ),
    CONSTRAINT chk_interview_sessions_overall_score CHECK (
        overall_score BETWEEN 0 AND 100
    )
);

CREATE INDEX idx_interview_sessions_application_started
    ON interview_sessions (application_id, started_at DESC);

CREATE TABLE interview_messages (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL,
    sequence INTEGER NOT NULL,
    speaker VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    feedback TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_interview_messages_session FOREIGN KEY (session_id)
        REFERENCES interview_sessions (id) ON DELETE CASCADE,
    CONSTRAINT uk_interview_messages_session_sequence UNIQUE (session_id, sequence),
    CONSTRAINT chk_interview_messages_sequence CHECK (sequence >= 0),
    CONSTRAINT chk_interview_messages_speaker CHECK (
        speaker IN ('INTERVIEWER', 'APPLICANT')
    )
);

CREATE INDEX idx_interview_messages_session
    ON interview_messages (session_id);
