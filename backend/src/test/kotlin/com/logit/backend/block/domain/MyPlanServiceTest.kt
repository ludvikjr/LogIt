package com.logit.backend.block.domain

import com.logit.backend.block.domain.BlockTestData.TODAY
import com.logit.backend.block.domain.BlockTestData.block
import com.logit.backend.block.domain.BlockTestData.calendar
import com.logit.backend.block.persistence.Workout
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/** Current and next block of the client's plan and the block read model (005 FR-002, FR-023; research R2 – R4). */
class MyPlanServiceTest {
    private val calendar = calendar()
    private val calculator = MyPlanCalculator(calendar)

    @Test
    fun `no block means neither current nor next`() {
        val (current, next) = calculator.select(emptyList(), TODAY)
        assertNull(current)
        assertNull(next)
    }

    @Test
    fun `a block starting tomorrow is the next block`() {
        val b = block(TODAY.plusDays(1))
        val (current, next) = calculator.select(listOf(b), TODAY)
        assertNull(current)
        assertSame(b, next)
    }

    @Test
    fun `a block is current from its first to its last day and gone the day after`() {
        val b = block(TODAY, weeks = 2)
        assertSame(b, calculator.select(listOf(b), TODAY).first)
        assertEquals(1, calculator.clientBlock(b, emptyList(), TODAY).currentWeek)
        val lastDay = b.endDate
        val onLastDay = MyPlanCalculator(calendar(lastDay))
        assertSame(b, onLastDay.select(listOf(b), lastDay).first)
        assertEquals(2, onLastDay.clientBlock(b, emptyList(), lastDay).currentWeek)
        val dayAfter = lastDay.plusDays(1)
        val after = MyPlanCalculator(calendar(dayAfter)).select(listOf(b), dayAfter)
        assertNull(after.first)
        assertNull(after.second)
    }

    @Test
    fun `current and the earliest later block together`() {
        val current = block(TODAY.minusDays(7), weeks = 4)
        val later = block(current.endDate.plusDays(30))
        val next = block(current.endDate.plusDays(1))
        val (c, n) = calculator.select(listOf(current, later, next), TODAY)
        assertSame(current, c)
        assertSame(next, n)
    }

    @Test
    fun `block read model has weeks, workouts in order and counts`() {
        val b = block(TODAY.minusDays(7), weeks = 3)
        val first = BlockWorkout(Workout(UUID.randomUUID(), b.id, "Full body strength", 0, 45), exerciseCount = 7, supersetCount = 1)
        val second = BlockWorkout(Workout(UUID.randomUUID(), b.id, "Conditioning", 1), exerciseCount = 4, supersetCount = 0)
        val dto = calculator.clientBlock(b, listOf(first, second), TODAY)
        assertEquals("CURRENT", dto.status)
        assertEquals(2, dto.currentWeek)
        assertEquals(listOf("PAST", "CURRENT", "UPCOMING"), dto.weekOverview.map { it.status })
        assertEquals(listOf(0, 0, 0), dto.weekOverview.map { it.done })
        assertEquals(listOf(2, 2, 2), dto.weekOverview.map { it.planned })
        assertEquals(listOf("Full body strength", "Conditioning"), dto.workouts.map { it.name })
        assertEquals(listOf(45, null), dto.workouts.map { it.durationMinutes })
        assertEquals(listOf(7, 4), dto.workouts.map { it.exerciseCount })
        assertEquals(listOf(1, 0), dto.workouts.map { it.supersetCount })
        assertEquals(listOf(false, false), dto.workouts.map { it.doneThisWeek })
    }

    @Test
    fun `an upcoming block has no current week`() {
        val dto = calculator.clientBlock(block(TODAY.plusDays(3)), emptyList(), TODAY)
        assertEquals("UPCOMING", dto.status)
        assertNull(dto.currentWeek)
    }
}
