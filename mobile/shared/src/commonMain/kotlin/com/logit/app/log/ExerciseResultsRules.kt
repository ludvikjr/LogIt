package com.logit.app.log

import com.logit.app.block.AmountUnit
import com.logit.app.block.BlockTexts
import com.logit.app.progress.HistoryRules

/** A set row of the exercise results: [value] is null for a planned set that was not logged. */
data class ResultSetRow(val number: Int, val value: String?, val top: Boolean)

/** Texts and rows of the sheet "Exercise results" (Figma 425:17603, 425:17870; 013 FR-002 – FR-008, research R3). */
object ExerciseResultsRules {

    /** "Swapped from {original}", or "{workout} · {Ddd, Mon d}" (FR-002). */
    fun caption(log: WorkoutLog, e: LoggedExercise): String =
        if (e.swapped) "Swapped from ${e.originalExerciseName}" else "${log.workoutName} · ${HistoryRules.day(log.date)}"

    /** "3 × 6" or "3 × 45 s" (FR-003). */
    fun plan(e: LoggedExercise): String = WorkoutSummaryRules.prescription(e)

    /** "Goal 85 kg" / "Cap 85 kg", or null without a planned weight (FR-003). */
    fun weight(e: LoggedExercise): String? = BlockTexts.weight(e.prescription.toPrescription())

    /** "RPE 7–8", or null without a planned RPE (FR-003). */
    fun rpe(e: LoggedExercise): String? = BlockTexts.rpe(e.prescription.toPrescription())

    /** "Sets · {logged} of {planned}" (FR-004). */
    fun setsTitle(e: LoggedExercise): String = "Sets · ${e.sets.size} of ${e.prescription.sets}"

    /**
     * Sets 1 … the larger of the planned and the highest logged number; a missing number is not
     * logged. The top set is the summary's best set (`006` FR-021) and exists only for reps with a
     * weight (FR-004).
     */
    fun sets(e: LoggedExercise): List<ResultSetRow> {
        val byNumber = e.sets.associateBy { it.number }
        val last = maxOf(e.prescription.sets, e.sets.maxOfOrNull { it.number } ?: 0)
        val top = topSet(e)
        return (1..last).map { n ->
            val set = byNumber[n]
            ResultSetRow(n, set?.let { value(e.prescription.unit, it) }, set != null && set == top)
        }
    }

    /** The best set as in the summary, or null for other units than reps or without any weight. */
    fun topSet(e: LoggedExercise): LoggedSet? {
        if (e.prescription.unit != AmountUnit.REPS || e.sets.none { it.weightKg != null }) return null
        return e.sets.maxWith(compareBy<LoggedSet>({ it.weightKg ?: -1.0 }, { it.amount }))
    }

    /** "6 × 82.5 kg", "8" for reps without a weight, "45 s" for other units. */
    fun value(unit: AmountUnit, set: LoggedSet): String {
        val amount = BlockTexts.number(set.amount)
        if (unit != AmountUnit.REPS) return "$amount ${BlockTexts.unitShort(unit)}"
        return set.weightKg?.let { "$amount × ${BlockTexts.number(it)} kg" } ?: amount
    }

    /** The summary row marks (FR-008). */
    fun hasComment(e: LoggedExercise): Boolean = !e.feedbackComment.isNullOrBlank()

    fun hasChangeRequest(e: LoggedExercise): Boolean = e.changeRequest != null

    /** The feedback section is shown only with some data (FR-005). */
    fun hasFeedback(e: LoggedExercise): Boolean = e.actualRpe != null || hasComment(e) || hasChangeRequest(e)
}
