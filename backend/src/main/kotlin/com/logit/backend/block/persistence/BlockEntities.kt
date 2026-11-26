package com.logit.backend.block.persistence

import com.logit.backend.common.persistence.AssignedIdEntity
import com.logit.backend.common.persistence.InsertRepository
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.math.BigDecimal
import java.sql.Types
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class ExerciseType { COMPOUND, ISOLATION, CALISTHENICS, CONDITIONING, POWER, MOBILITY }

enum class MuscleGroup { CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, QUADS, HAMSTRINGS, GLUTES, CALVES, CORE, FULL_BODY }

/** Unit of the amount per set (data-model.md `planned_exercise.unit`). */
enum class AmountUnit { REPS, S, MIN, M, KM, KCAL }

enum class WeightMode { GOAL, CAP }

/** `exercise` with its muscle groups (data-model.md, Exercise library); read-only in the application. */
@Entity
@Table(name = "exercise")
class Exercise(
    id: UUID,

    @Column(name = "name", nullable = false, length = 100)
    var name: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 16)
    var type: ExerciseType,

    @Column(name = "equipment", nullable = false, length = 40)
    var equipment: String,

    @Column(name = "muscles", nullable = false, length = 100)
    var muscles: String,

    /** Small and always shown with the exercise, so loaded together with it. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "exercise_muscle_group", joinColumns = [JoinColumn(name = "exercise_id")])
    @Enumerated(EnumType.STRING)
    @Column(name = "muscle_group", nullable = false, length = 16)
    var muscleGroups: MutableSet<MuscleGroup> = mutableSetOf(),
) : AssignedIdEntity(id)

/** `training_block` (data-model.md); `end_date` is computed by the database. */
@Entity
@Table(name = "training_block")
class TrainingBlock(
    id: UUID,

    @Column(name = "client_id", nullable = false, updatable = false)
    var clientId: UUID,

    @Column(name = "coach_id", nullable = false, updatable = false)
    var coachId: UUID,

    @Column(name = "name", nullable = false, length = 100)
    var name: String,

    @Column(name = "start_date", nullable = false)
    var startDate: LocalDate,

    @JdbcTypeCode(Types.SMALLINT)
    @Column(name = "weeks", nullable = false)
    var weeks: Int,

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant,
) : AssignedIdEntity(id) {
    /** Last day of the block; the database stores the same value in the generated `end_date`. */
    val endDate: LocalDate get() = startDate.plusDays(weeks * 7L - 1)
}

/** `workout` (data-model.md); a part of a block repeated every week. */
@Entity
@Table(name = "workout")
class Workout(
    id: UUID,

    @Column(name = "block_id", nullable = false, updatable = false)
    var blockId: UUID,

    @Column(name = "name", nullable = false, length = 100)
    var name: String,

    @JdbcTypeCode(Types.SMALLINT)
    @Column(name = "position", nullable = false)
    var position: Int,

    /** Expected duration in minutes entered by the coach (005 data-model.md `workout.duration_minutes`). */
    @JdbcTypeCode(Types.SMALLINT)
    @Column(name = "duration_minutes")
    var durationMinutes: Int? = null,
) : AssignedIdEntity(id)

/** `superset` (data-model.md); every exercise of it has one set per round. */
@Entity
@Table(name = "superset")
class Superset(
    id: UUID,

    @Column(name = "workout_id", nullable = false, updatable = false)
    var workoutId: UUID,

    @JdbcTypeCode(Types.SMALLINT)
    @Column(name = "rounds", nullable = false)
    var rounds: Int,
) : AssignedIdEntity(id)

/** `planned_exercise` (data-model.md): an exercise of the library with its prescription. */
@Entity
@Table(name = "planned_exercise")
class PlannedExercise(
    id: UUID,

    @Column(name = "workout_id", nullable = false, updatable = false)
    var workoutId: UUID,

    @Column(name = "exercise_id", nullable = false)
    var exerciseId: UUID,

    @JdbcTypeCode(Types.SMALLINT)
    @Column(name = "position", nullable = false)
    var position: Int,

    @Column(name = "superset_id")
    var supersetId: UUID?,

    @JdbcTypeCode(Types.SMALLINT)
    @Column(name = "sets", nullable = false)
    var sets: Int,

    @Enumerated(EnumType.STRING)
    @Column(name = "unit", nullable = false, length = 4)
    var unit: AmountUnit,

    @Column(name = "amount_min", nullable = false, precision = 7, scale = 2)
    var amountMin: BigDecimal,

    @Column(name = "amount_max", precision = 7, scale = 2)
    var amountMax: BigDecimal?,

    @JdbcTypeCode(Types.SMALLINT)
    @Column(name = "rpe_min")
    var rpeMin: Int?,

    @JdbcTypeCode(Types.SMALLINT)
    @Column(name = "rpe_max")
    var rpeMax: Int?,

    @Column(name = "weight_kg", precision = 5, scale = 1)
    var weightKg: BigDecimal?,

    @Enumerated(EnumType.STRING)
    @Column(name = "weight_mode", length = 4)
    var weightMode: WeightMode?,

    @Column(name = "note", length = 500)
    var note: String?,
) : AssignedIdEntity(id)

interface ExerciseRepository : JpaRepository<Exercise, UUID> {
    @Query("select distinct e from Exercise e left join fetch e.muscleGroups order by e.name")
    fun findAllWithGroups(): List<Exercise>
}

interface TrainingBlockRepository : JpaRepository<TrainingBlock, UUID>, InsertRepository<TrainingBlock> {
    fun findByClientIdOrderByStartDate(clientId: UUID): List<TrainingBlock>

    fun findByClientIdInOrderByStartDate(clientIds: Collection<UUID>): List<TrainingBlock>
}

interface WorkoutRepository : JpaRepository<Workout, UUID>, InsertRepository<Workout> {
    fun findByBlockIdOrderByPosition(blockId: UUID): List<Workout>

    fun findByBlockIdIn(blockIds: Collection<UUID>): List<Workout>
}

interface SupersetRepository : JpaRepository<Superset, UUID>, InsertRepository<Superset> {
    fun findByWorkoutIdIn(workoutIds: Collection<UUID>): List<Superset>

    @Modifying(flushAutomatically = true)
    @Query("delete from Superset s where s.id in :ids")
    fun deleteByIds(ids: Collection<UUID>)
}

interface PlannedExerciseRepository : JpaRepository<PlannedExercise, UUID>, InsertRepository<PlannedExercise> {
    fun findByWorkoutIdInOrderByPosition(workoutIds: Collection<UUID>): List<PlannedExercise>

    @Modifying(flushAutomatically = true)
    @Query("delete from PlannedExercise p where p.id in :ids")
    fun deleteByIds(ids: Collection<UUID>)
}
