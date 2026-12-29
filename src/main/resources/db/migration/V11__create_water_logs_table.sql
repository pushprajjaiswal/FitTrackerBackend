CREATE TABLE water_logs
(
    id              UUID        PRIMARY KEY,
    user_id         UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    organization_id UUID        NULL,
    logged_on       DATE        NOT NULL,
    amount_ml       INT         NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),

    -- Append-only, unlike weight_logs: a day is many drinks, not one reading.
    -- That is what makes "remove" unambiguous - you delete the glass you
    -- added by mistake, rather than guessing what to subtract from a total.
    CONSTRAINT ck_water_logs_amount_positive CHECK (amount_ml > 0)
);

-- Every read is "this user's entries for a day" or "...across a range",
-- and the range read groups by logged_on.
CREATE INDEX ix_water_logs_user_id_logged_on ON water_logs (user_id, logged_on);

CREATE INDEX ix_water_logs_organization_id ON water_logs (organization_id);

COMMENT ON COLUMN water_logs.organization_id IS
    'Reserved for future multi-tenancy, same pattern as users.organization_id. NULL today.';

COMMENT ON COLUMN water_logs.amount_ml IS
    'Always millilitres. Display units (cups, fl oz) are a client preference; one '
    'canonical unit keeps totals and goal comparisons free of conversion drift.';

-- A daily total means nothing without something to measure it against, so the
-- goal lives with the user. When a real preferences table arrives this column
-- moves into it; until then users is where per-user settings belong.
ALTER TABLE users
    ADD COLUMN daily_water_goal_ml INT NOT NULL DEFAULT 3000;

COMMENT ON COLUMN users.daily_water_goal_ml IS
    'Per-user hydration target in millilitres. Defaults to 3000 so the progress '
    'ring is meaningful before the user has ever visited settings.';
