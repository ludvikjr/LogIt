package com.logit.app.profile

import com.logit.app.core.format.Dates
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.math.roundToLong
import kotlin.time.Clock

/** Texts of the client's details (012 FR-001 – FR-007, research R5). */
object ClientDetailsTexts {
    const val NOT_ADDED = "Not added"
    const val LOAD_FAILED = "Can't load the client's details. Check your connection and try again."

    fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    /** Whole years between [dateOfBirth] and [today]; the new age starts on the birthday (FR-004). */
    fun age(dateOfBirth: LocalDate, today: LocalDate): Int {
        val beforeBirthday = today.month.ordinal < dateOfBirth.month.ordinal ||
            (today.month == dateOfBirth.month && today.day < dateOfBirth.day)
        return today.year - dateOfBirth.year - if (beforeBirthday) 1 else 0
    }

    /** "Mar 4, 1996 · 30 years". */
    fun dateOfBirth(dateOfBirth: LocalDate, today: LocalDate) = "${Dates.long(dateOfBirth)} · ${years(age(dateOfBirth, today))}"

    fun height(cm: Int) = "$cm cm"

    /** "80 kg", "80.5 kg": one decimal only when the weight has one (spec, Edge Cases). */
    fun weight(kg: Double): String {
        val tenths = (kg * 10).roundToLong()
        val text = if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
        return "$text kg"
    }

    /** A Czech number as "+420 777 123 456", any other number as stored, or "Not added". */
    fun phone(phone: String?): String = when {
        phone == null -> NOT_ADDED
        phone.length == 13 && phone.startsWith("+420") -> "+420 ${phone.substring(4, 7)} ${phone.substring(7, 10)} ${phone.substring(10)}"
        else -> phone
    }

    /** "30 years · 182 cm · 80 kg" (FR-005, FR-007). */
    fun summary(details: ClientDetails, today: LocalDate) =
        "${years(age(details.dateOfBirth, today))} · ${height(details.heightCm)} · ${weight(details.weightKg)}"

    /** The note under the client's own details (FR-002). */
    fun ownNote(enteredAt: LocalDate) =
        "Entered when you joined on ${Dates.long(enteredAt)}. Only you and your coach can see these details."

    /** The note under the details in the coach's sheet (FR-006). */
    fun coachNote(firstName: String, enteredAt: LocalDate) = "Entered when $firstName joined on ${Dates.long(enteredAt)}."

    private fun years(n: Int) = if (n == 1) "1 year" else "$n years"
}
