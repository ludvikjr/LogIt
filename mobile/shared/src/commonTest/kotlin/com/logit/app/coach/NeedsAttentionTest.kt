package com.logit.app.coach

import kotlin.test.assertNull
import kotlin.test.assertTrue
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

    @Test
    fun theHeroCountsClientsAndInviteRequestsAndHidesEmptyChips() {
        val rows = listOf(
            AttentionRow("1", "A", "", 0, AttentionKind.ENDED),
            AttentionRow("2", "B", "", 0, AttentionKind.ENDED),
            AttentionRow("3", "C", "", 2, AttentionKind.LAST_WEEK),
            AttentionRow("4", "D", "", 1, AttentionKind.LAST_WEEK),
            AttentionRow("5", "E", "", 4, AttentionKind.ENDING),
        )
        val summary = attentionSummary(rows, requests = 1)!!
        assertEquals(6, summary.clients)
        assertEquals(listOf("2 blocks ended", "2 ending this week", "1 invite expired"), summary.chips().map { it.first })
        assertEquals(listOf("1 block ended"), attentionSummary(rows.take(1), requests = 0)!!.chips().map { it.first })
        assertEquals(null, attentionSummary(emptyList(), requests = 0))
    }

    @Test
    fun withNothingToAttendToTheHeroIsAllOnTrackOrInvitesTheFirstClient() {
        val running = client("1", PlanStatus(currentBlock = BlockSummary("b1", "Base", start, LocalDate(2026, 12, 20), 3, 4, currentWeek = 1, workoutsLeft = 9), suggestedStartDate = start))
        val noBlock = client("2", PlanStatus(suggestedStartDate = start))
        val pending = InvitedClient("3", "C", "D", "c@x", "2026-12-01T00:00:00Z", "2026-12-08T00:00:00Z", InviteStatus.PENDING)
        val onTrack = homeHero(ClientsState(loading = false, active = listOf(running, noBlock), invites = listOf(pending)))
        assertEquals(HomeHero.OnTrack(clients = 2, blocksRunning = 1, invitesPending = 1), onTrack)
        assertEquals(listOf("1 block running", "1 invite pending"), (onTrack as HomeHero.OnTrack).chips().map { it.first })

        val first = homeHero(ClientsState(loading = false)) as HomeHero.FirstClient
        assertTrue(first.text().startsWith("Send an invite by email."))
        val waiting = homeHero(ClientsState(loading = false, invites = listOf(pending, pending.copy(clientId = "4")))) as HomeHero.FirstClient
        assertTrue(waiting.text().startsWith("2 invites sent."))

        assertNull(homeHero(ClientsState(loading = true)))
        assertNull(homeHero(ClientsState(loading = false, loadFailed = true)))
    }

    @Test
    fun rowsKnowWhyTheClientNeedsAttention() {
        val lastWeek = client(
            "2",
            PlanStatus(currentBlock = BlockSummary("b2", "Base", start, LocalDate(2026, 11, 22), 3, 4, currentWeek = 3, workoutsLeft = 2), suggestedStartDate = start, attention = Attention.ENDING),
        )
        val soon = client(
            "3",
            PlanStatus(currentBlock = BlockSummary("b3", "Base", start, LocalDate(2026, 11, 29), 4, 2, currentWeek = 3, workoutsLeft = 3), suggestedStartDate = start, attention = Attention.ENDING),
        )
        assertEquals(listOf(AttentionKind.LAST_WEEK, AttentionKind.ENDING), attentionRows(listOf(lastWeek, soon)).map { it.kind })
    }
}
