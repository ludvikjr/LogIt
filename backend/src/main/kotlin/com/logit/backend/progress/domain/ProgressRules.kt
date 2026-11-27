package com.logit.backend.progress.domain

import com.logit.backend.block.persistence.AmountUnit
import java.math.BigDecimal
import java.math.RoundingMode

/** A filled set of a session: the amount (reps, seconds, …) and the optional weight. */
data class SetValue(val amount: BigDecimal, val weightKg: BigDecimal?)

/**
 * Rules of the exercise progress (008 FR-010, FR-011; research R3; constitution VII): the top set
 * of a session, the estimated one-repetition maximum and personal records.
 */
object ProgressRules {
    /** Above this number of repetitions the 1RM estimate is not shown (spec, Edge Cases). */
    const val ONE_REP_MAX_REPS = 12

    /** The set with the highest weight, ties by more repetitions; without weights the highest amount. */
    fun topSet(sets: List<SetValue>): SetValue? =
        sets.maxWithOrNull(compareBy<SetValue>({ it.weightKg ?: BigDecimal.ONE.negate() }, { it.amount }))

    /**
     * The Epley estimate weight × (1 + reps / 30) of the heaviest set with weight and at most 12
     * repetitions, rounded to whole kilograms; null for other units or without such a set.
     */
    fun oneRepMax(sets: List<SetValue>, unit: AmountUnit): Int? {
        if (unit != AmountUnit.REPS) return null
        val set = topSet(sets.filter { it.weightKg != null && it.weightKg > BigDecimal.ZERO && it.amount <= BigDecimal(ONE_REP_MAX_REPS) }) ?: return null
        val estimate = set.weightKg!!.multiply(BigDecimal.ONE + set.amount.divide(BigDecimal(30), 6, RoundingMode.HALF_UP))
        return estimate.setScale(0, RoundingMode.HALF_UP).toInt()
    }

    /** The value records compare: the weight of the top set, or its amount without weight. */
    fun score(top: SetValue): BigDecimal = top.weightKg ?: top.amount

    /**
     * For top sets in session order, whether each is a personal record: higher than every earlier
     * one. The first session is not a record; sessions without sets (null) are skipped.
     */
    fun records(topSets: List<SetValue?>): List<Boolean> {
        var best: BigDecimal? = null
        return topSets.map { top ->
            if (top == null) return@map false
            val value = score(top)
            val record = best != null && value > best
            if (best == null || value > best) best = value
            record
        }
    }
}
