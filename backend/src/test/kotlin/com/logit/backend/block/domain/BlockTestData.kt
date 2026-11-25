package com.logit.backend.block.domain

import com.logit.backend.block.api.AmountDto
import com.logit.backend.block.api.BlockInput
import com.logit.backend.block.api.PlannedExerciseInput
import com.logit.backend.block.api.SupersetInput
import com.logit.backend.block.api.WorkoutInput
import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.common.config.LogItProperties
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

/** Builders shared by the block unit tests. */
object BlockTestData {
    val TODAY: LocalDate = LocalDate.of(2026, 11, 24)
    val EXERCISE: UUID = UUID.fromString("855e1318-63a9-51fe-9dd1-b8fa76c80351")

    fun calendar(today: LocalDate = TODAY) = BlockCalendar(
        Clock.fixed(today.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC),
        LogItProperties(publicBaseUrl = "http://localhost", mailFrom = "a@b.c", legal = LogItProperties.Legal("v1"), timeZone = ZoneOffset.UTC),
    )

    fun block(start: LocalDate, weeks: Int = 4, clientId: UUID = UUID.randomUUID(), name: String = "Block") =
        TrainingBlock(UUID.randomUUID(), clientId, UUID.randomUUID(), name, start, weeks, Instant.EPOCH, Instant.EPOCH)

    fun exercise(sets: Int = 3, supersetId: UUID? = null, amount: String = "10", unit: AmountUnit = AmountUnit.REPS) =
        PlannedExerciseInput(UUID.randomUUID(), EXERCISE, supersetId, sets, unit, AmountDto(BigDecimal(amount)))

    fun workout(vararg exercises: PlannedExerciseInput, supersets: List<SupersetInput> = emptyList(), name: String = "Full body") =
        WorkoutInput(UUID.randomUUID(), name, supersets, exercises.toList())

    fun input(vararg workouts: WorkoutInput, name: String = "Strength Foundations", start: LocalDate = TODAY, weeks: Int = 4) =
        BlockInput(UUID.randomUUID(), name, start, weeks, workouts.toList())
}
