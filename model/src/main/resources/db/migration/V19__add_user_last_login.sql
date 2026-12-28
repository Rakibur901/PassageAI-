-- F22 platform usage: when a user last signed in, so active users can be counted.
-- Empty for accounts that have not signed in since this column was added.

ALTER TABLE users ADD COLUMN last_login_at TIMESTAMPTZ;

CREATE INDEX idx_users_last_login ON users (last_login_at);
