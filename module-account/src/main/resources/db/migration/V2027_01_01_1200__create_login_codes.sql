CREATE TABLE login_codes
(
    id              UUID         NOT NULL,
    tenant_id       UUID         NOT NULL,
    account_type    VARCHAR(20)  NOT NULL,
    account_id      UUID         NOT NULL,
    code_hash       VARCHAR(64)  NOT NULL,
    issued_at       TIMESTAMPTZ  NOT NULL,
    expires_at      TIMESTAMPTZ  NOT NULL,
    failed_attempts INTEGER      NOT NULL,
    used_at         TIMESTAMPTZ,
    revoked_at      TIMESTAMPTZ,

    created_on      TIMESTAMPTZ  NOT NULL,
    created_by      VARCHAR(255) NOT NULL,
    modified_on     TIMESTAMPTZ,
    modified_by     VARCHAR(255),

    CONSTRAINT pk_login_codes PRIMARY KEY (id),
    CONSTRAINT ck_login_codes_account_type CHECK (account_type IN ('TEAM_MEMBER')),
    CONSTRAINT ck_login_codes_failed_attempts CHECK (failed_attempts >= 0)
);

CREATE INDEX ix_login_codes_account ON login_codes (tenant_id, account_type, account_id, issued_at DESC);
