CREATE TABLE weight_logs
(
    id              UUID          PRIMARY KEY,
    user_id         UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    organization_id UUID          NULL,
    logged_on       DATE          NOT NULL,
    weight_kg       NUMERIC(5, 2) NOT NULL,
    note            VARCHAR(255)  NULL,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    -- One reading per person per day. Weighing yourself twice in a morning
    -- should correct the day's entry, not create a second data point that
    -- would put two values at the same x on every trend chart. The service
    -- relies on this constraint to make logging idempotent, exactly as
    -- meals rely on ux_meals_user_date_type.
    CONSTRAINT ux_weight_logs_user_logged_on UNIQUE (user_id, logged_on)
);

-- Every read is "this user's readings over a date range", ordered by date -
-- so the index leads with user_id and carries logged_on.
CREATE INDEX ix_weight_logs_user_id_logged_on ON weight_logs (user_id, logged_on DESC);

CREATE INDEX ix_weight_logs_organization_id ON weight_logs (organization_id);

COMMENT ON COLUMN weight_logs.organization_id IS
    'Reserved for future multi-tenancy, same pattern as users.organization_id. NULL today.';

COMMENT ON COLUMN weight_logs.weight_kg IS
    'Always kilograms. Display units are a client-side preference; storing one '
    'canonical unit keeps trend maths and future analytics free of conversion bugs.';
