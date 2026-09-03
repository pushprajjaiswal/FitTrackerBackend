CREATE TABLE workout_plans
(
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    organization_id UUID         NULL,
    name            VARCHAR(255) NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_workout_plans_user_id ON workout_plans (user_id);
CREATE INDEX ix_workout_plans_organization_id ON workout_plans (organization_id);

COMMENT ON COLUMN workout_plans.organization_id IS
    'Reserved for future multi-tenancy, same pattern as users.organization_id. NULL today.';

CREATE TABLE workout_plan_days
(
    id             UUID PRIMARY KEY,
    workout_plan_id UUID        NOT NULL REFERENCES workout_plans (id) ON DELETE CASCADE,
    day_of_week    VARCHAR(20)  NOT NULL,
    is_rest_day    BOOLEAN      NOT NULL DEFAULT FALSE,
    label          VARCHAR(255) NULL,
    sub_label      VARCHAR(255) NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ux_workout_plan_days_plan_day UNIQUE (workout_plan_id, day_of_week)
);

CREATE INDEX ix_workout_plan_days_plan_id ON workout_plan_days (workout_plan_id);

CREATE TABLE workout_plan_day_exercises
(
    id                  UUID PRIMARY KEY,
    workout_plan_day_id UUID          NOT NULL REFERENCES workout_plan_days (id) ON DELETE CASCADE,
    exercise_id         UUID          NOT NULL REFERENCES exercises (id) ON DELETE RESTRICT,
    order_index         INT           NOT NULL,
    target_sets         INT           NOT NULL,
    target_reps         INT           NOT NULL,
    start_weight        NUMERIC(6, 2) NOT NULL,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX ix_workout_plan_day_exercises_day_id ON workout_plan_day_exercises (workout_plan_day_id);
CREATE INDEX ix_workout_plan_day_exercises_exercise_id ON workout_plan_day_exercises (exercise_id);
