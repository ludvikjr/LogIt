package com.logit.app.plan

import com.logit.app.block.Amount
import com.logit.app.block.AmountUnit
import com.logit.app.block.Rpe
import com.logit.app.block.SupersetInput
import com.logit.app.block.WeekStatus
import com.logit.app.block.Weight
import com.logit.app.block.WeightMode
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** A block starting on Wednesday Nov 4, 2026 with 3 weeks; today is in [week]. */
fun clientBlock(week: Int? = 2, start: LocalDate = LocalDate(2026, 11, 4), weeks: Int = 3, workouts: List<WorkoutSummary> = defaultWorkouts): ClientBlock =
    ClientBlock(
        id = "b1", name = "Strength Foundations", startDate = start, endDate = start.plus(DatePeriod(days = weeks * 7 - 1)), weeks = weeks,
        status = if (week == null) BlockStatus.UPCOMING else BlockStatus.CURRENT, currentWeek = week,
        weekOverview = (1..weeks).map { n ->
            val s = start.plus(DatePeriod(days = (n - 1) * 7))
            WeekStatus(n, s, s.plus(DatePeriod(days = 6)), 0, workouts.size, when {
                week == null || n > week -> WeekState.UPCOMING
                n == week -> WeekState.CURRENT
                else -> WeekState.PAST
            })
        },
        workouts = workouts,
    )

val defaultWorkouts = listOf(
    WorkoutSummary("w1", "Full body strength", 0, 45, 7, 2),
    WorkoutSummary("w2", "Conditioning", 1, null, 4, 0),
)

val supersetWorkout = ClientWorkout(
    id = "w1", name = "Full body strength", durationMinutes = 45,
    block = BlockContext("b1", "Strength Foundations", LocalDate(2026, 11, 4), BlockStatus.CURRENT, 2),
    coach = Coach("David"),
    supersets = listOf(SupersetInput("s1", 4)),
    exercises = listOf(
        ClientExercise("p1", "Barbell back squat", "s1", 4, AmountUnit.REPS, Amount(6.0), Rpe(7, 8), Weight(80.0, WeightMode.GOAL), "Brace"),
        ClientExercise("p2", "Romanian deadlift", "s1", 4, AmountUnit.REPS, Amount(8.0)),
        ClientExercise("p3", "Pull-up", "s1", 4, AmountUnit.REPS, Amount(8.0)),
        ClientExercise("p4", "Deadlift", null, 3, AmountUnit.REPS, Amount(1.0, 3.0), Rpe(7, 9), Weight(180.0, WeightMode.CAP)),
        ClientExercise("p5", "Plank", null, 3, AmountUnit.S, Amount(45.0)),
    ),
)
