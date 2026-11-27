package com.logit.app.log

import com.logit.app.block.AmountUnit
import com.logit.app.block.BlockTexts
import com.logit.app.block.exerciseLabels
import kotlin.math.roundToLong

/** The best set of an exercise in the summary (006 FR-021). */
data class TopSet(val label: String, val name: String, val prescription: String, val value: String, val swappedFrom: String?)

/** Values of the workout summary (Figma 261:13140; 006 FR-021, research R8). */
data class WorkoutSummary(
    val duration: String,
    val volume: String,
    val setsDone: Int,
    val setsPlanned: Int,
    val exercisesDone: Int,
    val exercisesPlanned: Int,
    val topSets: List<TopSet>,
)

object WorkoutSummaryRules {

    fun summary(log: WorkoutLog): WorkoutSummary {
        val labels = exerciseLabels(log.exercises.map { it.supersetKey })
        return WorkoutSummary(
            duration = duration(log.durationSeconds),
            volume = "${thousands(volumeKg(log))} kg",
            setsDone = log.exercises.sumOf { it.sets.size },
            setsPlanned = log.exercises.sumOf { it.prescription.sets },
            exercisesDone = log.exercises.count { it.sets.size >= it.prescription.sets },
            exercisesPlanned = log.exercises.size,
            topSets = log.exercises.mapIndexed { i, e ->
                TopSet(
                    label = labels[i],
                    name = e.exerciseName,
                    prescription = prescription(e),
                    value = topSetValue(e),
                    swappedFrom = e.originalExerciseName.takeIf { e.swapped },
                )
            },
        )
    }

    /** Sum of reps × weight over sets with reps and a weight. */
    fun volumeKg(log: WorkoutLog): Long =
        log.exercises.filter { it.prescription.unit == AmountUnit.REPS }
            .sumOf { e -> e.sets.sumOf { s -> (s.amount * (s.weightKg ?: 0.0)) } }
            .roundToLong()

    /**
     * The best set: the highest weight, ties more reps; "0 kg" without a weight; "Done" for
     * timed, distance and calorie sets; "Skipped" without sets.
     */
    fun topSetValue(e: LoggedExercise): String {
        if (e.sets.isEmpty()) return "Skipped"
        if (e.prescription.unit != AmountUnit.REPS) return "Done"
        val best = e.sets.maxWith(compareBy<LoggedSet>({ it.weightKg ?: -1.0 }, { it.amount }))
        return "${BlockTexts.number(best.weightKg ?: 0.0)} kg"
    }

    /** "4 × 6" or "3 × 45 s": the sets and the amount of the prescription. */
    fun prescription(e: LoggedExercise): String {
        val p = e.prescription
        val value = BlockTexts.range(p.amount.min, p.amount.max)
        return if (p.unit == AmountUnit.REPS) "${p.sets} × $value" else "${p.sets} × $value ${BlockTexts.unitShort(p.unit)}"
    }

    /** "47:32", or "1:05:12" from an hour on. */
    fun duration(seconds: Int): String {
        val h = seconds / 3600
        val m = seconds % 3600 / 60
        val s = seconds % 60
        val mm = if (h > 0) m.toString().padStart(2, '0') else m.toString()
        return (if (h > 0) "$h:" else "") + "$mm:${s.toString().padStart(2, '0')}"
    }

    /** "7,045" with a thousands separator, as in Figma. */
    fun thousands(value: Long): String = value.toString().reversed().chunked(3).joinToString(",").reversed()
}
