package com.logit.app.invite

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Same rules as the backend (FR-011, 002 data-model.md `client_details`). */
object ClientDetailsRules {
    const val MIN_AGE_YEARS = 15
    val HEIGHT_RANGE = 100..250
    const val MIN_WEIGHT = 30.0
    const val MAX_WEIGHT = 300.0
    private val PHONE = Regex("^\\+[1-9][0-9]{7,14}$")

    fun dateOfBirthError(date: LocalDate?, today: LocalDate): String? = when {
        date == null -> InviteMessages.DATE_OF_BIRTH_REQUIRED
        date > today || date.year < 1900 -> InviteMessages.DATE_OF_BIRTH_INVALID
        date.plus(DatePeriod(years = MIN_AGE_YEARS)) > today -> InviteMessages.TOO_YOUNG
        else -> null
    }

    fun parseHeight(raw: String): Int? = raw.trim().toIntOrNull()?.takeIf { it in HEIGHT_RANGE }

    /** Accepts a decimal comma or point; one decimal place is kept. */
    fun parseWeight(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()
            ?.takeIf { it in MIN_WEIGHT..MAX_WEIGHT }
            ?.let { kotlin.math.round(it * 10) / 10 }

    /** Null for an empty value, the normalized number when valid, or [Invalid] otherwise. */
    fun normalizePhone(raw: String): PhoneResult {
        val phone = raw.filterNot { it == ' ' || it == '-' }
        return when {
            phone.isEmpty() -> PhoneResult.Empty
            PHONE.matches(phone) -> PhoneResult.Valid(phone)
            else -> PhoneResult.Invalid
        }
    }

    sealed interface PhoneResult {
        data object Empty : PhoneResult
        data class Valid(val phone: String) : PhoneResult
        data object Invalid : PhoneResult
    }
}
