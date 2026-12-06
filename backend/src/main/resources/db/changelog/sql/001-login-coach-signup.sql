--liquibase formatted sql

-- Feature 001-login-coach-signup (specs/001-login-coach-signup/data-model.md)

--changeset logit:001-login-coach-signup-1
--comment: Role code list
CREATE TABLE user_role (
    id   uuid        NOT NULL,
    name varchar(32) NOT NULL,
    CONSTRAINT pk_user_role PRIMARY KEY (id),
    CONSTRAINT uq_user_role_name UNIQUE (name)
);

INSERT INTO user_role (id, name) VALUES
    ('00000000-0000-4000-8000-000000000001', 'COACH'),
    ('00000000-0000-4000-8000-000000000002', 'CLIENT');
--rollback DROP TABLE user_role;

--changeset logit:001-login-coach-signup-2
--comment: User accounts; coach_id = id for a coach with own training
CREATE TABLE user_account (
    id                  uuid         NOT NULL,
    email               varchar(254) NOT NULL,
    password_hash       varchar(255) NOT NULL,
    first_name          varchar(100) NOT NULL,
    last_name           varchar(100) NOT NULL,
    role_id             uuid,
    coach_id            uuid,
    created_at          timestamptz  NOT NULL,
    password_changed_at timestamptz  NOT NULL,
    CONSTRAINT pk_user_account PRIMARY KEY (id),
    CONSTRAINT uq_user_account_email UNIQUE (email),
    CONSTRAINT ck_user_account_first_name CHECK (length(btrim(first_name)) > 0),
    CONSTRAINT ck_user_account_last_name CHECK (length(btrim(last_name)) > 0),
    CONSTRAINT fk_user_account_role FOREIGN KEY (role_id)
        REFERENCES user_role (id) ON DELETE SET NULL,
    CONSTRAINT fk_user_account_coach FOREIGN KEY (coach_id)
        REFERENCES user_account (id) ON DELETE SET NULL
);

CREATE INDEX ix_user_account_coach_id ON user_account (coach_id);
--rollback DROP TABLE user_account;

--changeset logit:001-login-coach-signup-3
--comment: Session and password reset tokens (only SHA-256 hashes are stored)
CREATE TABLE auth_token (
    id         uuid        NOT NULL,
    user_id    uuid        NOT NULL,
    type       varchar(32) NOT NULL,
    token_hash char(64)    NOT NULL,
    created_at timestamptz NOT NULL,
    expires_at timestamptz NOT NULL,
    used_at    timestamptz,
    revoked_at timestamptz,
    CONSTRAINT pk_auth_token PRIMARY KEY (id),
    CONSTRAINT uq_auth_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_auth_token_type CHECK (type IN ('SESSION', 'PASSWORD_RESET')),
    CONSTRAINT fk_auth_token_user FOREIGN KEY (user_id)
        REFERENCES user_account (id) ON DELETE CASCADE
);

CREATE INDEX ix_auth_token_user_type ON auth_token (user_id, type);
--rollback DROP TABLE auth_token;

--changeset logit:001-login-coach-signup-4
--comment: Consent to the Terms of Use and Privacy Policy (append-only)
CREATE TABLE terms_consent (
    id            uuid        NOT NULL,
    user_id       uuid        NOT NULL,
    terms_version varchar(32) NOT NULL,
    consented_at  timestamptz NOT NULL,
    CONSTRAINT pk_terms_consent PRIMARY KEY (id),
    CONSTRAINT fk_terms_consent_user FOREIGN KEY (user_id)
        REFERENCES user_account (id) ON DELETE CASCADE
);

CREATE INDEX ix_terms_consent_user_id ON terms_consent (user_id);
--rollback DROP TABLE terms_consent;

--changeset logit:001-login-coach-signup-5
--comment: Brute-force protection keyed by normalized email, independent of account existence
CREATE TABLE login_throttle (
    email             varchar(254) NOT NULL,
    failed_count      integer      NOT NULL,
    window_started_at timestamptz  NOT NULL,
    locked_until      timestamptz,
    CONSTRAINT pk_login_throttle PRIMARY KEY (email)
);
--rollback DROP TABLE login_throttle;

--changeset logit:001-login-coach-signup-6
--comment: Log of sent emails, metadata only (FR-021a); never contains links, tokens or bodies
CREATE TABLE email_log (
    id         uuid         NOT NULL,
    user_id    uuid         NOT NULL,
    recipient  varchar(254) NOT NULL,
    type       varchar(32)  NOT NULL,
    status     varchar(16)  NOT NULL,
    error      varchar(500),
    created_at timestamptz  NOT NULL,
    sent_at    timestamptz,
    CONSTRAINT pk_email_log PRIMARY KEY (id),
    CONSTRAINT ck_email_log_type CHECK (type IN ('PASSWORD_RESET')),
    CONSTRAINT ck_email_log_status CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    CONSTRAINT fk_email_log_user FOREIGN KEY (user_id)
        REFERENCES user_account (id) ON DELETE CASCADE
);

CREATE INDEX ix_email_log_user_id ON email_log (user_id);
CREATE INDEX ix_email_log_created_at ON email_log (created_at);
--rollback DROP TABLE email_log;

--changeset logit:001-login-coach-signup-7
--comment: The explicit consent to the processing of health data, given together with confirming the Privacy Policy
ALTER TABLE terms_consent ADD COLUMN health_data_consent boolean NOT NULL DEFAULT false;
--rollback ALTER TABLE terms_consent DROP COLUMN health_data_consent;
