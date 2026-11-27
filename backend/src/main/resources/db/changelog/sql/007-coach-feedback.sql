--liquibase formatted sql

-- Feature 007-coach-feedback (specs/007-coach-feedback/data-model.md). The coach's comments and
-- overall feedback reference the logs of 006; change requests are now sent with the saved log.

--changeset logit:007-coach-feedback-1
--comment: Change requests are linked to the logged exercise and can be answered. Migrates the existing rows only (research R2): requests are linked to the log that was in progress when they were sent, and requests of discarded workouts, which are no longer sent, are deleted; no data is inserted.
ALTER TABLE change_request ADD COLUMN log_exercise_id uuid;
ALTER TABLE change_request ADD COLUMN answered_at timestamptz;

UPDATE change_request cr
SET log_exercise_id = m.log_exercise_id
FROM (
    SELECT DISTINCT ON (r.id) r.id AS request_id, e.id AS log_exercise_id
    FROM change_request r
    JOIN workout_log l
      ON l.client_id = r.client_id
     AND l.workout_id = r.workout_id
     AND r.created_at BETWEEN l.started_at - INTERVAL '1 hour' AND l.finished_at + INTERVAL '1 day'
    JOIN workout_log_exercise e
      ON e.log_id = l.id
     AND e.original_exercise_id = r.original_exercise_id
     AND NOT e.swapped
     AND (r.planned_exercise_id IS NULL OR e.planned_exercise_id = r.planned_exercise_id)
    ORDER BY r.id, l.started_at DESC
) m
WHERE cr.id = m.request_id;

DELETE FROM change_request WHERE log_exercise_id IS NULL;

DELETE FROM change_request cr
WHERE EXISTS (
    SELECT 1 FROM change_request o
    WHERE o.log_exercise_id = cr.log_exercise_id
      AND (o.created_at > cr.created_at OR (o.created_at = cr.created_at AND o.id > cr.id))
);

ALTER TABLE change_request ALTER COLUMN log_exercise_id SET NOT NULL;
ALTER TABLE change_request ADD CONSTRAINT fk_change_request_log_exercise
    FOREIGN KEY (log_exercise_id) REFERENCES workout_log_exercise (id) ON DELETE CASCADE;
ALTER TABLE change_request ADD CONSTRAINT uq_change_request_log_exercise UNIQUE (log_exercise_id);
ALTER TABLE change_request DROP CONSTRAINT ck_change_request_status;
ALTER TABLE change_request ADD CONSTRAINT ck_change_request_status CHECK (status IN ('PENDING', 'ANSWERED'));
ALTER TABLE change_request ADD CONSTRAINT ck_change_request_answered
    CHECK ((status = 'ANSWERED') = (answered_at IS NOT NULL));
--rollback ALTER TABLE change_request DROP CONSTRAINT ck_change_request_answered;
--rollback ALTER TABLE change_request DROP CONSTRAINT ck_change_request_status;
--rollback UPDATE change_request SET status = 'PENDING';
--rollback ALTER TABLE change_request ADD CONSTRAINT ck_change_request_status CHECK (status IN ('PENDING'));
--rollback ALTER TABLE change_request DROP CONSTRAINT uq_change_request_log_exercise;
--rollback ALTER TABLE change_request DROP CONSTRAINT fk_change_request_log_exercise;
--rollback ALTER TABLE change_request DROP COLUMN answered_at;
--rollback ALTER TABLE change_request DROP COLUMN log_exercise_id;

--changeset logit:007-coach-feedback-2
--comment: Whether a log awaits the coach's review (research R1). Fills the column for the existing logs; no data is inserted.
ALTER TABLE workout_log ADD COLUMN needs_review boolean NOT NULL DEFAULT false;

UPDATE workout_log l
SET needs_review = true
WHERE NOT l.logged_by_coach
  AND EXISTS (SELECT 1 FROM training_block b WHERE b.id = l.block_id AND b.client_id <> b.coach_id)
  AND (
      EXISTS (SELECT 1 FROM workout_log_exercise e WHERE e.log_id = l.id AND btrim(coalesce(e.feedback_comment, '')) <> '')
      OR EXISTS (SELECT 1 FROM change_request r JOIN workout_log_exercise e ON e.id = r.log_exercise_id WHERE e.log_id = l.id)
  );

CREATE INDEX ix_workout_log_needs_review ON workout_log (block_id) WHERE needs_review;
--rollback DROP INDEX ix_workout_log_needs_review;
--rollback ALTER TABLE workout_log DROP COLUMN needs_review;

--changeset logit:007-coach-feedback-3
--comment: The coach's comments on logged exercises (at most one per exercise)
CREATE TABLE exercise_comment (
    id              uuid          NOT NULL,
    log_id          uuid          NOT NULL,
    log_exercise_id uuid          NOT NULL,
    coach_id        uuid          NOT NULL,
    text            varchar(1000) NOT NULL,
    sent_at         timestamptz   NOT NULL,
    CONSTRAINT pk_exercise_comment PRIMARY KEY (id),
    CONSTRAINT fk_exercise_comment_log FOREIGN KEY (log_id) REFERENCES workout_log (id) ON DELETE CASCADE,
    CONSTRAINT fk_exercise_comment_log_exercise FOREIGN KEY (log_exercise_id) REFERENCES workout_log_exercise (id) ON DELETE CASCADE,
    CONSTRAINT fk_exercise_comment_coach FOREIGN KEY (coach_id) REFERENCES user_account (id),
    CONSTRAINT uq_exercise_comment_log_exercise UNIQUE (log_exercise_id),
    CONSTRAINT ck_exercise_comment_text CHECK (length(btrim(text)) > 0)
);

CREATE INDEX ix_exercise_comment_log ON exercise_comment (log_id);
--rollback DROP TABLE exercise_comment;

--changeset logit:007-coach-feedback-4
--comment: The coach's overall feedback on a log (at most one per log; its existence marks the log as reviewed)
CREATE TABLE workout_feedback (
    id       uuid          NOT NULL,
    log_id   uuid          NOT NULL,
    coach_id uuid          NOT NULL,
    text     varchar(1000) NOT NULL,
    sent_at  timestamptz   NOT NULL,
    seen_at  timestamptz,
    CONSTRAINT pk_workout_feedback PRIMARY KEY (id),
    CONSTRAINT fk_workout_feedback_log FOREIGN KEY (log_id) REFERENCES workout_log (id) ON DELETE CASCADE,
    CONSTRAINT fk_workout_feedback_coach FOREIGN KEY (coach_id) REFERENCES user_account (id),
    CONSTRAINT uq_workout_feedback_log UNIQUE (log_id),
    CONSTRAINT ck_workout_feedback_text CHECK (length(btrim(text)) > 0)
);

CREATE INDEX ix_workout_feedback_coach ON workout_feedback (coach_id, sent_at DESC);
--rollback DROP TABLE workout_feedback;
