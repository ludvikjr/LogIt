package com.logit.app.log

import com.logit.app.block.Amount
import com.logit.app.block.AmountUnit
import com.logit.app.block.Rpe
import com.logit.app.block.SupersetInput
import com.logit.app.block.Weight
import com.logit.app.block.WeightMode
import com.logit.app.plan.BlockContext
import com.logit.app.plan.BlockStatus
import com.logit.app.plan.ClientExercise
import com.logit.app.plan.ClientWorkout
import com.logit.app.plan.Coach
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Today is the Wednesday of week 2 of a block that started on Wed Nov 4, 2026. */
val logToday = LocalDate(2026, 11, 13)
val startInstant = Instant.parse("2026-11-13T08:00:00Z")

val previewWorkout = ClientWorkout(
    id = "w1", name = "Full body strength", durationMinutes = 45,
    block = BlockContext("b1", "Strength Foundations", LocalDate(2026, 11, 4), BlockStatus.CURRENT, 2),
    coach = Coach("David"),
    supersets = listOf(SupersetInput("s1", 4)),
    exercises = listOf(
        ClientExercise("p1", "Barbell back squat", "s1", 4, AmountUnit.REPS, Amount(6.0), Rpe(7, 8), Weight(80.0, WeightMode.GOAL), "Brace", "e-squat"),
        ClientExercise("p2", "Pull-up", "s1", 4, AmountUnit.REPS, Amount(8.0), exerciseId = "e-pull"),
        ClientExercise("p3", "Deadlift", null, 3, AmountUnit.REPS, Amount(1.0, 3.0), Rpe(7, 9), Weight(180.0, WeightMode.CAP), exerciseId = "e-dl"),
        ClientExercise("p4", "Plank", null, 3, AmountUnit.S, Amount(45.0), exerciseId = "e-plank"),
    ),
)

fun activeWorkout(): ActiveWorkout = previewWorkout.toActiveWorkout("log1", "u1", today = logToday, weeks = 4)!!
