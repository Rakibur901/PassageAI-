-- Track last password change so previously issued JWTs are revoked immediately
-- whenever a user changes or resets their password.

ALTER TABLE users ADD COLUMN password_changed_at TIMESTAMPTZ;
