CREATE TABLE users
(
    id              UUID PRIMARY KEY,
    email           VARCHAR(255) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(255) NOT NULL,
    role            VARCHAR(50)  NOT NULL,
    organization_id UUID         NULL,
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Case-insensitive uniqueness enforced at the database level, not just in application code.
CREATE UNIQUE INDEX ux_users_email ON users (LOWER(email));

-- Unused today (single-tenant), indexed now so the future multi-tenant query pattern
-- (WHERE organization_id = :orgId) is fast from day one instead of needing a migration later.
CREATE INDEX ix_users_organization_id ON users (organization_id);

CREATE INDEX ix_users_role ON users (role);

COMMENT ON COLUMN users.organization_id IS
    'Reserved for future multi-tenancy. NULL today because the platform is single-user. '
    'Will reference organizations(id) once gym multi-tenancy ships; migration is additive '
    '(backfill + NOT NULL + FK), not a redesign.';
