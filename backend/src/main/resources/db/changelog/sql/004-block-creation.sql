--liquibase formatted sql

-- Feature 004-block-creation (specs/004-block-creation/data-model.md). The content of the exercise
-- library is a data insert in db/changelog/data/004-block-creation.sql (context "data").

--changeset logit:004-block-creation-1
--comment: Exercise library; filled by the data changelog
CREATE TABLE exercise (
    id        uuid         NOT NULL,
    name      varchar(100) NOT NULL,
    type      varchar(16)  NOT NULL,
    equipment varchar(40)  NOT NULL,
    muscles   varchar(100) NOT NULL,
    CONSTRAINT pk_exercise PRIMARY KEY (id),
    CONSTRAINT uq_exercise_name UNIQUE (name),
    CONSTRAINT ck_exercise_name CHECK (length(btrim(name)) > 0),
    CONSTRAINT ck_exercise_type CHECK (type IN ('COMPOUND', 'ISOLATION', 'CALISTHENICS', 'CONDITIONING', 'POWER', 'MOBILITY'))
);

CREATE TABLE exercise_muscle_group (
    exercise_id  uuid        NOT NULL,
    muscle_group varchar(16) NOT NULL,
    CONSTRAINT pk_exercise_muscle_group PRIMARY KEY (exercise_id, muscle_group),
    CONSTRAINT fk_exercise_muscle_group_exercise FOREIGN KEY (exercise_id)
        REFERENCES exercise (id) ON DELETE CASCADE,
    CONSTRAINT ck_exercise_muscle_group CHECK (muscle_group IN (
        'CHEST', 'BACK', 'SHOULDERS', 'BICEPS', 'TRICEPS', 'QUADS', 'HAMSTRINGS', 'GLUTES', 'CALVES', 'CORE', 'FULL_BODY'
    ))
);
--rollback DROP TABLE exercise_muscle_group;
--rollback DROP TABLE exercise;

--changeset logit:004-block-creation-2
--comment: Training blocks; blocks of one client never overlap
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE training_block (
    id         uuid         NOT NULL,
    client_id  uuid         NOT NULL,
    coach_id   uuid         NOT NULL,
    name       varchar(100) NOT NULL,
    start_date date         NOT NULL,
    weeks      smallint     NOT NULL,
    end_date   date         GENERATED ALWAYS AS (start_date + (weeks * 7 - 1)) STORED,
    created_at timestamptz  NOT NULL,
    updated_at timestamptz  NOT NULL,
    CONSTRAINT pk_training_block PRIMARY KEY (id),
    CONSTRAINT fk_training_block_client FOREIGN KEY (client_id)
        REFERENCES user_account (id) ON DELETE CASCADE,
    CONSTRAINT fk_training_block_coach FOREIGN KEY (coach_id)
        REFERENCES user_account (id) ON DELETE CASCADE,
    CONSTRAINT ck_training_block_name CHECK (length(btrim(name)) > 0),
    CONSTRAINT ck_training_block_weeks CHECK (weeks BETWEEN 1 AND 16),
    CONSTRAINT ex_training_block_overlap EXCLUDE USING gist (
        client_id WITH =,
        daterange(start_date, end_date, '[]') WITH &&
    )
);

CREATE INDEX ix_training_block_client_start ON training_block (client_id, start_date);
--rollback DROP TABLE training_block;

--changeset logit:004-block-creation-3
--comment: Workouts repeated every week of a block, supersets and planned exercises
CREATE TABLE workout (
    id       uuid         NOT NULL,
    block_id uuid         NOT NULL,
    name     varchar(100) NOT NULL,
    position smallint     NOT NULL,
    CONSTRAINT pk_workout PRIMARY KEY (id),
    CONSTRAINT fk_workout_block FOREIGN KEY (block_id)
        REFERENCES training_block (id) ON DELETE CASCADE,
    CONSTRAINT ck_workout_name CHECK (length(btrim(name)) > 0),
    CONSTRAINT ck_workout_position CHECK (position >= 0),
    CONSTRAINT uq_workout_position UNIQUE (block_id, position) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE superset (
    id         uuid     NOT NULL,
    workout_id uuid     NOT NULL,
    rounds     smallint NOT NULL,
    CONSTRAINT pk_superset PRIMARY KEY (id),
    CONSTRAINT fk_superset_workout FOREIGN KEY (workout_id)
        REFERENCES workout (id) ON DELETE CASCADE,
    CONSTRAINT ck_superset_rounds CHECK (rounds BETWEEN 1 AND 20)
);

CREATE TABLE planned_exercise (
    id          uuid         NOT NULL,
    workout_id  uuid         NOT NULL,
    exercise_id uuid         NOT NULL,
    position    smallint     NOT NULL,
    superset_id uuid,
    sets        smallint     NOT NULL,
    unit        varchar(4)   NOT NULL,
    amount_min  numeric(7,2) NOT NULL,
    amount_max  numeric(7,2),
    rpe_min     smallint,
    rpe_max     smallint,
    weight_kg   numeric(5,1),
    weight_mode varchar(4),
    note        varchar(500),
    CONSTRAINT pk_planned_exercise PRIMARY KEY (id),
    CONSTRAINT fk_planned_exercise_workout FOREIGN KEY (workout_id)
        REFERENCES workout (id) ON DELETE CASCADE,
    CONSTRAINT fk_planned_exercise_exercise FOREIGN KEY (exercise_id)
        REFERENCES exercise (id),
    CONSTRAINT fk_planned_exercise_superset FOREIGN KEY (superset_id)
        REFERENCES superset (id) ON DELETE SET NULL,
    CONSTRAINT ck_planned_exercise_position CHECK (position >= 0),
    CONSTRAINT uq_planned_exercise_position UNIQUE (workout_id, position) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT ck_planned_exercise_sets CHECK (sets BETWEEN 1 AND 20),
    CONSTRAINT ck_planned_exercise_unit CHECK (unit IN ('REPS', 'S', 'MIN', 'M', 'KM', 'KCAL')),
    CONSTRAINT ck_planned_exercise_amount CHECK (amount_min > 0 AND (amount_max IS NULL OR amount_max > amount_min)),
    CONSTRAINT ck_planned_exercise_rpe CHECK (
        (rpe_min IS NULL AND rpe_max IS NULL)
        OR (rpe_min BETWEEN 1 AND 10 AND (rpe_max IS NULL OR (rpe_max > rpe_min AND rpe_max <= 10)))
    ),
    CONSTRAINT ck_planned_exercise_weight CHECK (
        (weight_kg IS NULL AND weight_mode IS NULL)
        OR (weight_kg BETWEEN 0 AND 999.9 AND weight_mode IN ('GOAL', 'CAP'))
    )
);

CREATE INDEX ix_superset_workout ON superset (workout_id);
CREATE INDEX ix_planned_exercise_superset ON planned_exercise (superset_id);
--rollback DROP TABLE planned_exercise;
--rollback DROP TABLE superset;
--rollback DROP TABLE workout;
