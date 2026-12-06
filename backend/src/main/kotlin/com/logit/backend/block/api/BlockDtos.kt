package com.logit.backend.block.api

import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.Exercise
import com.logit.backend.block.persistence.ExerciseType
import com.logit.backend.block.persistence.MuscleGroup
import com.logit.backend.block.persistence.WeightMode
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/** `Exercise` from contracts/blocks-api.yaml. */
data class ExerciseDto(
    val id: UUID,
    val name: String,
    val type: ExerciseType,
    val equipment: String,
    val muscles: String,
    val muscleGroups: List<MuscleGroup>,
) {
    companion object {
        fun from(e: Exercise) = ExerciseDto(e.id, e.name, e.type, e.equipment, e.muscles, e.muscleGroups.sortedBy { it.ordinal })
    }
}

data class AmountDto(val min: BigDecimal? = null, val max: BigDecimal? = null)

data class RpeDto(val min: Int? = null, val max: Int? = null)

data class WeightDto(val kg: BigDecimal? = null, val mode: WeightMode? = null)

/** `PlannedExerciseInput`; missing values are treated as invalid by the validator. */
data class PlannedExerciseInput(
    val id: UUID? = null,
    val exerciseId: UUID? = null,
    val supersetId: UUID? = null,
    val sets: Int? = null,
    val unit: AmountUnit? = null,
    val amount: AmountDto? = null,
    val rpe: RpeDto? = null,
    val weight: WeightDto? = null,
    val note: String? = null,
)

data class SupersetInput(val id: UUID? = null, val rounds: Int? = null)

data class WorkoutInput(
    val id: UUID? = null,
    val name: String? = null,
    val supersets: List<SupersetInput> = emptyList(),
    val exercises: List<PlannedExerciseInput> = emptyList(),
    /** Expected duration in minutes, 5–300 (005 data-model.md `workout.duration_minutes`). */
    val durationMinutes: Int? = null,
)

/** `BlockInput`; the order of workouts and exercises is their position. */
data class BlockInput(
    val id: UUID? = null,
    val name: String? = null,
    val startDate: LocalDate? = null,
    val weeks: Int? = null,
    val workouts: List<WorkoutInput> = emptyList(),
)

data class PlannedExerciseDto(
    val id: UUID,
    val exerciseId: UUID,
    val exercise: ExerciseDto,
    val supersetId: UUID?,
    val sets: Int,
    val unit: AmountUnit,
    val amount: AmountDto,
    val rpe: RpeDto?,
    val weight: WeightDto?,
    val note: String?,
)

data class SupersetDto(val id: UUID, val rounds: Int)

data class WorkoutDto(
    val id: UUID,
    val name: String,
    val durationMinutes: Int?,
    val supersets: List<SupersetDto>,
    val exercises: List<PlannedExerciseDto>,
)

data class WeekStatusDto(
    val number: Int,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val done: Int,
    val planned: Int,
    val status: String,
    /** Logged workouts of the week (006 research R7). */
    val logs: List<com.logit.backend.log.api.LogRefDto> = emptyList(),
)

/** `Block` from contracts/blocks-api.yaml. */
data class BlockDto(
    val id: UUID,
    val clientId: UUID,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weeks: Int,
    val status: String,
    val workouts: List<WorkoutDto>,
    val weekOverview: List<WeekStatusDto>,
)

/** `BlockSummary` from contracts/blocks-api.yaml. */
data class BlockSummaryDto(
    val id: UUID,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weeks: Int,
    val workoutCount: Int,
    val currentWeek: Int?,
    val workoutsLeft: Int?,
)

/** `PlanStatus` from contracts/blocks-api.yaml (research R8). */
data class PlanStatusDto(
    val currentBlock: BlockSummaryDto?,
    val nextBlock: BlockSummaryDto?,
    val latestBlock: BlockSummaryDto?,
    val suggestedStartDate: LocalDate,
    val attention: String,
)

data class ClientDetailDto(
    val clientId: UUID,
    val firstName: String,
    val lastName: String,
    val self: Boolean,
    val plan: PlanStatusDto,
    /** "This week" of a client with a current block (006 FR-037). */
    val thisWeek: com.logit.backend.log.api.ThisWeekDto? = null,
    /** Finished blocks, newest first (008 FR-018). */
    val pastBlocks: List<com.logit.backend.progress.api.FinishedBlockDto> = emptyList(),
    /** The client's details entered at activation; null for the own training (012 FR-005, research R3). */
    val details: com.logit.backend.invite.domain.ClientDetailsDto? = null,
)
