ALTER TABLE users ADD COLUMN is_admin BOOLEAN NOT NULL DEFAULT false;

UPDATE users
SET is_admin = true
WHERE id = (SELECT id FROM users ORDER BY created_at, id LIMIT 1);

CREATE UNIQUE INDEX users_single_admin ON users (is_admin) WHERE is_admin;
