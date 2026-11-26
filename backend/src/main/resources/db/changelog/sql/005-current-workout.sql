--liquibase formatted sql

-- Feature 005-current-workout (specs/005-current-workout/data-model.md).

--changeset logit:005-current-workout-1
--comment: Expected duration of a workout entered by the coach (UC02 step 6)
ALTER TABLE workout
    ADD COLUMN duration_minutes smallint,
    ADD CONSTRAINT ck_workout_duration CHECK (duration_minutes BETWEEN 5 AND 300);
--rollback ALTER TABLE workout DROP CONSTRAINT ck_workout_duration, DROP COLUMN duration_minutes;
