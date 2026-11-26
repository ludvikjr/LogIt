package com.logit.backend.log.api

import com.logit.backend.block.api.AmountDto
import com.logit.backend.block.api.RpeDto
import com.logit.backend.block.api.WeightDto
import com.logit.backend.block.persistence.AmountUnit
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// Models of 006 contracts/logging-api.yaml. Input fields are nullable so that missing values become
// validation errors instead of parse errors.

data class PrescriptionDto(
    val sets: Int? = null,
    val unit: AmountUnit? = null,
    val amount: AmountDto? = null,
    val rpe: RpeDto? = null,
    val weight: WeightDto? = null,
    val note: String? = null,
)

data class LoggedSetDto(val number: Int? = null, val amount: BigDecimal? = null, val weightKg: BigDecimal? = null)

data class LoggedExerciseInput(
    val plannedExerciseId: UUID? = null,
    val supersetKey: UUID? = null,
    val supersetRounds: Int? = null,
    val originalExerciseId: UUID? = null,
    val exerciseId: UUID? = null,
    val prescription: PrescriptionDto? = null,
    val sets: List<LoggedSetDto> = emptyList(),
    val feedbackComment: String? = null,
    val actualRpe: Int? = null,
)

/** Health data (006 FR-006): the values never appear in `toString` and so never in logs. */
data class CheckInDto(val sleepHours: BigDecimal? = null, val pain: String? = null, val otherFactors: String? = null) {
    override fun toString() = "CheckInDto(***)"
}

data class WorkoutLogInput(
    val id: UUID? = null,
    val date: LocalDate? = null,
    val startedAt: Instant? = null,
    val finishedAt: Instant? = null,
    val durationSeconds: Int? = null,
    val durationManual: Boolean? = null,
    val checkIn: CheckInDto? = null,
    val exercises: List<LoggedExerciseInput> = emptyList(),
)

data class LoggedExerciseDto(
    val id: UUID,
    val plannedExerciseId: UUID?,
    val supersetKey: UUID?,
    val supersetRounds: Int?,
    val originalExerciseId: UUID,
    val originalExerciseName: String,
    val exerciseId: UUID,
    val exerciseName: String,
    val swapped: Boolean,
    val prescription: PrescriptionDto,
    val sets: List<LoggedSetDto>,
    val feedbackComment: String?,
    val actualRpe: Int?,
)

data class WeekProgressDto(val number: Int, val startDate: LocalDate, val endDate: LocalDate, val done: Int, val planned: Int)

data class WorkoutLogDto(
    val id: UUID,
    val clientId: UUID,
    val workoutId: UUID,
    val workoutName: String,
    val blockId: UUID,
    val date: LocalDate,
    val startedAt: Instant,
    val finishedAt: Instant,
    val durationSeconds: Int,
    val durationManual: Boolean,
    val loggedByCoach: Boolean,
    val loggedByName: String,
    val checkIn: CheckInDto,
    val exercises: List<LoggedExerciseDto>,
    val week: WeekProgressDto,
)

data class ActivityItemDto(
    val type: String,
    val logId: UUID,
    val date: LocalDate,
    val workoutName: String,
    val durationSeconds: Int,
    val exerciseCount: Int,
    val loggedByCoach: Boolean,
    val loggedByName: String,
)

data class ChangeRequestInput(
    val id: UUID? = null,
    val workoutId: UUID? = null,
    val plannedExerciseId: UUID? = null,
    val originalExerciseId: UUID? = null,
    val proposedExerciseId: UUID? = null,
    val reason: String? = null,
)

data class ChangeRequestDto(
    val id: UUID,
    val workoutId: UUID,
    val plannedExerciseId: UUID?,
    val originalExerciseId: UUID,
    val proposedExerciseId: UUID,
    val proposedExerciseName: String,
    val reason: String,
    val status: String,
    val createdAt: Instant,
)

/** A logged workout of a week (005 `WeekStatus.logs`, 006 research R7). */
data class LogRefDto(val workoutId: UUID, val logId: UUID, val date: LocalDate, val loggedByCoach: Boolean)

data class ThisWeekWorkoutDto(
    val id: UUID,
    val name: String,
    val position: Int,
    val completedOn: LocalDate?,
    val logId: UUID?,
    val loggedByCoach: Boolean,
)

/** "This week" of the coach's client detail (006 FR-037). */
data class ThisWeekDto(
    val number: Int,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val done: Int,
    val planned: Int,
    val workouts: List<ThisWeekWorkoutDto>,
)
