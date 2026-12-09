CREATE TABLE users (
    id UUID PRIMARY KEY,
    login VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT users_login_format CHECK (login ~ '^[a-z0-9][a-z0-9._@-]{2,119}$'),
    CONSTRAINT users_password_hash_not_empty CHECK (length(password_hash) > 0)
);
