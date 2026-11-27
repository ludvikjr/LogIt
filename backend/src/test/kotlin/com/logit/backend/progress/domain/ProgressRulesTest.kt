package com.logit.backend.progress.domain

import com.logit.backend.block.persistence.AmountUnit
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 008 FR-010, FR-011 (constitution VII: 1RM and personal records). */
class ProgressRulesTest {
    private fun s(amount: String, kg: String? = null) = SetValue(BigDecimal(amount), kg?.let(::BigDecimal))

    @Test
    fun `the top set is the heaviest, ties by more reps, without weight the highest amount`() {
        assertEquals(s("6", "80"), ProgressRules.topSet(listOf(s("8", "75"), s("5", "80"), s("6", "80"))))
        assertEquals(s("12"), ProgressRules.topSet(listOf(s("10"), s("12"), s("8"))))
        assertEquals(s("3", "20"), ProgressRules.topSet(listOf(s("15"), s("3", "20"))))
        assertNull(ProgressRules.topSet(emptyList()))
    }

    @Test
    fun `the Epley 1RM uses the heaviest set up to 12 reps`() {
        assertEquals(93, ProgressRules.oneRepMax(listOf(s("6", "77.5"), s("8", "70")), AmountUnit.REPS)) // 77.5 × 1.2 = 93
        assertEquals(96, ProgressRules.oneRepMax(listOf(s("6", "80")), AmountUnit.REPS))
        assertEquals(80, ProgressRules.oneRepMax(listOf(s("15", "100"), s("10", "60")), AmountUnit.REPS)) // 60 × 1.333…
        assertNull(ProgressRules.oneRepMax(listOf(s("15", "100")), AmountUnit.REPS))
        assertNull(ProgressRules.oneRepMax(listOf(s("10")), AmountUnit.REPS))
        assertNull(ProgressRules.oneRepMax(listOf(s("45", "10")), AmountUnit.S))
    }

    @Test
    fun `a record beats every earlier top set, the first session and ties are not records`() {
        val tops = listOf(s("6", "70"), s("6", "75"), null, s("8", "75"), s("5", "72.5"), s("6", "77.5"))
        assertEquals(listOf(false, true, false, false, false, true), ProgressRules.records(tops))
        assertEquals(listOf(false, true, false), ProgressRules.records(listOf(s("8"), s("10"), s("9"))))
    }
}
