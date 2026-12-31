CREATE TABLE teams
(
    id          UUID         NOT NULL,
    tenant_id   UUID         NOT NULL,
    version     BIGINT       NOT NULL,

    created_on  TIMESTAMPTZ  NOT NULL,
    created_by  VARCHAR(255) NOT NULL,
    modified_on TIMESTAMPTZ,
    modified_by VARCHAR(255),

    CONSTRAINT pk_teams PRIMARY KEY (id),
    CONSTRAINT uq_teams_tenant_id UNIQUE (tenant_id)
);

CREATE TABLE team_members
(
    id          UUID         NOT NULL,
    team_id     UUID         NOT NULL,
    email       VARCHAR(254) NOT NULL,
    role        VARCHAR(20)  NOT NULL,
    status      VARCHAR(20)  NOT NULL,

    created_on  TIMESTAMPTZ  NOT NULL,
    created_by  VARCHAR(255) NOT NULL,
    modified_on TIMESTAMPTZ,
    modified_by VARCHAR(255),

    CONSTRAINT pk_team_members PRIMARY KEY (id),
    CONSTRAINT fk_team_members_team FOREIGN KEY (team_id) REFERENCES teams (id),
    CONSTRAINT uq_team_members_team_id_email UNIQUE (team_id, email),
    CONSTRAINT ck_team_members_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT ck_team_members_role CHECK (role IN ('OWNER', 'STAFF')),
    CONSTRAINT ck_team_members_status CHECK (status IN ('INVITED', 'ACTIVE', 'DISABLED'))
);
