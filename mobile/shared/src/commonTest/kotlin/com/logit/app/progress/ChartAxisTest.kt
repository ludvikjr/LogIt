package com.logit.app.progress

import kotlin.test.Test
import kotlin.test.assertEquals

/** Round bounds and at most five ticks of the top-set chart (Figma 278:13145). */
class ChartAxisTest {
    @Test
    fun boundsAreRoundedToTheStep() {
        assertEquals(ChartAxis(60.0, 90.0, listOf(60.0, 70.0, 80.0, 90.0)), ChartAxis.of(60.0, 80.0 + 5))
        assertEquals(listOf(6.0, 8.0, 10.0, 12.0), ChartAxis.of(6.0, 12.0).ticks)
    }

    @Test
    fun aSingleValueStillHasARange() {
        val axis = ChartAxis.of(80.0, 80.0)
        assertEquals(true, axis.max > axis.min)
    }
}
