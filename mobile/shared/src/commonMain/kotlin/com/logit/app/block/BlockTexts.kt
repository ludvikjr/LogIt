package com.logit.app.block

import com.logit.app.core.format.Dates
import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * UI texts and formatting of the block screens, as in the Figma frames of 004 (texts of derived
 * states follow the tone of the Figma copy). English, prepared for localization.
 */
object BlockTexts {
    const val NAME_REQUIRED = "Add a name for the block."
    const val NAME_TOO_LONG = "Use at most 100 characters."
    const val WORKOUT_REQUIRED = "Add at least one workout."
    const val WORKOUT_NAME_REQUIRED = "Add a name for the workout."
    const val WORKOUT_EXERCISE_REQUIRED = "Add at least one exercise."
    const val DURATION_OUT_OF_RANGE = "Use 5 to 300 minutes."
    const val WEEKS_OUT_OF_RANGE = "A block has 1 to 16 weeks."
    const val SETS_OUT_OF_RANGE = "Use 1 to 20 sets."
    const val RPE_INVALID = "Use RPE 1–10, “To” higher than “From”."
    const val WEIGHT_INVALID = "Use up to 999.9 kg."
    const val NOTE_TOO_LONG = "Use at most 500 characters."
    const val SUPERSET_BANNER = "Each exercise needs one set per round."
    const val SAVE_FAILED = "Can't save the block. Check your connection and try again."
    const val LOAD_FAILED = "Can't load the block. Check your connection and try again."
    const val LIBRARY_FAILED = "Can't load exercises. Check your connection and try again."
    const val CLIENT_FAILED = "Can't load the client. Check your connection and try again."
    const val START_DATE_TAKEN = "Another block of this client runs on these days."
    const val START_DATE_PAST = "Pick today or a later day."
    const val START_DATE_LOCKED = "The block has started, its start date stays."
    const val WEEKS_BELOW_CURRENT = "The block can't end before its current week."
    const val BLOCK_FINISHED = "This block has finished and can't be changed."
    const val SOMETHING_WENT_WRONG = "Something went wrong. Please try again."

    fun setsMismatch(rounds: Int) = "Set $rounds sets to match $rounds rounds, or change the rounds."

    fun amountInvalid(unit: AmountUnit) = when (unit) {
        AmountUnit.MIN, AmountUnit.KM -> "Use a positive number with up to 2 decimals, “To” higher than “From”."
        else -> "Use a positive whole number, “To” higher than “From”."
    }

    fun forCode(code: String): String = when (code) {
        "BLOCK_NAME_REQUIRED" -> NAME_REQUIRED
        "NAME_TOO_LONG" -> NAME_TOO_LONG
        "BLOCK_WORKOUT_REQUIRED" -> WORKOUT_REQUIRED
        "WORKOUT_NAME_REQUIRED" -> WORKOUT_NAME_REQUIRED
        "WORKOUT_EXERCISE_REQUIRED" -> WORKOUT_EXERCISE_REQUIRED
        "START_DATE_OVERLAP" -> START_DATE_TAKEN
        "START_DATE_IN_PAST" -> START_DATE_PAST
        "START_DATE_LOCKED" -> START_DATE_LOCKED
        "WEEKS_OUT_OF_RANGE" -> WEEKS_OUT_OF_RANGE
        "WEEKS_BELOW_CURRENT" -> WEEKS_BELOW_CURRENT
        "SUPERSET_SETS_MISMATCH", "SUPERSET_INVALID" -> SUPERSET_BANNER
        else -> SOMETHING_WENT_WRONG
    }

    /** Short unit label of the dropdown and summaries (Figma 149:11237). */
    fun unitShort(unit: AmountUnit) = when (unit) {
        AmountUnit.REPS -> "reps"
        AmountUnit.S -> "s"
        AmountUnit.MIN -> "min"
        AmountUnit.M -> "m"
        AmountUnit.KM -> "km"
        AmountUnit.KCAL -> "kcal"
    }

    fun unitLong(unit: AmountUnit) = when (unit) {
        AmountUnit.REPS -> "Repetitions (reps)"
        AmountUnit.S -> "Seconds (s)"
        AmountUnit.MIN -> "Minutes (min)"
        AmountUnit.M -> "Meters (m)"
        AmountUnit.KM -> "Kilometers (km)"
        AmountUnit.KCAL -> "Calories (kcal)"
    }

    /** 80.0 → "80", 7.5 → "7.5", 1.25 → "1.25". */
    fun number(value: Double): String {
        val rounded = (value * 100).roundToLong()
        val whole = rounded / 100
        val fraction = abs(rounded % 100)
        return when {
            fraction == 0L -> whole.toString()
            fraction % 10 == 0L -> "$whole.${fraction / 10}"
            else -> "$whole.${fraction.toString().padStart(2, '0')}"
        }
    }

    fun range(min: Number, max: Number?): String {
        val a = if (min is Double) number(min) else min.toString()
        val b = max?.let { if (it is Double) number(it) else it.toString() }
        return if (b == null) a else "$a–$b"
    }

    fun amount(p: Prescription): String {
        val value = range(p.amountMin, p.amountMax)
        return if (p.unit == AmountUnit.REPS) "$value reps" else "$value ${unitShort(p.unit)}"
    }

    fun rpe(p: Prescription): String? = p.rpeMin?.let { "RPE ${range(it, p.rpeMax)}" }

    fun weight(p: Prescription): String? = p.weightKg?.let { "${if (p.weightMode == WeightMode.CAP) "Cap" else "Goal"} ${number(it)} kg" }

    /** Collapsed exercise: "3 × 1–3 reps · RPE 7–9 · Cap 180 kg · note" (FR-019). */
    fun summary(p: Prescription): String =
        listOfNotNull("${p.sets} × ${amount(p)}", rpe(p), weight(p), "note".takeIf { p.note.isNotBlank() }).joinToString(" · ")

    /** Result line of the adjustment overview: "4 × 10 · RPE 7–8 · Goal 82.5 kg". */
    fun adjusted(p: Prescription): String =
        listOfNotNull("${p.sets} × ${range(p.amountMin, p.amountMax)}${if (p.unit == AmountUnit.REPS) "" else " " + unitShort(p.unit)}", rpe(p), weight(p))
            .joinToString(" · ")

    /** Workout row: "45 min · 7 exercises · 2 supersets", parts that are not set omitted (005 FR-028). */
    fun workoutCounts(w: DraftWorkout): String = counts(w.durationMinutes, w.exercises.size, w.supersetCount)

    fun counts(durationMinutes: Int?, exercises: Int, supersets: Int): String = listOfNotNull(
        durationMinutes?.let { "$it min" },
        "$exercises ${if (exercises == 1) "exercise" else "exercises"}",
        supersets.takeIf { it > 0 }?.let { "$it ${if (it == 1) "superset" else "supersets"}" },
    ).joinToString(" · ")

    fun weeks(n: Int) = "$n ${if (n == 1) "week" else "weeks"}"

    fun workouts(n: Int) = "$n ${if (n == 1) "workout" else "workouts"}"

    fun shortDate(date: LocalDate) = "${Dates.MONTHS[date.month.ordinal]} ${date.day}"

    fun dateRange(start: LocalDate, end: LocalDate) = "${shortDate(start)} – ${shortDate(end)}"

    fun typeName(type: ExerciseType) = type.name.lowercase().replaceFirstChar { it.uppercase() }

    /** Descriptions of "Browse by type" (Figma 149:11073). */
    fun typeDescription(type: ExerciseType) = when (type) {
        ExerciseType.COMPOUND -> "Multi-joint lifts · squat, deadlift, press"
        ExerciseType.ISOLATION -> "One muscle at a time · curls, raises"
        ExerciseType.CALISTHENICS -> "Bodyweight · pull-ups, dips, push-ups"
        ExerciseType.CONDITIONING -> "Heart rate up · rower, bike, intervals"
        ExerciseType.POWER -> "Explosive · jumps, throws, cleans"
        ExerciseType.MOBILITY -> "Range of motion · stretches, drills"
    }

    fun muscleGroupName(group: MuscleGroup) = when (group) {
        MuscleGroup.FULL_BODY -> "Full body"
        else -> group.name.lowercase().replaceFirstChar { it.uppercase() }
    }

    fun exerciseLine(e: Exercise) = "${typeName(e.type)} · ${e.equipment} · ${e.muscles}"
}
