package com.logit.backend.invite.domain

import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** FR-011, data-model.md `client_details`. */
class ClientDetailsValidatorTest {
    private val today = LocalDate.of(2026, 11, 24)

    private fun codes(dob: String? = "1996-03-04", height: Int? = 170, weight: String? = "64.5", phone: String? = null) =
        ClientDetailsValidator.validate(ClientDetailsInput(dob, height, weight?.let(::BigDecimal), phone), today).second.map { it.field to it.code }

    @Test
    fun `valid details pass and the weight is rounded to one decimal`() {
        val (valid, errors) = ClientDetailsValidator.validate(ClientDetailsInput("1996-03-04", 170, BigDecimal("64.56"), "+420 601 234 567"), today)
        assertEquals(emptyList(), errors)
        assertEquals(BigDecimal("64.6"), assertNotNull(valid).weightKg)
        assertEquals("+420601234567", valid.phone)
    }

    @Test
    fun `client must be at least 15 years old`() {
        assertEquals(emptyList(), codes(dob = "2011-11-24"))
        assertEquals(listOf("dateOfBirth" to "TOO_YOUNG"), codes(dob = "2011-11-25"))
    }

    @Test
    fun `date of birth must be a past real date`() {
        listOf(null, "not-a-date", "2027-01-01", "1899-12-31", "2026-02-30").forEach {
            assertEquals(listOf("dateOfBirth" to "DATE_OF_BIRTH_INVALID"), codes(dob = it), "dob=$it")
        }
    }

    @Test
    fun `height and weight ranges`() {
        assertEquals(emptyList(), codes(height = 100, weight = "30"))
        assertEquals(emptyList(), codes(height = 250, weight = "300.0"))
        assertEquals(listOf("heightCm" to "HEIGHT_OUT_OF_RANGE"), codes(height = 99))
        assertEquals(listOf("heightCm" to "HEIGHT_OUT_OF_RANGE"), codes(height = null))
        assertEquals(listOf("weightKg" to "WEIGHT_OUT_OF_RANGE"), codes(weight = "29.9"))
        assertEquals(listOf("weightKg" to "WEIGHT_OUT_OF_RANGE"), codes(weight = "300.1"))
    }

    @Test
    fun `phone is optional and in E164`() {
        assertEquals(emptyList(), codes(phone = ""))
        assertEquals(emptyList(), codes(phone = "+12025550123"))
        listOf("601234567", "+0601234567", "+42060", "+4206012345678901").forEach {
            assertEquals(listOf("phone" to "PHONE_INVALID"), codes(phone = it), "phone=$it")
        }
        assertNull(ClientDetailsValidator.validate(ClientDetailsInput(null, null, null, null), today).first)
    }
}
