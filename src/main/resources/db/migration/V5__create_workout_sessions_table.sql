CREATE TABLE workout_sessions
(
    id                  UUID PRIMARY KEY,
    user_id             UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    organization_id     UUID        NULL,
    workout_plan_day_id UUID        NULL REFERENCES workout_plan_days (id) ON DELETE SET NULL,
    status              VARCHAR(20) NOT NULL,
    started_at          TIMESTAMPTZ NOT NULL,
    finished_at         TIMESTAMPTZ NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_workout_sessions_user_id ON workout_sessions (user_id);
CREATE INDEX ix_workout_sessions_organization_id ON workout_sessions (organization_id);

-- A user can only ever have one ACTIVE session at a time; enforced here
-- rather than only in application code so a race between two requests
-- cannot create two concurrent sessions.
CREATE UNIQUE INDEX ux_workout_sessions_one_active_per_user
    ON workout_sessions (user_id)
    WHERE status = 'ACTIVE';

CREATE TABLE set_logs
(
    id                 UUID PRIMARY KEY,
    workout_session_id UUID          NOT NULL REFERENCES workout_sessions (id) ON DELETE CASCADE,
    exercise_id        UUID          NOT NULL REFERENCES exercises (id) ON DELETE RESTRICT,
    set_index          INT           NOT NULL,
    weight             NUMERIC(6, 2) NOT NULL,
    reps               INT           NOT NULL,
    completed          BOOLEAN       NOT NULL DEFAULT FALSE,
    logged_at          TIMESTAMPTZ   NULL,
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX ix_set_logs_session_id ON set_logs (workout_session_id);

-- Powers the "last session" progressive-overload lookup: most recent
-- completed set for a given exercise, scoped to the session's owner.
CREATE INDEX ix_set_logs_exercise_completed_logged_at
    ON set_logs (exercise_id, completed, logged_at DESC);
