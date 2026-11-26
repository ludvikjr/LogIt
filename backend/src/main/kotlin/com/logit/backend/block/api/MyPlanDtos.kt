package com.logit.backend.block.api

import com.logit.backend.block.persistence.AmountUnit
import java.time.LocalDate
import java.util.UUID

// Read models of the caller's own plan (005 contracts/plan-api.yaml, data-model.md Read models).

data class CoachDto(val firstName: String)

data class WorkoutSummaryDto(
    val id: UUID,
    val name: String,
    val position: Int,
    val durationMinutes: Int?,
    val exerciseCount: Int,
    val supersetCount: Int,
    /** Completed in the current week (006 research R7). */
    val doneThisWeek: Boolean,
    val completedOn: LocalDate? = null,
    val logId: UUID? = null,
    val loggedByCoach: Boolean = false,
    /** Coach feedback on the log of the current week (007 FR-037). */
    val hasFeedback: Boolean = false,
)

data class ClientBlockDto(
    val id: UUID,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weeks: Int,
    val status: String,
    val currentWeek: Int?,
    val weekOverview: List<WeekStatusDto>,
    val workouts: List<WorkoutSummaryDto>,
)

data class PlanDto(
    val today: LocalDate,
    val coach: CoachDto,
    val currentBlock: ClientBlockDto?,
    val nextBlock: ClientBlockDto?,
)

data class BlockContextDto(val id: UUID, val name: String, val startDate: LocalDate, val status: String, val currentWeek: Int?, val weeks: Int)

data class ClientExerciseDto(
    val id: UUID,
    /** Library exercise of the plan; logs reference it (006). */
    val exerciseId: UUID,
    val exerciseName: String,
    val supersetId: UUID?,
    val sets: Int,
    val unit: AmountUnit,
    val amount: AmountDto,
    val rpe: RpeDto?,
    val weight: WeightDto?,
    val note: String?,
)

data class ClientWorkoutDto(
    val id: UUID,
    val name: String,
    val durationMinutes: Int?,
    val block: BlockContextDto,
    val coach: CoachDto,
    val supersets: List<SupersetDto>,
    val exercises: List<ClientExerciseDto>,
    /** Logged in the current week; "Start workout" is offered only when false (006 FR-001). */
    val doneThisWeek: Boolean = false,
    val logId: UUID? = null,
)
