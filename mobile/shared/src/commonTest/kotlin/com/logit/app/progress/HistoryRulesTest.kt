package com.logit.app.progress

import com.logit.app.block.AmountUnit
import com.logit.app.block.WeightMode
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

/** Periods, values, the change, "To goal" and the activity groups (008 FR-009, FR-010, FR-022, FR-023). */
class HistoryRulesTest {
    private val today = LocalDate(2026, 11, 27) // Friday

    private fun session(date: LocalDate, kg: Double?, amount: Double = 5.0, oneRm: Int? = null) =
        Session("l-$date", date, listOf(SessionSet(1, amount, kg)), topSet = TopSet(amount, kg), estimatedOneRepMax = oneRm)

    private val sessions = listOf(
        session(LocalDate(2026, 4, 2), 60.0),
        session(LocalDate(2026, 8, 27), 70.0, oneRm = 80),
        session(LocalDate(2026, 10, 27), 75.0, oneRm = 86),
        session(LocalDate(2026, 11, 20), 77.5),
    )

    @Test
    fun periodsCountBackFromTodayIncludingTheBoundaryDay() {
        assertEquals(2, HistoryRules.inPeriod(sessions, Period.M1, today).size)
        assertEquals(3, HistoryRules.inPeriod(sessions, Period.M3, today).size)
        assertEquals(3, HistoryRules.inPeriod(sessions, Period.M6, today).size)
        assertEquals(4, HistoryRules.inPeriod(sessions, Period.ALL, today).size)
    }

    @Test
    fun valuesUseTheWeightOrTheAmountWithItsUnit() {
        assertEquals("77.5 kg", HistoryRules.value(TopSet(5.0, 77.5), AmountUnit.REPS))
        assertEquals("10 reps", HistoryRules.value(TopSet(10.0), AmountUnit.REPS))
        assertEquals("1 rep", HistoryRules.value(TopSet(1.0), AmountUnit.REPS))
        assertEquals("45 s", HistoryRules.value(TopSet(45.0), AmountUnit.S))
        assertEquals(10.0, HistoryRules.score(TopSet(10.0)))
    }

    @Test
    fun changeComparesTheFirstAndLatestSessionOfThePeriod() {
        assertEquals("+17.5 kg", HistoryRules.change(sessions, AmountUnit.REPS))
        assertEquals("−5 kg", HistoryRules.change(listOf(session(today, 80.0), session(today, 75.0)), AmountUnit.REPS))
        assertEquals("+2 reps", HistoryRules.change(listOf(session(today, null, 8.0), session(today, null, 10.0)), AmountUnit.REPS))
        assertNull(HistoryRules.change(sessions.take(1), AmountUnit.REPS))
        assertNull(HistoryRules.change(listOf(session(today, null, 10.0), session(today, 5.0)), AmountUnit.REPS))
    }

    @Test
    fun theChartShowsTheKindWithMoreSessions() {
        val plain = listOf(session(today, null, 10.0), session(today, null, 12.0))
        assertEquals(plain, HistoryRules.charted(plain + session(today, 5.0)))
        assertEquals(sessions, HistoryRules.charted(sessions + plain.take(1)))
        assertEquals(5.0, HistoryRules.charted(listOf(session(today, null, 8.0), session(today, 5.0))).single().topSet.weightKg)
    }

    @Test
    fun toGoalIsShownForAGoalOnlyAndIsNegativeOverTheGoal() {
        fun progress(goal: Goal?) = ExerciseProgress("e1", "Barbell back squat", AmountUnit.REPS, goal)
        assertEquals(2.5, HistoryRules.toGoal(progress(Goal(80.0, WeightMode.GOAL)), sessions))
        assertEquals(-7.5, HistoryRules.toGoal(progress(Goal(70.0, WeightMode.GOAL)), sessions))
        assertEquals(0.0, HistoryRules.toGoal(progress(Goal(77.5, WeightMode.GOAL)), sessions))
        assertNull(HistoryRules.toGoal(progress(Goal(80.0, WeightMode.CAP)), sessions))
        assertNull(HistoryRules.toGoal(progress(null), sessions))
        assertNull(HistoryRules.toGoal(progress(Goal(80.0, WeightMode.GOAL)), listOf(session(today, null))))
    }

    @Test
    fun oneRepMaxIsTheLatestEstimate() {
        assertEquals(86, HistoryRules.oneRepMax(sessions))
        assertNull(HistoryRules.oneRepMax(sessions.take(1)))
    }

    @Test
    fun setsListDifferentAmounts() {
        val same = Session("a", today, listOf(SessionSet(1, 6.0, 80.0), SessionSet(2, 6.0, 80.0)), topSet = TopSet(6.0, 80.0))
        val different = same.copy(sets = same.sets + SessionSet(3, 4.0, 80.0))
        assertEquals("2 × 6", HistoryRules.sets(same))
        assertEquals("3 × 6, 6, 4", HistoryRules.sets(different))
    }

    @Test
    fun activityIsGroupedByWeeksFromMonday() {
        val utc = TimeZone.UTC
        assertEquals(ActivityGroup.THIS_WEEK, HistoryRules.group(Instant.parse("2026-11-23T06:00:00Z"), today, utc))
        assertEquals(ActivityGroup.LAST_WEEK, HistoryRules.group(Instant.parse("2026-11-22T21:00:00Z"), today, utc))
        assertEquals(ActivityGroup.LAST_WEEK, HistoryRules.group(Instant.parse("2026-11-16T00:00:00Z"), today, utc))
        assertEquals(ActivityGroup.EARLIER, HistoryRules.group(Instant.parse("2026-11-15T23:59:00Z"), today, utc))
    }

    @Test
    fun activityTitlesAndCaptions() {
        val logged = ActivityEntry("LOGGED", "l1", "c1", "Ludvik", "Full body strength", Instant.parse("2026-11-27T08:05:00Z"), exerciseCount = 7)
        val swapped = logged.copy(type = "SWAPPED", exerciseName = "Front squat", originalExerciseName = "Bent-over row", at = Instant.parse("2026-11-26T08:00:00Z"))
        val rated = logged.copy(type = "RATED", exerciseName = "Deadlift", actualRpe = 9, at = Instant.parse("2026-11-20T08:00:00Z"))
        assertEquals("Ludvik logged Full body strength", HistoryRules.title(logged))
        assertEquals("Ludvik swapped Bent-over row", HistoryRules.title(swapped))
        assertEquals("Ludvik rated Deadlift RPE 9", HistoryRules.title(rated))
        assertEquals("Today, 8:05 AM · 7 exercises", HistoryRules.caption(logged, today, TimeZone.UTC))
        assertEquals("Yesterday · did Front squat instead", HistoryRules.caption(swapped, today, TimeZone.UTC))
        assertEquals("Full body strength · Nov 20", HistoryRules.caption(rated, today, TimeZone.UTC))
    }
}
