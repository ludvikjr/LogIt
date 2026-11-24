package com.logit.backend.invite.domain

import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Client details as entered, before validation. Never logged (health-related values). */
data class ClientDetailsInput(val dateOfBirth: String?, val heightCm: Int?, val weightKg: BigDecimal?, val phone: String?) {
    override fun toString() = "ClientDetailsInput(***)"
}

/** Validated client details (data-model.md `client_details`). */
data class ValidClientDetails(val dateOfBirth: LocalDate, val heightCm: Int, val weightKg: BigDecimal, val phone: String?) {
    override fun toString() = "ValidClientDetails(***)"
}

/** Rules of FR-011 and data-model.md `client_details`: age ≥ 15, height 100–250 cm, weight 30–300 kg, phone E.164. */
object ClientDetailsValidator {
    const val MIN_AGE_YEARS = 15L
    private val MIN_BIRTH_DATE: LocalDate = LocalDate.of(1900, 1, 1)
    private val MIN_WEIGHT = BigDecimal("30.0")
    private val MAX_WEIGHT = BigDecimal("300.0")
    private val PHONE = Regex("^\\+[1-9][0-9]{7,14}$")

    fun validate(input: ClientDetailsInput, today: LocalDate): Pair<ValidClientDetails?, List<FieldError>> {
        val errors = mutableListOf<FieldError>()

        val dateOfBirth = input.dateOfBirth?.let {
            try {
                LocalDate.parse(it)
            } catch (_: DateTimeParseException) {
                null
            }
        }
        when {
            dateOfBirth == null || dateOfBirth.isBefore(MIN_BIRTH_DATE) || dateOfBirth.isAfter(today) ->
                errors += FieldError("dateOfBirth", ProblemCode.DATE_OF_BIRTH_INVALID)
            dateOfBirth.plusYears(MIN_AGE_YEARS).isAfter(today) -> errors += FieldError("dateOfBirth", ProblemCode.TOO_YOUNG)
        }

        val height = input.heightCm
        if (height == null || height !in 100..250) errors += FieldError("heightCm", ProblemCode.HEIGHT_OUT_OF_RANGE)

        // One decimal place is stored; more precise input is rounded.
        val weight = input.weightKg?.setScale(1, RoundingMode.HALF_UP)
        if (weight == null || weight < MIN_WEIGHT || weight > MAX_WEIGHT) errors += FieldError("weightKg", ProblemCode.WEIGHT_OUT_OF_RANGE)

        val phone = input.phone?.filterNot { it == ' ' || it == '-' }?.takeIf { it.isNotEmpty() }
        if (phone != null && !PHONE.matches(phone)) errors += FieldError("phone", ProblemCode.PHONE_INVALID)

        if (errors.isNotEmpty()) return null to errors
        return ValidClientDetails(dateOfBirth!!, height!!, weight!!, phone) to emptyList()
    }
}
