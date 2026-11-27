--liquibase formatted sql

-- Feature 010-exercise-videos (specs/010-exercise-videos/data-model.md). Videos of logged exercises,
-- uploaded before the log is saved and attached by the save (research R3), with one review each (R6).

--changeset logit:010-exercise-videos-1
--comment: Exercise videos with their review; the file itself is kept by VideoStorage (research R1)
CREATE TABLE exercise_video (
    id               uuid          NOT NULL,
    client_id        uuid          NOT NULL,
    log_exercise_id  uuid,
    set_number       smallint      NOT NULL,
    duration_seconds integer       NOT NULL,
    status           varchar(16)   NOT NULL,
    storage_key      varchar(200),
    thumbnail_key    varchar(200),
    size_bytes       bigint,
    created_at       timestamptz   NOT NULL,
    uploaded_at      timestamptz,
    review_id        uuid,
    review_text      varchar(1000),
    reviewed_by      uuid,
    reviewed_at      timestamptz,
    review_seen_at   timestamptz,
    deleted_at       timestamptz,
    CONSTRAINT pk_exercise_video PRIMARY KEY (id),
    CONSTRAINT fk_exercise_video_client FOREIGN KEY (client_id) REFERENCES user_account (id) ON DELETE CASCADE,
    CONSTRAINT fk_exercise_video_log_exercise FOREIGN KEY (log_exercise_id) REFERENCES workout_log_exercise (id) ON DELETE CASCADE,
    CONSTRAINT fk_exercise_video_reviewer FOREIGN KEY (reviewed_by) REFERENCES user_account (id),
    CONSTRAINT uq_exercise_video_review UNIQUE (review_id),
    CONSTRAINT ck_exercise_video_status CHECK (status IN ('PENDING', 'UPLOADED')),
    CONSTRAINT ck_exercise_video_set CHECK (set_number >= 1),
    CONSTRAINT ck_exercise_video_duration CHECK (duration_seconds BETWEEN 1 AND 180),
    CONSTRAINT ck_exercise_video_review CHECK (
        (review_id IS NULL AND review_text IS NULL AND reviewed_by IS NULL AND reviewed_at IS NULL)
        OR (review_id IS NOT NULL AND length(btrim(review_text)) > 0 AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL)
    )
);

CREATE INDEX ix_exercise_video_log_exercise ON exercise_video (log_exercise_id);
CREATE INDEX ix_exercise_video_client_created ON exercise_video (client_id, created_at);
CREATE INDEX ix_exercise_video_reviewer ON exercise_video (reviewed_by, reviewed_at);
--rollback DROP TABLE exercise_video;
