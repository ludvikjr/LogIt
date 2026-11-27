--liquibase formatted sql

-- Feature 008-progress-history (specs/008-progress-history/data-model.md). History and progress are
-- read from the logs of 006 and the feedback of 007; this changelog adds indexes only.

--changeset logit:008-progress-history-1
--comment: Sessions of an exercise and the activity of the last 30 days
CREATE INDEX ix_workout_log_exercise_exercise ON workout_log_exercise (exercise_id, log_id);
CREATE INDEX ix_workout_log_client_created ON workout_log (client_id, created_at DESC);
--rollback DROP INDEX ix_workout_log_client_created;
--rollback DROP INDEX ix_workout_log_exercise_exercise;
