package com.logit.backend.progress.api

import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.WeightMode
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// Models of 008 contracts/progress-api.yaml.

data class FinishedBlockDto(
    val id: UUID,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weeks: Int,
    val done: Int,
    val planned: Int,
)

data class ClientProgressDto(
    val since: LocalDate?,
    val workoutsDone: Int,
    val blocksFinished: Int,
    val averageCompletion: Int,
    val blocks: List<FinishedBlockDto>,
)

data class GoalDto(val kg: BigDecimal, val mode: WeightMode)

data class SessionSetDto(val number: Int, val amount: BigDecimal, val weightKg: BigDecimal?)

data class TopSetDto(val amount: BigDecimal, val weightKg: BigDecimal?)

data class SessionDto(
    val logId: UUID,
    val date: LocalDate,
    val sets: List<SessionSetDto>,
    val actualRpe: Int?,
    val topSet: TopSetDto,
    val estimatedOneRepMax: Int?,
    val personalRecord: Boolean,
)

data class ExerciseProgressDto(
    val exerciseId: UUID,
    val exerciseName: String,
    val unit: AmountUnit,
    val goal: GoalDto?,
    val blockStarts: List<LocalDate>,
    val sessions: List<SessionDto>,
)

data class WeekBarDto(val start: LocalDate, val workouts: Int, val current: Boolean)

data class ClientCompletionDto(
    val clientId: UUID,
    val firstName: String,
    val lastName: String,
    val done: Int,
    val planned: Int,
    val weeks: Int,
)

data class PersonalRecordDto(
    val clientId: UUID,
    val clientFirstName: String,
    val exerciseId: UUID,
    val exerciseName: String,
    val date: LocalDate,
    val unit: AmountUnit,
    val amount: BigDecimal,
    val weightKg: BigDecimal?,
    val gain: BigDecimal?,
)

data class CoachProgressDto(
    val month: String,
    val done: Int,
    val planned: Int,
    val activeClients: Int,
    val newRecords: Int,
    /** 010 FR-017: reviews of videos sent by the coach in the month. */
    val videosReviewed: Int = 0,
    val weeks: List<WeekBarDto>,
    val clients: List<ClientCompletionDto>,
    val records: List<PersonalRecordDto>,
)

/** An activity of a client's log (008 FR-022); the comment can describe pain, so it is never printed. */
data class ActivityItemDto(
    val type: String,
    val logId: UUID,
    val clientId: UUID,
    val clientFirstName: String,
    val workoutName: String,
    val at: Instant,
    val exerciseName: String? = null,
    val originalExerciseName: String? = null,
    val comment: String? = null,
    val actualRpe: Int? = null,
    val exerciseCount: Int? = null,
    /** 010 FR-018: the number of videos of an `UPLOADED` item. */
    val videoCount: Int? = null,
    val reviewState: String,
) {
    override fun toString() = "ActivityItemDto(type=$type, log=$logId)"
}

data class ActivityDto(val total: Int, val items: List<ActivityItemDto>)
