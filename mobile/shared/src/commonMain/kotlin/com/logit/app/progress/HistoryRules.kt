package com.logit.app.progress

import com.logit.app.block.AmountUnit
import com.logit.app.block.BlockTexts
import com.logit.app.block.WeightMode
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Instant

/** Periods of the exercise progress (008 FR-009). */
enum class Period(val label: String, val months: Int?) { M1("1M", 1), M3("3M", 3), M6("6M", 6), ALL("All", null) }

/** Groups of the coach's activity overview (008 FR-023). */
enum class ActivityGroup(val title: String) { THIS_WEEK("This week"), LAST_WEEK("Last week"), EARLIER("Earlier") }

/** Rules and texts of the history and progress screens (008; research R3 – R5). */
object HistoryRules {

    fun percent(done: Int, planned: Int): Int = if (planned == 0) 0 else (done * 100.0 / planned).roundToInt()

    /** Sessions of [period] counted back from [today] (FR-009). */
    fun inPeriod(sessions: List<Session>, period: Period, today: LocalDate): List<Session> {
        val months = period.months ?: return sessions
        val from = today.minus(DatePeriod(months = months))
        return sessions.filter { it.date >= from }
    }

    /**
     * The sessions of the chart: those with weight or those without, whichever are more in the
     * period, with weight on a tie (spec, Edge Cases).
     */
    fun charted(sessions: List<Session>): List<Session> {
        val (weighted, plain) = sessions.partition { it.topSet.weightKg != null }
        return if (weighted.size >= plain.size) weighted else plain
    }

    /** The value records and the chart compare: the weight, or the amount without weight (FR-010). */
    fun score(top: TopSet): Double = top.weightKg ?: top.amount

    /** "77.5 kg", "10 reps", "45 s". */
    fun value(top: TopSet, unit: AmountUnit): String =
        top.weightKg?.let { "${BlockTexts.number(it)} kg" } ?: amount(top.amount, unit)

    /** The number and its unit apart, for the chart header ("77.5" and "kg"). */
    fun valueParts(top: TopSet, unit: AmountUnit): Pair<String, String> = top.weightKg?.let { BlockTexts.number(it) to "kg" }
        ?: (BlockTexts.number(top.amount) to if (unit == AmountUnit.REPS) reps(top.amount) else BlockTexts.unitShort(unit))

    fun amount(value: Double, unit: AmountUnit): String =
        if (unit == AmountUnit.REPS) "${BlockTexts.number(value)} ${reps(value)}" else "${BlockTexts.number(value)} ${BlockTexts.unitShort(unit)}"

    private fun reps(value: Double) = if (value == 1.0) "rep" else "reps"

    /**
     * The change from the first to the latest session of the period, e.g. "+17.5 kg"; null with
     * fewer than two or when one has weight and the other not (spec, Edge Cases).
     */
    fun change(sessions: List<Session>, unit: AmountUnit): String? {
        if (sessions.size < 2) return null
        val first = sessions.first().topSet
        val last = sessions.last().topSet
        if ((first.weightKg == null) != (last.weightKg == null)) return null
        val diff = score(last) - score(first)
        val sign = if (diff >= 0) "+" else "−"
        val withWeight = last.weightKg != null && first.weightKg != null
        val number = BlockTexts.number(abs(diff))
        return if (withWeight) "$sign$number kg" else "$sign${amount(abs(diff), unit)}"
    }

    /**
     * The goal weight minus the latest top set weight: positive below the goal ("To goal"),
     * negative above it ("Over goal"); null for a cap, without a goal or without weight (FR-010).
     */
    fun toGoal(progress: ExerciseProgress, sessions: List<Session>): Double? {
        val goal = progress.goal?.takeIf { it.mode == WeightMode.GOAL } ?: return null
        val last = sessions.lastOrNull()?.topSet?.weightKg ?: return null
        return goal.kg - last
    }

    /** The 1RM of the latest session that has one. */
    fun oneRepMax(sessions: List<Session>): Int? = sessions.lastOrNull { it.estimatedOneRepMax != null }?.estimatedOneRepMax

    /** "2 × 6" or "3 × 6, 5, 4": the number of sets and the amounts. */
    fun sets(session: Session): String {
        val amounts = session.sets.map { BlockTexts.number(it.amount) }
        return if (amounts.distinct().size <= 1) "${amounts.size} × ${amounts.firstOrNull().orEmpty()}" else "${amounts.size} × ${amounts.joinToString(", ")}"
    }

    /** "Sun, Nov 16". */
    fun day(date: LocalDate): String = "${date.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }}, ${BlockTexts.shortDate(date)}"

    /** "Since July 2026". */
    fun since(date: LocalDate): String = "Since ${date.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${date.year}"

    /** The group of an activity by its week from Monday (FR-023). */
    fun group(at: Instant, today: LocalDate, zone: TimeZone = TimeZone.currentSystemDefault()): ActivityGroup {
        val date = at.toLocalDateTime(zone).date
        val monday = today.minus(DatePeriod(days = today.dayOfWeek.ordinal - DayOfWeek.MONDAY.ordinal))
        return when {
            date >= monday -> ActivityGroup.THIS_WEEK
            date >= monday.minus(DatePeriod(days = 7)) -> ActivityGroup.LAST_WEEK
            else -> ActivityGroup.EARLIER
        }
    }

    /** The title of an activity (FR-022). */
    fun title(e: ActivityEntry): String = when (e.type) {
        "COMMENTED" -> "${e.clientFirstName} commented on ${e.exerciseName}"
        "RATED" -> "${e.clientFirstName} rated ${e.exerciseName} RPE ${e.actualRpe}"
        "SWAPPED" -> "${e.clientFirstName} swapped ${e.originalExerciseName}"
        "UPLOADED" -> (e.videoCount ?: 0).let { n -> "${e.clientFirstName} uploaded $n ${if (n == 1) "video" else "videos"}" }
        else -> "${e.clientFirstName} logged ${e.workoutName}"
    }

    /** The caption: the workout or the swap, the day and time. */
    fun caption(e: ActivityEntry, today: LocalDate, zone: TimeZone = TimeZone.currentSystemDefault()): String {
        val date = e.at.toLocalDateTime(zone).date
        val days = today.toEpochDays() - date.toEpochDays()
        val time = com.logit.app.feedback.ReviewRules.time(e.at, zone)
        val whenText = when (days.toInt()) {
            0 -> "Today, $time"
            1 -> "Yesterday"
            in 2..6 -> date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
            else -> BlockTexts.shortDate(date)
        }
        return when (e.type) {
            "SWAPPED" -> "$whenText · did ${e.exerciseName} instead"
            "LOGGED" -> "$whenText · ${(e.exerciseCount ?: 0).let { if (it == 1) "1 exercise" else "$it exercises" }}"
            else -> "${e.workoutName} · $whenText"
        }
    }
}
