package com.logit.backend.feedback.persistence

import com.logit.backend.common.persistence.AssignedIdEntity
import com.logit.backend.common.persistence.InsertRepository
import com.logit.backend.common.persistence.SensitiveStringJavaType
import com.logit.backend.log.persistence.WorkoutLog
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JavaType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.Instant
import java.util.UUID

/**
 * `exercise_comment` (007 data-model.md): the coach's comment on a logged exercise, at most one per
 * exercise. The text can describe health, so it is masked in logs (research R10).
 */
@Entity
@Table(name = "exercise_comment")
class ExerciseComment(
    id: UUID,
    @Column(name = "log_id", nullable = false, updatable = false) var logId: UUID,
    @Column(name = "log_exercise_id", nullable = false, updatable = false) var logExerciseId: UUID,
    @Column(name = "coach_id", nullable = false, updatable = false) var coachId: UUID,
    @JavaType(SensitiveStringJavaType::class) @Column(name = "text", nullable = false, length = 1000) var text: String,
    @Column(name = "sent_at", nullable = false, updatable = false) var sentAt: Instant,
) : AssignedIdEntity(id)

/**
 * `workout_feedback` (007 data-model.md): the coach's overall feedback on a log; its existence marks
 * the log as reviewed. `seenAt` is set when the client opens the feedback.
 */
@Entity
@Table(name = "workout_feedback")
class WorkoutFeedback(
    id: UUID,
    @Column(name = "log_id", nullable = false, updatable = false) var logId: UUID,
    @Column(name = "coach_id", nullable = false, updatable = false) var coachId: UUID,
    @JavaType(SensitiveStringJavaType::class) @Column(name = "text", nullable = false, length = 1000) var text: String,
    @Column(name = "sent_at", nullable = false, updatable = false) var sentAt: Instant,
    @Column(name = "seen_at") var seenAt: Instant? = null,
) : AssignedIdEntity(id)

interface ExerciseCommentRepository : JpaRepository<ExerciseComment, UUID>, InsertRepository<ExerciseComment> {
    fun findByLogId(logId: UUID): List<ExerciseComment>

    fun findByLogIdIn(logIds: Collection<UUID>): List<ExerciseComment>

    fun findByLogExerciseId(logExerciseId: UUID): ExerciseComment?
}

interface WorkoutFeedbackRepository : JpaRepository<WorkoutFeedback, UUID>, InsertRepository<WorkoutFeedback> {
    fun findByLogId(logId: UUID): WorkoutFeedback?

    fun findByLogIdIn(logIds: Collection<UUID>): List<WorkoutFeedback>

    /** Logs awaiting review of the coach's active clients, the longest waiting first (research R1, R7). */
    @Query(
        """
        select l from WorkoutLog l, UserAccount u
        where u.id = l.clientId and u.coachId = :coachId and u.status = com.logit.backend.auth.persistence.AccountStatus.ACTIVE
          and l.needsReview = true
          and not exists (select f.id from WorkoutFeedback f where f.logId = l.id)
        order by l.createdAt asc
        """,
    )
    fun waitingLogs(coachId: UUID): List<WorkoutLog>

    /** Logs of the coach's active clients (not the own training) with sent feedback (009 research R3). */
    @Query(
        """
        select count(f) from WorkoutFeedback f, WorkoutLog l, UserAccount u
        where l.id = f.logId and u.id = l.clientId and f.coachId = :coachId and u.coachId = :coachId
          and u.id <> :coachId and u.status = com.logit.backend.auth.persistence.AccountStatus.ACTIVE
        """,
    )
    fun countReviewed(coachId: UUID): Long

    /** The latest feedback on the client's logs, newest first (FR-022). */
    @Query("select f from WorkoutFeedback f, WorkoutLog l where l.id = f.logId and l.clientId = :clientId order by f.sentAt desc")
    fun latestForClient(clientId: UUID, page: org.springframework.data.domain.Pageable): List<WorkoutFeedback>

    /** Feedback of the coach's active clients sent since [since], newest first (FR-003). */
    @Query(
        """
        select f from WorkoutFeedback f, WorkoutLog l, UserAccount u
        where l.id = f.logId and u.id = l.clientId and f.coachId = :coachId and u.coachId = :coachId
          and u.status = com.logit.backend.auth.persistence.AccountStatus.ACTIVE and f.sentAt >= :since
        order by f.sentAt desc
        """,
    )
    fun reviewedSince(coachId: UUID, since: Instant): List<WorkoutFeedback>
}
