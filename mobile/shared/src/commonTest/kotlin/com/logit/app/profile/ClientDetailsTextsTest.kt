package com.logit.app.profile

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** 012 FR-001 – FR-007, research R5. */
class ClientDetailsTextsTest {
    private val born = LocalDate(1996, 3, 4)
    private val details = ClientDetails("jana@example.com", born, 182, 80.0, null, LocalDate(2026, 7, 14))

    @Test
    fun `the age changes on the birthday`() {
        assertEquals(29, ClientDetailsTexts.age(born, LocalDate(2026, 3, 3)))
        assertEquals(30, ClientDetailsTexts.age(born, LocalDate(2026, 3, 4)))
        assertEquals(30, ClientDetailsTexts.age(born, LocalDate(2026, 12, 6)))
        assertEquals(29, ClientDetailsTexts.age(born, LocalDate(2026, 2, 28)))
    }

    @Test
    fun `a birthday on 29 February counts from 1 March in other years`() {
        val leap = LocalDate(2000, 2, 29)
        assertEquals(25, ClientDetailsTexts.age(leap, LocalDate(2026, 2, 28)))
        assertEquals(26, ClientDetailsTexts.age(leap, LocalDate(2026, 3, 1)))
    }

    @Test
    fun `texts of the rows`() {
        assertEquals("Mar 4, 1996 · 30 years", ClientDetailsTexts.dateOfBirth(born, LocalDate(2026, 12, 6)))
        assertEquals("182 cm", ClientDetailsTexts.height(182))
        assertEquals("80 kg", ClientDetailsTexts.weight(80.0))
        assertEquals("80.5 kg", ClientDetailsTexts.weight(80.5))
        assertEquals("Not added", ClientDetailsTexts.phone(null))
        assertEquals("+420 777 123 456", ClientDetailsTexts.phone("+420777123456"))
        assertEquals("+4915112345678", ClientDetailsTexts.phone("+4915112345678"))
    }

    @Test
    fun `summary and notes`() {
        assertEquals("30 years · 182 cm · 80 kg", ClientDetailsTexts.summary(details, LocalDate(2026, 12, 6)))
        assertEquals("30 years · 182 cm · 80.5 kg", ClientDetailsTexts.summary(details.copy(weightKg = 80.5), LocalDate(2026, 12, 6)))
        assertEquals(
            "Entered when you joined on Jul 14, 2026. Only you and your coach can see these details.",
            ClientDetailsTexts.ownNote(LocalDate(2026, 7, 14)),
        )
        assertEquals("Entered when Jana joined on Jul 14, 2026.", ClientDetailsTexts.coachNote("Jana", LocalDate(2026, 7, 14)))
    }
}
