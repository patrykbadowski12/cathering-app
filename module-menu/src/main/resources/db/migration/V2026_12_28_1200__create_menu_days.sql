CREATE TABLE menu_days
(
    id          UUID         NOT NULL,
    tenant_id   UUID         NOT NULL,
    diet_id     UUID         NOT NULL,
    menu_date   DATE         NOT NULL,

    created_on  TIMESTAMPTZ  NOT NULL,
    created_by  VARCHAR(255) NOT NULL,
    modified_on TIMESTAMPTZ,
    modified_by VARCHAR(255),

    CONSTRAINT pk_menu_days PRIMARY KEY (id),
    CONSTRAINT uq_menu_days_tenant_id_diet_id_menu_date UNIQUE (tenant_id, diet_id, menu_date)
);

CREATE TABLE menu_day_meals
(
    menu_day_id UUID         NOT NULL,
    meal_type   VARCHAR(30)  NOT NULL,
    name        VARCHAR(200) NOT NULL,
    kcal        INTEGER      NOT NULL,
    vegetarian  BOOLEAN      NOT NULL,

    CONSTRAINT pk_menu_day_meals PRIMARY KEY (menu_day_id, meal_type),
    CONSTRAINT fk_menu_day_meals_menu_day FOREIGN KEY (menu_day_id) REFERENCES menu_days (id) ON DELETE CASCADE,
    CONSTRAINT ck_menu_day_meals_meal_type
        CHECK (meal_type IN ('BREAKFAST', 'SECOND_BREAKFAST', 'LUNCH', 'AFTERNOON_SNACK', 'DINNER')),
    CONSTRAINT ck_menu_day_meals_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_menu_day_meals_kcal_positive CHECK (kcal > 0)
);
