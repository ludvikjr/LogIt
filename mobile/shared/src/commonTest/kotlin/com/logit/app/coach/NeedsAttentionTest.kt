package com.logit.app.coach

import com.logit.app.block.Attention
import com.logit.app.block.BlockSummary
import com.logit.app.block.PlanStatus
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** Rows of "Needs attention" on the coach home (004 US6, FR-040, FR-040a). */
class NeedsAttentionTest {
    private val start = LocalDate(2026, 11, 2)

    private fun client(id: String, plan: PlanStatus) = ActiveClient(id, "Name$id", "Last", plan)

    @Test
    fun endedAndEndingClientsAreListedWithTheirUrgency() {
        val ended = client("1", PlanStatus(latestBlock = BlockSummary("b1", "Base", start, LocalDate(2026, 11, 15), 2, 3), suggestedStartDate = start, attention = Attention.ENDED))
        val lastWeek = client(
            "2",
            PlanStatus(currentBlock = BlockSummary("b2", "Base", start, LocalDate(2026, 11, 22), 3, 4, currentWeek = 3, workoutsLeft = 2), suggestedStartDate = start, attention = Attention.ENDING),
        )
        val soon = client(
            "3",
            PlanStatus(currentBlock = BlockSummary("b3", "Base", start, LocalDate(2026, 11, 29), 4, 2, currentWeek = 3, workoutsLeft = 3), suggestedStartDate = start, attention = Attention.ENDING),
        )
        val fine = client("4", PlanStatus(suggestedStartDate = start, attention = Attention.NONE))
        val rows = attentionRows(listOf(fine, soon, lastWeek, ended))
        assertEquals(listOf("1", "2", "3"), rows.map { it.clientId })
        assertEquals("Block ended Nov 15 · nothing planned", rows[0].caption)
        assertEquals("Last week · block ends Nov 22", rows[1].caption)
        assertEquals("Block ends Nov 29", rows[2].caption)
        assertEquals(listOf(true, true, false), rows.map { it.urgent })
        assertEquals(listOf(0, 2, 3), rows.map { it.workoutsLeft })
    }
}
