package com.logit.app.progress

import com.logit.app.block.LogRef
import com.logit.app.block.WeekStatus
import com.logit.app.core.network.ApiResult
import com.logit.app.plan.ClientBlock
import com.logit.app.testing.FakeProgressApi
import com.logit.app.testing.MainDispatcherTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A past block opened by the coach (008 FR-006, 007 FR-029). */
class BlockHistoryViewModelTest : MainDispatcherTest() {

    @Test
    fun aLogThatAwaitsOrHadAReviewOpensTheReview() {
        val start = LocalDate(2026, 10, 5)
        val week = WeekStatus(
            1, start, LocalDate(2026, 10, 11), 3, 3, "PAST",
            logs = listOf(
                LogRef("w1", "reviewed", start, reviewState = "REVIEWED"),
                LogRef("w2", "waiting", start, reviewState = "WAITING"),
                LogRef("w3", "plain", start),
            ),
        )
        val api = FakeProgressApi().apply {
            historyResult = ApiResult.Success(ClientBlock("b1", "Strength", start, LocalDate(2026, 11, 1), 4, "FINISHED", weekOverview = listOf(week)))
        }
        val vm = BlockHistoryViewModel(api, "b1").also { it.refresh() }
        assertTrue(vm.opensReview("reviewed"))
        assertTrue(vm.opensReview("waiting"))
        assertFalse(vm.opensReview("plain"))
        assertFalse(vm.opensReview("unknown"))
    }
}
