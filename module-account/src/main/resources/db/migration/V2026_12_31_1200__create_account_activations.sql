CREATE TABLE account_activations
(
    id           UUID         NOT NULL,
    tenant_id    UUID         NOT NULL,
    account_type VARCHAR(20)  NOT NULL,
    account_id   UUID         NOT NULL,
    token_hash   VARCHAR(64)  NOT NULL,
    expires_at   TIMESTAMPTZ  NOT NULL,
    used_at      TIMESTAMPTZ,
    revoked_at   TIMESTAMPTZ,

    created_on   TIMESTAMPTZ  NOT NULL,
    created_by   VARCHAR(255) NOT NULL,
    modified_on  TIMESTAMPTZ,
    modified_by  VARCHAR(255),

    CONSTRAINT pk_account_activations PRIMARY KEY (id),
    CONSTRAINT uq_account_activations_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_account_activations_account_type CHECK (account_type IN ('TEAM_MEMBER'))
);

CREATE INDEX ix_account_activations_account ON account_activations (tenant_id, account_type, account_id);
