-- Opt-in weekly email deadline digest preference on users.
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS weekly_digest_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS last_digest_sent_at TIMESTAMPTZ;
