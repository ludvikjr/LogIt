--liquibase formatted sql

-- Feature 006-workout-logging (specs/006-workout-logging/data-model.md). Logs are separate from the
-- plan (constitution II): they copy the prescription and reference plan rows that may be deleted
-- without foreign keys.

--changeset logit:006-workout-logging-1
--comment: Performed workouts with the check-in (health data)
CREATE TABLE workout_log (
    id               uuid         NOT NULL,
    client_id        uuid         NOT NULL,
    block_id         uuid         NOT NULL,
    workout_id       uuid         NOT NULL,
    week_number      smallint     NOT NULL,
    log_date         date         NOT NULL,
    started_at       timestamptz  NOT NULL,
    finished_at      timestamptz  NOT NULL,
    duration_seconds integer      NOT NULL,
    duration_manual  boolean      NOT NULL,
    logged_by        uuid         NOT NULL,
    logged_by_coach  boolean      NOT NULL,
    sleep_hours      numeric(3,1) NOT NULL,
    pain             varchar(500),
    other_factors    varchar(500),
    created_at       timestamptz  NOT NULL,
    CONSTRAINT pk_workout_log PRIMARY KEY (id),
    CONSTRAINT fk_workout_log_client FOREIGN KEY (client_id) REFERENCES user_account (id) ON DELETE CASCADE,
    CONSTRAINT fk_workout_log_block FOREIGN KEY (block_id) REFERENCES training_block (id) ON DELETE CASCADE,
    CONSTRAINT fk_workout_log_workout FOREIGN KEY (workout_id) REFERENCES workout (id) ON DELETE CASCADE,
    CONSTRAINT fk_workout_log_logged_by FOREIGN KEY (logged_by) REFERENCES user_account (id),
    CONSTRAINT uq_workout_log_week UNIQUE (workout_id, week_number),
    CONSTRAINT ck_workout_log_week CHECK (week_number BETWEEN 1 AND 16),
    CONSTRAINT ck_workout_log_times CHECK (finished_at >= started_at),
    CONSTRAINT ck_workout_log_duration CHECK (duration_seconds BETWEEN 60 AND 43200),
    CONSTRAINT ck_workout_log_sleep CHECK (sleep_hours BETWEEN 0 AND 24)
);

CREATE INDEX ix_workout_log_client_date ON workout_log (client_id, log_date DESC);
CREATE INDEX ix_workout_log_block ON workout_log (block_id);
--rollback DROP TABLE workout_log;

--changeset logit:006-workout-logging-2
--comment: Exercises of a log with the copy of their prescription, swaps and feedback
CREATE TABLE workout_log_exercise (
    id                   uuid         NOT NULL,
    log_id               uuid         NOT NULL,
    position             smallint     NOT NULL,
    planned_exercise_id  uuid,
    superset_key         uuid,
    superset_rounds      smallint,
    original_exercise_id uuid         NOT NULL,
    exercise_id          uuid         NOT NULL,
    swapped              boolean      NOT NULL,
    sets                 smallint     NOT NULL,
    unit                 varchar(4)   NOT NULL,
    amount_min           numeric(7,2) NOT NULL,
    amount_max           numeric(7,2),
    rpe_min              smallint,
    rpe_max              smallint,
    weight_kg            numeric(5,1),
    weight_mode          varchar(4),
    note                 varchar(500),
    feedback_comment     varchar(1000),
    actual_rpe           smallint,
    CONSTRAINT pk_workout_log_exercise PRIMARY KEY (id),
    CONSTRAINT fk_workout_log_exercise_log FOREIGN KEY (log_id) REFERENCES workout_log (id) ON DELETE CASCADE,
    CONSTRAINT fk_workout_log_exercise_original FOREIGN KEY (original_exercise_id) REFERENCES exercise (id),
    CONSTRAINT fk_workout_log_exercise_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id),
    CONSTRAINT uq_workout_log_exercise_position UNIQUE (log_id, position),
    CONSTRAINT ck_workout_log_exercise_rounds CHECK (
        (superset_key IS NULL AND superset_rounds IS NULL) OR superset_rounds BETWEEN 1 AND 20
    ),
    CONSTRAINT ck_workout_log_exercise_swap CHECK (swapped = (exercise_id <> original_exercise_id)),
    CONSTRAINT ck_workout_log_exercise_sets CHECK (sets BETWEEN 1 AND 20),
    CONSTRAINT ck_workout_log_exercise_unit CHECK (unit IN ('REPS', 'S', 'MIN', 'M', 'KM', 'KCAL')),
    CONSTRAINT ck_workout_log_exercise_amount CHECK (amount_min > 0 AND (amount_max IS NULL OR amount_max > amount_min)),
    CONSTRAINT ck_workout_log_exercise_weight CHECK (
        (weight_kg IS NULL AND weight_mode IS NULL)
        OR (weight_kg BETWEEN 0 AND 999.9 AND weight_mode IN ('GOAL', 'CAP'))
    ),
    CONSTRAINT ck_workout_log_exercise_actual_rpe CHECK (actual_rpe IS NULL OR actual_rpe BETWEEN 1 AND 10)
);

CREATE TABLE workout_log_set (
    log_exercise_id uuid         NOT NULL,
    set_number      smallint     NOT NULL,
    amount          numeric(7,2) NOT NULL,
    weight_kg       numeric(5,1),
    CONSTRAINT pk_workout_log_set PRIMARY KEY (log_exercise_id, set_number),
    CONSTRAINT fk_workout_log_set_exercise FOREIGN KEY (log_exercise_id) REFERENCES workout_log_exercise (id) ON DELETE CASCADE,
    CONSTRAINT ck_workout_log_set_number CHECK (set_number BETWEEN 1 AND 20),
    CONSTRAINT ck_workout_log_set_amount CHECK (amount > 0),
    CONSTRAINT ck_workout_log_set_weight CHECK (weight_kg IS NULL OR weight_kg BETWEEN 0 AND 999.9)
);
--rollback DROP TABLE workout_log_set;
--rollback DROP TABLE workout_log_exercise;

--changeset logit:006-workout-logging-3
--comment: Requests of clients to change an exercise in the plan (answered in UC05)
CREATE TABLE change_request (
    id                   uuid         NOT NULL,
    client_id            uuid         NOT NULL,
    coach_id             uuid         NOT NULL,
    block_id             uuid         NOT NULL,
    workout_id           uuid         NOT NULL,
    planned_exercise_id  uuid,
    original_exercise_id uuid         NOT NULL,
    proposed_exercise_id uuid         NOT NULL,
    reason               varchar(500) NOT NULL,
    status               varchar(16)  NOT NULL,
    created_at           timestamptz  NOT NULL,
    CONSTRAINT pk_change_request PRIMARY KEY (id),
    CONSTRAINT fk_change_request_client FOREIGN KEY (client_id) REFERENCES user_account (id) ON DELETE CASCADE,
    CONSTRAINT fk_change_request_coach FOREIGN KEY (coach_id) REFERENCES user_account (id),
    CONSTRAINT fk_change_request_block FOREIGN KEY (block_id) REFERENCES training_block (id) ON DELETE CASCADE,
    CONSTRAINT fk_change_request_workout FOREIGN KEY (workout_id) REFERENCES workout (id) ON DELETE CASCADE,
    CONSTRAINT fk_change_request_original FOREIGN KEY (original_exercise_id) REFERENCES exercise (id),
    CONSTRAINT fk_change_request_proposed FOREIGN KEY (proposed_exercise_id) REFERENCES exercise (id),
    CONSTRAINT ck_change_request_reason CHECK (length(btrim(reason)) > 0),
    CONSTRAINT ck_change_request_exercises CHECK (proposed_exercise_id <> original_exercise_id),
    CONSTRAINT ck_change_request_status CHECK (status IN ('PENDING'))
);

CREATE INDEX ix_change_request_coach ON change_request (coach_id, created_at DESC);
--rollback DROP TABLE change_request;

--changeset logit:006-workout-logging-4
--comment: The pre-workout check-in can be skipped, so the hours of sleep are optional
ALTER TABLE workout_log ALTER COLUMN sleep_hours DROP NOT NULL;
--rollback ALTER TABLE workout_log ALTER COLUMN sleep_hours SET NOT NULL;
