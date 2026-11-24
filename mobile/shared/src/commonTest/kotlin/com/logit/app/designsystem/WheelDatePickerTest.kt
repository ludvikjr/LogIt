package com.logit.app.designsystem

import com.logit.app.designsystem.components.clampedDate
import com.logit.app.designsystem.components.daysInMonth
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** Date arithmetic of the wheel date picker (research R9). */
class WheelDatePickerTest {
    private val max = LocalDate(2026, 11, 24)

    @Test
    fun daysInMonthHandlesLeapYears() {
        assertEquals(29, daysInMonth(2024, 2))
        assertEquals(28, daysInMonth(2025, 2))
        assertEquals(31, daysInMonth(2025, 12))
        assertEquals(30, daysInMonth(2025, 11))
    }

    @Test
    fun dayIsLimitedToTheMonthAndTheDateToTheMaximum() {
        assertEquals(LocalDate(2025, 2, 28), clampedDate(2025, 2, 31, max))
        assertEquals(LocalDate(1996, 3, 4), clampedDate(1996, 3, 4, max))
        assertEquals(max, clampedDate(2026, 12, 1, max))
    }
}
