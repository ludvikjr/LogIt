package com.logit.backend.block.domain

import com.logit.backend.block.domain.BlockTestData.TODAY
import com.logit.backend.block.domain.BlockTestData.block
import com.logit.backend.block.domain.BlockTestData.calendar
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Block calendar and plan status (research R4, R8; spec FR-001, FR-040). */
class PlanStatusTest {
    private val calendar = calendar()
    private val calculator = PlanStatusCalculator(calendar)

    @Test
    fun `weeks are counted from the start date`() {
        val b = block(TODAY.minusDays(7), weeks = 3) // Nov 17 – Dec 7
        assertEquals(BlockStatus.CURRENT, calendar.status(b))
        assertEquals(2, calendar.currentWeek(b))
        assertEquals(listOf(WeekState.PAST, WeekState.CURRENT, WeekState.UPCOMING), calendar.weeks(b).map { it.state })
        assertEquals(TODAY.plusDays(13), b.endDate)
        assertEquals(BlockStatus.UPCOMING, calendar.status(block(TODAY.plusDays(1))))
        assertEquals(BlockStatus.FINISHED, calendar.status(block(TODAY.minusDays(7), weeks = 1)))
        assertEquals(BlockStatus.CURRENT, calendar.status(block(TODAY.minusDays(6), weeks = 1)))
    }

    @Test
    fun `no block suggests today`() {
        val s = calculator.compute(emptyList(), emptyMap(), TODAY)
        assertNull(s.currentBlock)
        assertEquals(TODAY, s.suggestedStartDate)
        assertEquals("NONE", s.attention)
    }

    @Test
    fun `current block with week and workouts left, suggested start after it`() {
        val b = block(TODAY.minusDays(14), weeks = 6)
        val s = calculator.compute(listOf(b), mapOf(b.id to 4), TODAY)
        assertEquals(3, s.currentBlock?.currentWeek)
        assertEquals(16, s.currentBlock?.workoutsLeft)
        assertEquals(b.endDate.plusDays(1), s.suggestedStartDate)
        assertEquals(b.id, s.latestBlock?.id)
        assertEquals("NONE", s.attention)
    }

    @Test
    fun `ending with 4 or fewer workouts left and nothing planned (FR-040)`() {
        val lastWeek = block(TODAY.minusDays(21), weeks = 4)
        assertEquals("ENDING", calculator.compute(listOf(lastWeek), mapOf(lastWeek.id to 4), TODAY).attention)
        assertEquals("NONE", calculator.compute(listOf(lastWeek), mapOf(lastWeek.id to 5), TODAY).attention)
        val next = block(lastWeek.endDate.plusDays(1))
        val planned = calculator.compute(listOf(lastWeek, next), mapOf(lastWeek.id to 4, next.id to 4), TODAY)
        assertEquals("NONE", planned.attention)
        assertEquals(next.id, planned.nextBlock?.id)
        assertEquals(next.id, planned.latestBlock?.id)
    }

    @Test
    fun `ended when the latest block has finished`() {
        val ended = block(TODAY.minusDays(28), weeks = 2)
        val s = calculator.compute(listOf(ended), mapOf(ended.id to 3), TODAY)
        assertEquals("ENDED", s.attention)
        assertNull(s.currentBlock)
        assertEquals(TODAY, s.suggestedStartDate)
    }
}
