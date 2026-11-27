package com.logit.app.log

import com.logit.app.block.AmountUnit
import com.logit.app.block.Exercise
import com.logit.app.block.Prescription
import com.logit.app.block.Weight
import com.logit.app.block.WeightMode
import com.logit.app.block.exerciseLabels
import com.logit.app.block.Workout
import com.logit.app.plan.ClientWorkout
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import com.logit.app.video.LoggedVideoInput
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt
import kotlin.time.Instant

/** A set as typed: text fields, so that partial input survives the app being closed (006 research R4, R5). */
@Serializable
data class ActiveSet(val amount: String = "", val weight: String = "") {
    val amountValue: Double? get() = amount.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
    val weightValue: Double? get() = weight.replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 }

    /** A set counts as filled when its amount is entered (006 FR-012). */
    val filled: Boolean get() = amountValue != null
}

/**
 * A change request added during the workout, shown as "Pending" and sent with the saved log
 * (007 FR-034, FR-035); discarding the workout drops it.
 */
@Serializable
data class AddedRequest(val proposedName: String, val reason: String, val proposedExerciseId: String = "")

/** A video of an exercise of the workout in progress (010 FR-023). */
@Serializable
data class ActiveVideo(
    val id: String,
    val setNumber: Int,
    val durationSeconds: Int,
    /** The picked file, so a failed upload can be retried after the app restarts (research R4). */
    val source: String = "",
    val created: Boolean = false,
    val uploaded: Boolean = false,
)

/** An exercise of the workout in progress with its prescription snapshot (006 FR-011). */
@Serializable
data class ActiveExercise(
    val key: String,
    val plannedExerciseId: String? = null,
    val supersetKey: String? = null,
    val supersetRounds: Int? = null,
    val originalExerciseId: String,
    val originalName: String,
    val exerciseId: String,
    val exerciseName: String,
    val prescription: LogPrescription,
    val sets: List<ActiveSet>,
    val expanded: Boolean,
    val feedbackComment: String = "",
    val actualRpe: Int? = null,
    val request: AddedRequest? = null,
    /** The coach's weight target of the planned exercise, kept while it is swapped (006 FR-029). */
    val plannedWeight: Weight? = null,
    /** Videos added to the feedback (010 FR-001); their uploads run in the `UploadQueue`. */
    val videos: List<ActiveVideo> = emptyList(),
) {
    val swapped: Boolean get() = exerciseId != originalExerciseId
    val filledCount: Int get() = sets.count { it.filled }
    val completed: Boolean get() = sets.isNotEmpty() && sets.all { it.filled }
    val hasFeedback: Boolean get() = feedbackComment.isNotBlank() || actualRpe != null || videos.isNotEmpty()

    /** "Fill remaining sets" is offered once the first set is filled and another one is empty (006 FR-013). */
    val canFillRemaining: Boolean get() = sets.firstOrNull()?.filled == true && sets.drop(1).any { !it.filled }
}

/** Who logs the workout: the client, or the coach on the client's behalf (UC04 1a). */
@Serializable
data class LoggingFor(val clientId: String, val clientName: String)

/**
 * The workout in progress, kept on the device until it is saved or discarded (006 FR-017,
 * research R4). All operations return a new value.
 */
@Serializable
data class ActiveWorkout(
    val logId: String,
    val userId: String,
    val workoutId: String,
    val workoutName: String,
    val weekNumber: Int,
    val coachName: String,
    val blockStart: LocalDate,
    val blockWeeks: Int,
    val minDate: LocalDate,
    val maxDate: LocalDate,
    val date: LocalDate,
    val exercises: List<ActiveExercise>,
    val loggingFor: LoggingFor? = null,
    val startedAt: Instant? = null,
    val manualDurationSeconds: Int? = null,
    val checkIn: CheckIn? = null,
) {
    val started: Boolean get() = startedAt != null
    val anySetFilled: Boolean get() = exercises.any { it.filledCount > 0 }
    val labels: List<String> get() = exerciseLabels(exercises.map { it.supersetKey })

    fun exercise(key: String) = exercises.first { it.key == key }

    /** Whether the log date can still be saved today (006 FR-003, FR-017a). */
    fun saveableOn(today: LocalDate): Boolean = allowedLogDates(blockStart, blockWeeks, today)?.contains(date) == true

    fun start(checkIn: CheckIn, date: LocalDate, now: Instant) = copy(checkIn = checkIn, date = date, startedAt = now)

    fun setAmount(key: String, index: Int, text: String) = updateSet(key, index) { it.copy(amount = numeric(text)) }

    fun setWeight(key: String, index: Int, text: String) = updateSet(key, index) { it.copy(weight = numeric(text)) }

    fun clearSet(key: String, index: Int) = updateSet(key, index) { ActiveSet() }

    /** Copies the first set into every empty set of the exercise (006 FR-013). */
    fun fillRemaining(key: String) = update(key) { e ->
        val first = e.sets.first()
        if (!first.filled) e else e.copy(sets = e.sets.mapIndexed { i, s -> if (i == 0 || s.filled) s else first })
    }

    fun toggle(key: String) = update(key) { it.copy(expanded = !it.expanded) }

    fun feedback(key: String, comment: String, actualRpe: Int?) =
        update(key) { it.copy(feedbackComment = comment.take(COMMENT_MAX), actualRpe = actualRpe?.coerceIn(1, 10)) }

    fun addRequest(key: String, request: AddedRequest) = update(key) { it.copy(request = request) }

    /**
     * Swaps the exercise for today only (006 FR-029): same sets, amount, unit, RPE and note, no weight
     * target, the same place; filled sets are cleared.
     */
    fun swap(key: String, with: Exercise) = update(key) { e ->
        val plannedWeight = if (e.swapped) e.plannedWeight else e.prescription.weight
        if (with.id == e.originalExerciseId) {
            e.copy(
                exerciseId = e.originalExerciseId, exerciseName = e.originalName, prescription = e.prescription.copy(weight = plannedWeight),
                sets = e.sets.map { ActiveSet() }, plannedWeight = null,
            )
        } else {
            e.copy(
                exerciseId = with.id, exerciseName = with.name, prescription = e.prescription.copy(weight = null),
                sets = e.sets.map { ActiveSet() }, plannedWeight = plannedWeight,
            )
        }
    }

    fun withManualDuration(seconds: Int?) = copy(manualDurationSeconds = seconds)

    /** Seconds since the start, or the time entered by hand (006 FR-016a). */
    fun elapsedSeconds(now: Instant): Int =
        manualDurationSeconds ?: startedAt?.let { ((now - it).inWholeSeconds).toInt().coerceAtLeast(0) } ?: 0

    /** The log with filled sets only; empty sets and exercises are skipped (006 FR-014, FR-018). */
    /** [created] tells which videos exist on the server; the others are not listed (010 research R4). */
    fun toInput(now: Instant, created: (String) -> Boolean = { true }): WorkoutLogInput {
        val start = startedAt ?: now
        val duration = elapsedSeconds(now).coerceIn(MIN_DURATION, MAX_DURATION)
        return WorkoutLogInput(
            id = logId,
            date = date,
            startedAt = start,
            finishedAt = maxOf(now, start),
            durationSeconds = duration,
            durationManual = manualDurationSeconds != null,
            checkIn = checkIn ?: CheckIn(),
            exercises = exercises.map { e ->
                LoggedExerciseInput(
                    plannedExerciseId = e.plannedExerciseId,
                    supersetKey = e.supersetKey,
                    supersetRounds = e.supersetRounds,
                    originalExerciseId = e.originalExerciseId,
                    exerciseId = e.exerciseId,
                    prescription = e.prescription,
                    sets = e.sets.mapIndexedNotNull { i, s -> s.amountValue?.let { LoggedSet(i + 1, it, s.weightValue) } },
                    feedbackComment = e.feedbackComment.trim().ifEmpty { null },
                    actualRpe = e.actualRpe,
                    changeRequest = e.request?.takeIf { it.proposedExerciseId.isNotEmpty() && !e.swapped }
                        ?.let { ChangeRequestInput(it.proposedExerciseId, it.reason) },
                    videos = e.videos.filter { created(it.id) }.map { LoggedVideoInput(it.id, it.setNumber) },
                )
            },
        )
    }

    fun addVideo(key: String, video: ActiveVideo) = update(key) { it.copy(videos = it.videos + video) }

    fun removeVideo(key: String, id: String) = update(key) { e -> e.copy(videos = e.videos.filterNot { it.id == id }) }

    /** Keeps the upload progress of a video with the workout (research R4). */
    fun markVideo(id: String, created: Boolean, uploaded: Boolean) = copy(
        exercises = exercises.map { e ->
            if (e.videos.none { it.id == id }) e else e.copy(videos = e.videos.map { if (it.id == id) it.copy(created = created, uploaded = uploaded) else it })
        },
    )

    private fun update(key: String, change: (ActiveExercise) -> ActiveExercise) =
        copy(exercises = exercises.map { if (it.key == key) change(it) else it })

    private fun updateSet(key: String, index: Int, change: (ActiveSet) -> ActiveSet) =
        update(key) { e -> e.copy(sets = e.sets.mapIndexed { i, s -> if (i == index) change(s) else s }) }

    companion object {
        const val COMMENT_MAX = 1000
        const val MIN_DURATION = 60
        const val MAX_DURATION = 43_200

        /** Keeps digits and one decimal separator. */
        fun numeric(text: String): String {
            val cleaned = text.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
            val dot = cleaned.indexOf('.')
            return (if (dot < 0) cleaned else cleaned.substring(0, dot + 1) + cleaned.substring(dot + 1).replace(".", "")).take(8)
        }
    }
}

/**
 * Days a log can have (006 FR-003, as the backend's `LogValidator.allowedDates`): from the start of
 * the current block week to today; on the first day of a week also the previous week.
 */
fun allowedLogDates(blockStart: LocalDate, weeks: Int, today: LocalDate): ClosedRange<LocalDate>? {
    val end = blockStart.plus(DatePeriod(days = weeks * 7 - 1))
    if (today < blockStart || today > end.plus(DatePeriod(days = 1))) return null
    val daysFromStart = blockStart.daysUntil(today)
    val weekStart = blockStart.plus(DatePeriod(days = daysFromStart / 7 * 7))
    val from = if (today == weekStart && today > blockStart) weekStart.minus(DatePeriod(days = 7)) else weekStart
    val to = minOf(today, end)
    return if (from > to) null else from..to
}

/** The workout of the preview as a workout in progress of the client (006 research R2). */
fun ClientWorkout.toActiveWorkout(logId: String, userId: String, today: LocalDate, weeks: Int = block.weeks): ActiveWorkout? {
    val dates = allowedLogDates(block.startDate, weeks, today) ?: return null
    val rounds = supersets.associate { it.id to it.rounds }
    return ActiveWorkout(
        logId = logId, userId = userId, workoutId = id, workoutName = name, weekNumber = block.currentWeek ?: 1,
        coachName = coach.firstName, blockStart = block.startDate, blockWeeks = weeks, minDate = dates.start, maxDate = dates.endInclusive, date = dates.endInclusive,
        exercises = exercises.map { e ->
            ActiveExercise(
                key = e.id, plannedExerciseId = e.id, supersetKey = e.supersetId, supersetRounds = e.supersetId?.let { rounds[it] ?: e.sets },
                originalExerciseId = e.exerciseId, originalName = e.exerciseName, exerciseId = e.exerciseId, exerciseName = e.exerciseName,
                prescription = LogPrescription(e.sets, e.unit, e.amount, e.rpe, e.weight, e.note),
                sets = List(e.sets) { ActiveSet() }, expanded = e.supersetId == null,
            )
        },
    )
}

/** A workout of the coach's block as a workout in progress logged for the client (UC04 1a), or as the coach's own workout when [client] is null. */
fun Workout.toActiveWorkout(
    logId: String,
    coachId: String,
    coachName: String,
    client: LoggingFor?,
    blockStart: LocalDate,
    weeks: Int,
    weekNumber: Int,
    today: LocalDate,
): ActiveWorkout? {
    val dates = allowedLogDates(blockStart, weeks, today) ?: return null
    val rounds = supersets.associate { it.id to it.rounds }
    return ActiveWorkout(
        logId = logId, userId = coachId, workoutId = id, workoutName = name, weekNumber = weekNumber, coachName = coachName,
        blockStart = blockStart, blockWeeks = weeks,
        minDate = dates.start, maxDate = dates.endInclusive, date = dates.endInclusive, loggingFor = client,
        exercises = exercises.map { p ->
            ActiveExercise(
                key = p.id, plannedExerciseId = p.id, supersetKey = p.supersetId, supersetRounds = p.supersetId?.let { rounds[it] ?: p.sets },
                originalExerciseId = p.exerciseId, originalName = p.exercise.name, exerciseId = p.exerciseId, exerciseName = p.exercise.name,
                prescription = LogPrescription(p.sets, p.unit, p.amount, p.rpe, p.weight, p.note),
                sets = List(p.sets) { ActiveSet() }, expanded = p.supersetId == null,
            )
        },
    )
}

/** The prescription in the shape of `004` for formatting with `BlockTexts`. */
fun LogPrescription.toPrescription() = Prescription(
    sets = sets,
    unit = unit,
    amountMin = amount.min,
    amountMax = amount.max,
    rpeMin = rpe?.min,
    rpeMax = rpe?.max,
    weightKg = weight?.kg,
    weightMode = weight?.mode ?: WeightMode.GOAL,
    note = note.orEmpty(),
)

/** Band of the actual RPE (006 FR-025): 1–3 Easy, 4–6 Moderate, 7–8 Hard, 9–10 Very hard. */
fun rpeBand(rpe: Int): String = when (rpe) {
    in 1..3 -> "Easy"
    in 4..6 -> "Moderate"
    in 7..8 -> "Hard"
    else -> "Very hard"
}

/** Sleep hours parsed from the check-in field: 0–24 in steps of 0.5 (006 FR-004). */
fun parseSleep(text: String): Double? {
    val value = text.replace(',', '.').toDoubleOrNull() ?: return null
    return value.takeIf { it in 0.0..24.0 && (value * 2).roundToInt().toDouble() == value * 2 }
}

/** Whether the amount unit is entered as a whole number (006 FR-016). */
val AmountUnit.wholeNumbers: Boolean get() = this != AmountUnit.MIN && this != AmountUnit.KM
