package com.logit.backend.log.api

import com.logit.backend.block.api.AmountDto
import com.logit.backend.block.api.RpeDto
import com.logit.backend.block.api.WeightDto
import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.feedback.api.ChangeRequestDto
import com.fasterxml.jackson.annotation.JsonInclude
import com.logit.backend.video.api.LoggedVideoInput
import com.logit.backend.video.api.VideoDto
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
    /** Sent with the saved log (007 FR-035). */
    val changeRequest: ChangeRequestInput? = null,
    /** Videos uploaded during the workout, attached by the save (010 research R3). */
    val videos: List<LoggedVideoInput> = emptyList(),
) {
    /** Comments and reasons can describe pain (007 FR-010): never in `toString`. */
    override fun toString() = "LoggedExerciseInput(planned=$plannedExerciseId, exercise=$exerciseId, sets=${sets.size})"
}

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
    /** 010: the videos of the exercise with playback URLs for the reader. */
    val videos: List<VideoDto> = emptyList(),
    /** 013 FR-007: the change request the client sent with the exercise, pending or answered. */
    val changeRequest: ChangeRequestDto? = null,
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
    /** The coach's feedback on the log for the summary (007 FR-024, research R8); null without any. */
    val feedback: FeedbackSummaryDto? = null,
    /** 013 research R1: the first name of the block's coach, for the avatar of the coach note. */
    val coachFirstName: String = "",
)

/** 007 `FeedbackSummary`: `COMMENTED` with coach comments only, `REVIEWED` with the overall feedback. */
data class FeedbackSummaryDto(val state: String, val coachFirstName: String, val commentCount: Int)

/**
 * An item of recent activity: `WORKOUT_LOGGED` (006) with the log fields, or `WORKOUT_REVIEWED`
 * (007 FR-022) with the coach, the comment count and whether the client has not opened it yet.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
data class ActivityItemDto(
    val type: String,
    val logId: UUID,
    val date: LocalDate,
    val workoutName: String,
    val durationSeconds: Int? = null,
    val exerciseCount: Int? = null,
    val loggedByCoach: Boolean? = null,
    val loggedByName: String? = null,
    val coachName: String? = null,
    val commentCount: Int? = null,
    val isNew: Boolean? = null,
)

/** A change request of a logged exercise (007 contracts/feedback-api.yaml `ChangeRequestInput`). */
data class ChangeRequestInput(val proposedExerciseId: UUID? = null, val reason: String? = null) {
    override fun toString() = "ChangeRequestInput(proposed=$proposedExerciseId)"
}

/** A logged workout of a week (005 `WeekStatus.logs`, 006 research R7). */
data class LogRefDto(
    val workoutId: UUID,
    val logId: UUID,
    val date: LocalDate,
    val loggedByCoach: Boolean,
    val hasFeedback: Boolean = false,
    /** `NONE`, `WAITING` or `REVIEWED`: the coach opens the review of a waiting or reviewed log (008 FR-006). */
    val reviewState: String = "NONE",
)

data class ThisWeekWorkoutDto(
    val id: UUID,
    val name: String,
    val position: Int,
    val completedOn: LocalDate?,
    val logId: UUID?,
    val loggedByCoach: Boolean,
    /** `NONE`, `WAITING` or `REVIEWED` (007 FR-029). */
    val reviewState: String = "NONE",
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
