package com.logit.backend.video.persistence

import com.logit.backend.common.persistence.AssignedIdEntity
import com.logit.backend.common.persistence.InsertRepository
import com.logit.backend.common.persistence.SensitiveStringJavaType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Table
import org.hibernate.annotations.JavaType
import org.hibernate.annotations.JdbcTypeCode
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.sql.Types
import java.time.Instant
import java.util.UUID

enum class VideoStatus { PENDING, UPLOADED }

/**
 * `exercise_video` (010 data-model.md): a video of a logged exercise. It exists before the log is
 * saved (`logExerciseId` null, research R3) and holds the coach's review (R6); the review text is
 * masked in logs. The file is kept by `VideoStorage` under [storageKey].
 */
@Entity
@Table(name = "exercise_video")
class ExerciseVideo(
    id: UUID,
    @Column(name = "client_id", nullable = false, updatable = false) var clientId: UUID,
    @JdbcTypeCode(Types.SMALLINT) @Column(name = "set_number", nullable = false) var setNumber: Int,
    @Column(name = "duration_seconds", nullable = false) var durationSeconds: Int,
    @Column(name = "created_at", nullable = false, updatable = false) var createdAt: Instant,
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 16) var status: VideoStatus = VideoStatus.PENDING,
    @Column(name = "log_exercise_id") var logExerciseId: UUID? = null,
    @Column(name = "storage_key", length = 200) var storageKey: String? = null,
    @Column(name = "thumbnail_key", length = 200) var thumbnailKey: String? = null,
    @Column(name = "size_bytes") var sizeBytes: Long? = null,
    @Column(name = "uploaded_at") var uploadedAt: Instant? = null,
    @Column(name = "review_id") var reviewId: UUID? = null,
    @JavaType(SensitiveStringJavaType::class) @Column(name = "review_text", length = 1000) var reviewText: String? = null,
    @Column(name = "reviewed_by") var reviewedBy: UUID? = null,
    @Column(name = "reviewed_at") var reviewedAt: Instant? = null,
    @Column(name = "review_seen_at") var reviewSeenAt: Instant? = null,
    @Column(name = "deleted_at") var deletedAt: Instant? = null,
) : AssignedIdEntity(id) {
    /** Uploaded and not deleted after the retention period (data-model.md, Derived values). */
    val available: Boolean get() = status == VideoStatus.UPLOADED && deletedAt == null
}

interface ExerciseVideoRepository : JpaRepository<ExerciseVideo, UUID>, InsertRepository<ExerciseVideo> {
    fun findByLogExerciseIdIn(logExerciseIds: Collection<UUID>): List<ExerciseVideo>

    fun findByIdInAndClientId(ids: Collection<UUID>, clientId: UUID): List<ExerciseVideo>

    /** Videos never attached to a log, created before [before] (research R3). */
    fun findByLogExerciseIdIsNullAndCreatedAtBefore(before: Instant): List<ExerciseVideo>

    /** Attached videos still pending, of logs saved before [before] (research R4). */
    @Query(
        """
        select v from ExerciseVideo v, WorkoutLogExercise e, WorkoutLog l
        where e.id = v.logExerciseId and l.id = e.logId
          and v.status = com.logit.backend.video.persistence.VideoStatus.PENDING and l.createdAt < :before
        """,
    )
    fun pendingOfLogsSavedBefore(before: Instant): List<ExerciseVideo>

    /** Uploaded videos whose file is due for deletion (research R7). */
    @Query(
        """
        select v from ExerciseVideo v, WorkoutLogExercise e, WorkoutLog l
        where e.id = v.logExerciseId and l.id = e.logId and v.deletedAt is null
          and v.status = com.logit.backend.video.persistence.VideoStatus.UPLOADED
          and ((v.reviewedAt is not null and v.reviewedAt < :before) or (v.reviewedAt is null and l.createdAt < :before))
        """,
    )
    fun dueForDeletion(before: Instant): List<ExerciseVideo>

    /** Logs among [logIds] with at least one reviewed video: the review counts as coach feedback (007 FR-024, FR-037). */
    @Query(
        """
        select distinct e.logId from ExerciseVideo v, WorkoutLogExercise e
        where e.id = v.logExerciseId and v.reviewedAt is not null and e.logId in :logIds
        """,
    )
    fun logIdsWithReview(logIds: Collection<UUID>): List<UUID>

    /** The latest reviewed videos of a client (the client's recent activity, 010 FR-016). */
    fun findTop5ByClientIdAndReviewedAtIsNotNullOrderByReviewedAtDesc(clientId: UUID): List<ExerciseVideo>

    /** Reviews sent by the coach in a period (008 `videosReviewed`, research R8). */
    fun countByReviewedByAndReviewedAtBetween(coachId: UUID, from: Instant, to: Instant): Long

    @Modifying(flushAutomatically = true)
    @Query("delete from ExerciseVideo v where v.id = :id")
    fun deleteVideo(id: UUID)
}
