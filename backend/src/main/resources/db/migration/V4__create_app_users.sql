CREATE TABLE app_users (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    username VARCHAR(50) NOT NULL,
    password_hash TEXT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,

    CONSTRAINT uk_app_users_username UNIQUE (username),

    CONSTRAINT ck_app_users_name
        CHECK (length(btrim(name)) > 0),

    CONSTRAINT ck_app_users_username
        CHECK (username ~ '^[a-z0-9._-]{3,50}$'),

    CONSTRAINT ck_app_users_password_hash
        CHECK (length(btrim(password_hash)) > 0)
);
