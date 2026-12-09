package com.logit.app.feedback

import com.logit.app.block.Amount
import com.logit.app.block.AmountUnit
import com.logit.app.log.CheckIn
import com.logit.app.log.LogPrescription
import com.logit.app.log.LoggedExercise
import com.logit.app.log.LoggedSet
import com.logit.app.log.WeekProgress
import com.logit.app.log.WorkoutLog
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

val savedAt: Instant = Instant.parse("2026-11-16T10:16:00Z")

fun loggedExercise(id: String, name: String, sets: List<LoggedSet>, superset: String? = null) = LoggedExercise(
    id = id, supersetKey = superset, originalExerciseId = "o-$id", originalExerciseName = name, exerciseId = "e-$id", exerciseName = name,
    prescription = LogPrescription(3, AmountUnit.REPS, Amount(5.0)), sets = sets,
)

/** A log with a superset (1a, 1b) and two single exercises (2, 3); 1b and 3 await feedback, 3 was not performed. */
fun review(
    state: String = "WAITING",
    feedback: OverallFeedback? = null,
    comment: CoachComment? = null,
    request: String = "PENDING",
    requestComment: CoachComment? = null,
) = WorkoutReview(
    log = WorkoutLog(
        id = "l1", clientId = "c1", workoutId = "w1", workoutName = "Full body strength", blockId = "b1", date = LocalDate(2026, 11, 16),
        startedAt = savedAt, finishedAt = savedAt, durationSeconds = 2820, checkIn = CheckIn(7.5),
        week = WeekProgress(3, LocalDate(2026, 11, 16), LocalDate(2026, 11, 22), 1, 3),
        exercises = listOf(
            loggedExercise("x1", "Squat", listOf(LoggedSet(1, 6.0, 80.0)), superset = "s"),
            loggedExercise("x2", "Pull-up", listOf(LoggedSet(1, 8.0)), superset = "s"),
            loggedExercise("x3", "Deadlift", listOf(LoggedSet(1, 3.0, 170.0))),
            loggedExercise("x4", "Row", emptyList()),
        ),
    ),
    clientFirstName = "Ludvik", clientLastName = "Novák", savedAt = savedAt, state = state,
    exercises = listOf(
        ExerciseFeedback("x1"),
        ExerciseFeedback("x2", awaitingFeedback = true, clientComment = "Grind", actualRpe = 8, coachComment = comment),
        ExerciseFeedback("x3"),
        ExerciseFeedback("x4", awaitingFeedback = true, changeRequest = ChangeRequest("e9", "Front squat", "Back", request), coachComment = requestComment),
    ),
    feedback = feedback,
)
