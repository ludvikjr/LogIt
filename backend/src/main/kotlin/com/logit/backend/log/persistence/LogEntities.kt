package com.logit.backend.log.persistence

import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.WeightMode
import com.logit.backend.common.persistence.AssignedIdEntity
import com.logit.backend.common.persistence.InsertRepository
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Embeddable
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import com.logit.backend.common.persistence.SensitiveBigDecimalJavaType
import com.logit.backend.common.persistence.SensitiveStringJavaType
import org.hibernate.annotations.JavaType
import org.hibernate.annotations.JdbcTypeCode
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.math.BigDecimal
import java.sql.Types
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** `workout_log` (006 data-model.md): one performed workout of a block in a week. */
@Entity
@Table(name = "workout_log")
class WorkoutLog(
    id: UUID,
    @Column(name = "client_id", nullable = false, updatable = false) var clientId: UUID,
    @Column(name = "block_id", nullable = false, updatable = false) var blockId: UUID,
    @Column(name = "workout_id", nullable = false, updatable = false) var workoutId: UUID,
    @JdbcTypeCode(Types.SMALLINT) @Column(name = "week_number", nullable = false) var weekNumber: Int,
    @Column(name = "log_date", nullable = false) var logDate: LocalDate,
    @Column(name = "started_at", nullable = false) var startedAt: Instant,
    @Column(name = "finished_at", nullable = false) var finishedAt: Instant,
    @Column(name = "duration_seconds", nullable = false) var durationSeconds: Int,
    @Column(name = "duration_manual", nullable = false) var durationManual: Boolean,
    @Column(name = "logged_by", nullable = false) var loggedBy: UUID,
    @Column(name = "logged_by_coach", nullable = false) var loggedByCoach: Boolean,
    /** Health data (constitution III): never written to logs. */
    @JavaType(SensitiveBigDecimalJavaType::class)
    @Column(name = "sleep_hours", precision = 3, scale = 1) var sleepHours: BigDecimal?,
    @JavaType(SensitiveStringJavaType::class) @Column(name = "pain", length = 500) var pain: String?,
    @JavaType(SensitiveStringJavaType::class) @Column(name = "other_factors", length = 500) var otherFactors: String?,
    @Column(name = "created_at", nullable = false, updatable = false) var createdAt: Instant,
    /** Awaits the coach's review once saved (007 research R1); reviewed when it has workout feedback. */
    @Column(name = "needs_review", nullable = false) var needsReview: Boolean = false,
) : AssignedIdEntity(id) {
    override fun toString() = "WorkoutLog(id=$id, workout=$workoutId, week=$weekNumber)"
}

/** A filled set of a logged exercise (`workout_log_set`); skipped sets have no row. */
@Embeddable
class LoggedSet(
    @JdbcTypeCode(Types.SMALLINT) @Column(name = "set_number", nullable = false) var number: Int = 0,
    @Column(name = "amount", nullable = false, precision = 7, scale = 2) var amount: BigDecimal = BigDecimal.ZERO,
    @Column(name = "weight_kg", precision = 5, scale = 1) var weightKg: BigDecimal? = null,
)

/** `workout_log_exercise`: an exercise of a log with the copy of its prescription. */
@Entity
@Table(name = "workout_log_exercise")
class WorkoutLogExercise(
    id: UUID,
    @Column(name = "log_id", nullable = false, updatable = false) var logId: UUID,
    @JdbcTypeCode(Types.SMALLINT) @Column(name = "position", nullable = false) var position: Int,
    @Column(name = "planned_exercise_id") var plannedExerciseId: UUID?,
    @Column(name = "superset_key") var supersetKey: UUID?,
    @JdbcTypeCode(Types.SMALLINT) @Column(name = "superset_rounds") var supersetRounds: Int?,
    @Column(name = "original_exercise_id", nullable = false) var originalExerciseId: UUID,
    @Column(name = "exercise_id", nullable = false) var exerciseId: UUID,
    @Column(name = "swapped", nullable = false) var swapped: Boolean,
    @JdbcTypeCode(Types.SMALLINT) @Column(name = "sets", nullable = false) var sets: Int,
    @Enumerated(EnumType.STRING) @Column(name = "unit", nullable = false, length = 4) var unit: AmountUnit,
    @Column(name = "amount_min", nullable = false, precision = 7, scale = 2) var amountMin: BigDecimal,
    @Column(name = "amount_max", precision = 7, scale = 2) var amountMax: BigDecimal?,
    @JdbcTypeCode(Types.SMALLINT) @Column(name = "rpe_min") var rpeMin: Int?,
    @JdbcTypeCode(Types.SMALLINT) @Column(name = "rpe_max") var rpeMax: Int?,
    @Column(name = "weight_kg", precision = 5, scale = 1) var weightKg: BigDecimal?,
    @Enumerated(EnumType.STRING) @Column(name = "weight_mode", length = 4) var weightMode: WeightMode?,
    @Column(name = "note", length = 500) var note: String?,
    @JavaType(SensitiveStringJavaType::class) @Column(name = "feedback_comment", length = 1000) var feedbackComment: String?,
    @JdbcTypeCode(Types.SMALLINT) @Column(name = "actual_rpe") var actualRpe: Int?,
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "workout_log_set", joinColumns = [JoinColumn(name = "log_exercise_id")])
    @OrderBy("number")
    var loggedSets: MutableList<LoggedSet> = mutableListOf(),
) : AssignedIdEntity(id)

/**
 * `change_request`: a client's request to change an exercise in the plan, sent with the saved log
 * and linked to its logged exercise (007 FR-035); answered by the coach's comment (FR-031).
 */
@Entity
@Table(name = "change_request")
class ChangeRequest(
    id: UUID,
    @Column(name = "client_id", nullable = false, updatable = false) var clientId: UUID,
    @Column(name = "coach_id", nullable = false, updatable = false) var coachId: UUID,
    @Column(name = "block_id", nullable = false, updatable = false) var blockId: UUID,
    @Column(name = "workout_id", nullable = false, updatable = false) var workoutId: UUID,
    @Column(name = "planned_exercise_id") var plannedExerciseId: UUID?,
    @Column(name = "original_exercise_id", nullable = false) var originalExerciseId: UUID,
    @Column(name = "proposed_exercise_id", nullable = false) var proposedExerciseId: UUID,
    @JavaType(SensitiveStringJavaType::class) @Column(name = "reason", nullable = false, length = 500) var reason: String,
    @Column(name = "status", nullable = false, length = 16) var status: String,
    @Column(name = "created_at", nullable = false, updatable = false) var createdAt: Instant,
    @Column(name = "log_exercise_id", nullable = false, updatable = false) var logExerciseId: UUID,
    @Column(name = "answered_at") var answeredAt: Instant? = null,
) : AssignedIdEntity(id)

interface WorkoutLogRepository : JpaRepository<WorkoutLog, UUID>, InsertRepository<WorkoutLog> {
    fun findByBlockIdIn(blockIds: Collection<UUID>): List<WorkoutLog>

    fun findTop5ByClientIdOrderByLogDateDescCreatedAtDesc(clientId: UUID): List<WorkoutLog>

    fun existsByWorkoutIdAndWeekNumber(workoutId: UUID, weekNumber: Int): Boolean

    fun findByClientIdIn(clientIds: Collection<UUID>): List<WorkoutLog>

    fun findByClientIdInAndCreatedAtAfterOrderByCreatedAtDesc(clientIds: Collection<UUID>, after: Instant): List<WorkoutLog>
}

interface WorkoutLogExerciseRepository : JpaRepository<WorkoutLogExercise, UUID>, InsertRepository<WorkoutLogExercise> {
    fun findByLogIdOrderByPosition(logId: UUID): List<WorkoutLogExercise>

    fun findByLogIdInOrderByPosition(logIds: Collection<UUID>): List<WorkoutLogExercise>

    /** Logged exercises of a client in which [exerciseId] was performed (008 research R3). */
    @Query("select e from WorkoutLogExercise e, WorkoutLog l where l.id = e.logId and l.clientId = :clientId and e.exerciseId = :exerciseId")
    fun findPerformedByClient(clientId: UUID, exerciseId: UUID): List<WorkoutLogExercise>

    @Query("select e.logId, count(e) from WorkoutLogExercise e where e.logId in :logIds and size(e.loggedSets) > 0 group by e.logId")
    fun performedCounts(logIds: Collection<UUID>): List<Array<Any>>
}

interface ChangeRequestRepository : JpaRepository<ChangeRequest, UUID>, InsertRepository<ChangeRequest> {
    fun findByLogExerciseIdIn(logExerciseIds: Collection<UUID>): List<ChangeRequest>

    fun findByLogExerciseId(logExerciseId: UUID): ChangeRequest?
}
