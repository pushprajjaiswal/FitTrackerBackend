CREATE TABLE meals
(
    id              UUID PRIMARY KEY,
    user_id         UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    organization_id UUID        NULL,
    date            DATE        NOT NULL,
    meal_type       VARCHAR(20) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ux_meals_user_date_type UNIQUE (user_id, date, meal_type)
);

CREATE INDEX ix_meals_user_id_date ON meals (user_id, date);

COMMENT ON COLUMN meals.organization_id IS
    'Reserved for future multi-tenancy, same pattern as users.organization_id. NULL today.';

CREATE TABLE meal_items
(
    id           UUID PRIMARY KEY,
    meal_id      UUID         NOT NULL REFERENCES meals (id) ON DELETE CASCADE,
    food_item_id UUID         NOT NULL REFERENCES food_items (id) ON DELETE RESTRICT,
    -- Snapshot of the food item's nutrition at the moment it was logged.
    -- Editing the catalog later must never silently rewrite someone's
    -- already-logged food history - the same reason an invoice line item
    -- stores the price paid, not a live join to the product's current price.
    name         VARCHAR(255) NOT NULL,
    serving      VARCHAR(100) NOT NULL,
    kcal         INT          NOT NULL,
    protein      INT          NOT NULL,
    carbs        INT          NOT NULL,
    fat          INT          NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_meal_items_meal_id ON meal_items (meal_id);
CREATE INDEX ix_meal_items_food_item_id ON meal_items (food_item_id);
