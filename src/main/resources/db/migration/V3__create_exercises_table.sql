CREATE TABLE exercises
(
    id           UUID PRIMARY KEY,
    name         VARCHAR(255) NOT NULL,
    muscle_group VARCHAR(50)  NOT NULL,
    equipment    VARCHAR(100) NULL,
    description  VARCHAR(500) NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Exercises are a global, shared catalog (not user- or organization-scoped),
-- reused across every future gym the same way a real product's exercise
-- library is shared reference data, not per-tenant data.
CREATE UNIQUE INDEX ux_exercises_name ON exercises (LOWER(name));
CREATE INDEX ix_exercises_muscle_group ON exercises (muscle_group);
