CREATE TABLE food_items
(
    id         UUID PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    serving    VARCHAR(100) NOT NULL,
    kcal       INT          NOT NULL,
    protein    INT          NOT NULL,
    carbs      INT          NOT NULL,
    fat        INT          NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Global catalog, same shared-reference pattern as exercises: not user- or
-- organization-scoped.
CREATE UNIQUE INDEX ux_food_items_name ON food_items (LOWER(name));
