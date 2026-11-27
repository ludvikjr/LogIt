package com.logit.app.plan

import com.logit.app.block.AmountUnit
import com.logit.app.block.BlockTexts
import com.logit.app.block.Prescription
import com.logit.app.block.WeekStatus
import com.logit.app.block.WeightMode
import com.logit.app.block.exerciseLabels
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** A day of the week calendar on the home screen (005 FR-003). */
data class WeekDay(val date: LocalDate, val initial: String, val isToday: Boolean)

/** One exercise of the preview with its label ("1a", "2") and prescription (005 FR-018). */
data class PreviewExercise(
    val label: String,
    val name: String,
    val prescription: Prescription,
    val exerciseId: String = "",
    val plannedExerciseId: String? = null,
)

/** A preview card: a single exercise or a superset with its rounds (005 FR-019). */
data class PreviewGroup(val rounds: Int?, val exercises: List<PreviewExercise>)

/** Rules of the client's plan views (005 data-model.md, Derived values; research R2 – R4). */
object PlanRules {

    /** The first workout in block order that is not done this week (FR-005). */
    fun upNext(block: ClientBlock): WorkoutSummary? = block.workouts.firstOrNull { !it.doneThisWeek }

    fun currentWeek(block: ClientBlock): WeekStatus? = block.weekOverview.firstOrNull { it.status == WeekState.CURRENT }

    fun pastWeeks(block: ClientBlock): List<WeekStatus> = block.weekOverview.filter { it.status == WeekState.PAST }.sortedByDescending { it.number }

    /** The seven days of the current week from its first day, with [today] marked (FR-003, research R4). */
    fun weekDays(block: ClientBlock, today: LocalDate): List<WeekDay> {
        val start = currentWeek(block)?.startDate ?: block.startDate
        return (0 until 7).map { offset ->
            val date = start.plus(DatePeriod(days = offset))
            WeekDay(date, initial(date.dayOfWeek), date == today)
        }
    }

    /** Workouts done this week out of the block's workouts, as a count and a whole percentage. */
    fun completion(block: ClientBlock): Pair<Int, Int> {
        val week = currentWeek(block)
        return (week?.done ?: 0) to (week?.planned ?: block.workouts.size)
    }

    fun percent(done: Int, planned: Int): Int = if (planned == 0) 0 else done * 100 / planned

    /** The preview cards in workout order: consecutive exercises of one superset form one card. */
    fun previewGroups(workout: ClientWorkout): List<PreviewGroup> {
        val labels = exerciseLabels(workout.exercises.map { it.supersetId })
        val rounds = workout.supersets.associate { it.id to it.rounds }
        val groups = mutableListOf<PreviewGroup>()
        workout.exercises.forEachIndexed { i, e ->
            val item = PreviewExercise(labels[i], e.exerciseName, prescription(e), e.exerciseId, e.id)
            val last = groups.lastOrNull()
            val previous = workout.exercises.getOrNull(i - 1)
            if (e.supersetId != null && previous?.supersetId == e.supersetId && last != null) {
                groups[groups.lastIndex] = last.copy(exercises = last.exercises + item)
            } else {
                groups += PreviewGroup(e.supersetId?.let { rounds[it] ?: e.sets }, listOf(item))
            }
        }
        return groups
    }

    fun prescription(e: ClientExercise) = Prescription(
        sets = e.sets,
        unit = e.unit,
        amountMin = e.amount.min,
        amountMax = e.amount.max,
        rpeMin = e.rpe?.min,
        rpeMax = e.rpe?.max,
        weightKg = e.weight?.kg,
        weightMode = e.weight?.mode ?: WeightMode.GOAL,
        note = e.note.orEmpty(),
    )

    private fun initial(day: DayOfWeek) = when (day) {
        DayOfWeek.MONDAY -> "M"
        DayOfWeek.TUESDAY -> "T"
        DayOfWeek.WEDNESDAY -> "W"
        DayOfWeek.THURSDAY -> "T"
        DayOfWeek.FRIDAY -> "F"
        DayOfWeek.SATURDAY -> "S"
        DayOfWeek.SUNDAY -> "S"
    }
}

/** UI texts of the client's plan views, as in the Figma frames of 005. English, prepared for localization. */
object PlanTexts {
    const val PLAN_FAILED = "Can't load your plan. Check your connection and try again."
    const val WORKOUT_FAILED = "Can't load this workout. Check your connection and try again."
    const val TRY_AGAIN = "Try again"
    const val NO_BLOCK_TITLE = "No block scheduled"
    const val NO_BLOCK_TEXT = "Your coach hasn't scheduled your next block yet."
    const val VIEW_ONLY = "You're only viewing this workout. Nothing is logged until you start it."
    const val PAST_WEEKS_CLOSED = "Past weeks are closed. Workouts can no longer be logged."

    /** "Nov 16 – 22" within a month, "Nov 30 – Dec 6" across months. */
    fun range(start: LocalDate, end: LocalDate): String =
        if (start.month == end.month && start.year == end.year) "${BlockTexts.shortDate(start)} – ${end.day}" else BlockTexts.dateRange(start, end)

    /** "45 min · 7 exercises" (FR-005, FR-011); without a duration only the exercises (FR-016). */
    fun counts(w: WorkoutSummary): String = BlockTexts.counts(w.durationMinutes, w.exerciseCount, 0)

    fun exercises(n: Int) = "$n ${if (n == 1) "exercise" else "exercises"}"

    fun supersets(n: Int) = "$n ${if (n == 1) "superset" else "supersets"}"

    fun weekOf(week: Int, weeks: Int) = "Week $week of $weeks"

    fun starts(date: LocalDate) = "Starts ${BlockTexts.shortDate(date)}"

    /** "Mon, Nov 9" (Figma 132:9719). */
    fun dayAndDate(date: LocalDate) = "${date.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }}, ${BlockTexts.shortDate(date)}"

    /** "Completed today", "Completed yesterday", "Completed 3 days ago" (Figma 132:9538; 006 FR-022). */
    fun completed(date: LocalDate, today: LocalDate): String = when (val days = date.daysUntil(today)) {
        0 -> "Completed today"
        1 -> "Completed yesterday"
        else -> "Completed $days days ago"
    }

    fun startsWithLength(date: LocalDate, weeks: Int) = "${starts(date)} · ${BlockTexts.weeks(weeks)}"

    fun previewChip(block: BlockContext): String =
        if (block.status == BlockStatus.UPCOMING) starts(block.startDate) else "Week ${block.currentWeek ?: 1} · not done yet"

    /** "4 × 6", "3 × 1–3", "3 × 45 s": the unit is omitted for repetitions (Figma 261:12903). */
    fun amount(p: Prescription): String {
        val value = BlockTexts.range(p.amountMin, p.amountMax)
        return if (p.unit == AmountUnit.REPS) "${p.sets} × $value" else "${p.sets} × $value ${BlockTexts.unitShort(p.unit)}"
    }
}
