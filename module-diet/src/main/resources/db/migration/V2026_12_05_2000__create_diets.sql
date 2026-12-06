CREATE TABLE diets
(
    id          UUID          NOT NULL,
    tenant_id   UUID          NOT NULL,
    name        VARCHAR(200)  NOT NULL,
    slug        VARCHAR(200)  NOT NULL,
    description VARCHAR(2000) NOT NULL,
    state       VARCHAR(20)  NOT NULL,

    created_on  TIMESTAMPTZ   NOT NULL,
    created_by  VARCHAR(255)  NOT NULL,
    modified_on TIMESTAMPTZ,
    modified_by VARCHAR(255),

    CONSTRAINT pk_diets PRIMARY KEY (id),
    CONSTRAINT ck_diets_state CHECK (state IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_diets_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_diets_description_not_blank CHECK (btrim(description) <> ''),
    CONSTRAINT uq_diets_tenant_id_slug UNIQUE (tenant_id, slug)
);

CREATE TABLE diet_variants(
    id          UUID         NOT NULL,
    diet_id     UUID         NOT NULL,
    kcal        INTEGER      NOT NULL,
    price       BIGINT       NOT NULL,
    state       VARCHAR(20) NOT NULL,

    created_on  TIMESTAMPTZ  NOT NULL,
    created_by  VARCHAR(255) NOT NULL,
    modified_on TIMESTAMPTZ,
    modified_by VARCHAR(255),

    CONSTRAINT pk_diet_variants PRIMARY KEY (id),
    CONSTRAINT ck_diet_variants_kcal_positive CHECK (kcal > 0),
    CONSTRAINT ck_diet_variants_price_positive CHECK (price > 0),
    CONSTRAINT ck_diet_variants_state CHECK (state IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT fk_diet_variants_diet FOREIGN KEY (diet_id) REFERENCES diets(id),
    CONSTRAINT uq_diet_variants_diet_id_kcal UNIQUE (diet_id, kcal)
);
