--liquibase formatted sql

-- Feature 002-client-invitation (specs/002-client-invitation/data-model.md)

--changeset logit:002-client-invitation-1
--comment: Account state; invited accounts have no password until activation
ALTER TABLE user_account
    ADD COLUMN status varchar(16) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN invite_requested_at timestamptz,
    ADD COLUMN activated_at timestamptz;

ALTER TABLE user_account
    ADD CONSTRAINT ck_user_account_status CHECK (status IN ('INVITED', 'ACTIVE'));

ALTER TABLE user_account
    ALTER COLUMN password_hash DROP NOT NULL,
    ALTER COLUMN password_changed_at DROP NOT NULL;

ALTER TABLE user_account
    ADD CONSTRAINT ck_user_account_active_password CHECK (
        status <> 'ACTIVE' OR (password_hash IS NOT NULL AND password_changed_at IS NOT NULL)
    );
--rollback DELETE FROM user_account WHERE status = 'INVITED';
--rollback ALTER TABLE user_account DROP CONSTRAINT ck_user_account_active_password;
--rollback ALTER TABLE user_account ALTER COLUMN password_hash SET NOT NULL, ALTER COLUMN password_changed_at SET NOT NULL;
--rollback ALTER TABLE user_account DROP CONSTRAINT ck_user_account_status;
--rollback ALTER TABLE user_account DROP COLUMN activated_at, DROP COLUMN invite_requested_at, DROP COLUMN status;

--changeset logit:002-client-invitation-2
--comment: Invite tokens
ALTER TABLE auth_token DROP CONSTRAINT ck_auth_token_type;
ALTER TABLE auth_token
    ADD CONSTRAINT ck_auth_token_type CHECK (type IN ('SESSION', 'PASSWORD_RESET', 'INVITE'));
--rollback DELETE FROM auth_token WHERE type = 'INVITE';
--rollback ALTER TABLE auth_token DROP CONSTRAINT ck_auth_token_type;
--rollback ALTER TABLE auth_token ADD CONSTRAINT ck_auth_token_type CHECK (type IN ('SESSION', 'PASSWORD_RESET'));

--changeset logit:002-client-invitation-3
--comment: Invite emails
ALTER TABLE email_log DROP CONSTRAINT ck_email_log_type;
ALTER TABLE email_log
    ADD CONSTRAINT ck_email_log_type CHECK (type IN ('PASSWORD_RESET', 'CLIENT_INVITE'));
--rollback DELETE FROM email_log WHERE type = 'CLIENT_INVITE';
--rollback ALTER TABLE email_log DROP CONSTRAINT ck_email_log_type;
--rollback ALTER TABLE email_log ADD CONSTRAINT ck_email_log_type CHECK (type IN ('PASSWORD_RESET'));

--changeset logit:002-client-invitation-4
--comment: Personal details of a client; health-related values, never logged
CREATE TABLE client_details (
    user_id       uuid         NOT NULL,
    date_of_birth date         NOT NULL,
    height_cm     smallint     NOT NULL,
    weight_kg     numeric(4,1) NOT NULL,
    phone         varchar(16),
    created_at    timestamptz  NOT NULL,
    CONSTRAINT pk_client_details PRIMARY KEY (user_id),
    CONSTRAINT ck_client_details_height CHECK (height_cm BETWEEN 100 AND 250),
    CONSTRAINT ck_client_details_weight CHECK (weight_kg BETWEEN 30.0 AND 300.0),
    CONSTRAINT ck_client_details_phone CHECK (phone IS NULL OR phone ~ '^\+[1-9][0-9]{7,14}$'),
    CONSTRAINT fk_client_details_user FOREIGN KEY (user_id)
        REFERENCES user_account (id) ON DELETE CASCADE
);
--rollback DROP TABLE client_details;
