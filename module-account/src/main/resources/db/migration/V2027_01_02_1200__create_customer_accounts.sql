CREATE TABLE customer_accounts
(
    id               UUID         NOT NULL,
    tenant_id        UUID         NOT NULL,
    email            VARCHAR(254) NOT NULL,
    full_name        VARCHAR(100) NOT NULL,
    phone            VARCHAR(16)  NOT NULL,
    street           VARCHAR(100),
    building_number  VARCHAR(10),
    apartment_number VARCHAR(10),
    postal_code      VARCHAR(6),
    city             VARCHAR(60),
    delivery_notes   VARCHAR(500),
    status           VARCHAR(20)  NOT NULL,
    version          BIGINT       NOT NULL,

    created_on       TIMESTAMPTZ  NOT NULL,
    created_by       VARCHAR(255) NOT NULL,
    modified_on      TIMESTAMPTZ,
    modified_by      VARCHAR(255),

    CONSTRAINT pk_customer_accounts PRIMARY KEY (id),
    CONSTRAINT uq_customer_accounts_tenant_id_email UNIQUE (tenant_id, email),
    CONSTRAINT ck_customer_accounts_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT ck_customer_accounts_status CHECK (status IN ('INACTIVE', 'ACTIVE')),
    CONSTRAINT ck_customer_accounts_address_complete CHECK (
        (street IS NULL AND building_number IS NULL AND postal_code IS NULL AND city IS NULL
            AND apartment_number IS NULL AND delivery_notes IS NULL)
        OR (street IS NOT NULL AND building_number IS NOT NULL AND postal_code IS NOT NULL AND city IS NOT NULL)
    )
);

CREATE TABLE household_members
(
    id                  UUID         NOT NULL,
    customer_account_id UUID         NOT NULL,
    name                VARCHAR(50)  NOT NULL,

    created_on          TIMESTAMPTZ  NOT NULL,
    created_by          VARCHAR(255) NOT NULL,
    modified_on         TIMESTAMPTZ,
    modified_by         VARCHAR(255),

    CONSTRAINT pk_household_members PRIMARY KEY (id),
    CONSTRAINT fk_household_members_customer_account FOREIGN KEY (customer_account_id)
        REFERENCES customer_accounts (id)
);

CREATE INDEX ix_household_members_customer_account_id ON household_members (customer_account_id);

ALTER TABLE account_activations DROP CONSTRAINT ck_account_activations_account_type;
ALTER TABLE account_activations
    ADD CONSTRAINT ck_account_activations_account_type CHECK (account_type IN ('TEAM_MEMBER', 'CUSTOMER'));

ALTER TABLE login_codes DROP CONSTRAINT ck_login_codes_account_type;
ALTER TABLE login_codes
    ADD CONSTRAINT ck_login_codes_account_type CHECK (account_type IN ('TEAM_MEMBER', 'CUSTOMER'));
