-- Time (UTC) of the last password change. Tokens issued before it are rejected.
ALTER TABLE users ADD COLUMN password_changed_at DATETIME(6) NULL;
