package com.logit.app.plan

import com.logit.app.block.BlockTexts
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Rules and texts of the client's plan views (005 FR-003 – FR-005, FR-013 – FR-019; research R4). */
class PlanRulesTest {

    @Test
    fun weekDaysStartOnTheBlocksWeekdayAndMarkToday() {
        val block = clientBlock(week = 2) // week 2: Wed Nov 11 – Tue Nov 17
        val days = PlanRules.weekDays(block, today = LocalDate(2026, 11, 17))
        assertEquals(listOf("W", "T", "F", "S", "S", "M", "T"), days.map { it.initial })
        assertEquals((11..17).toList(), days.map { it.date.day })
        assertEquals(listOf(false, false, false, false, false, false, true), days.map { it.isToday })
    }

    @Test
    fun upNextIsTheFirstWorkoutNotDoneThisWeek() {
        val block = clientBlock()
        assertEquals("w1", PlanRules.upNext(block)?.id)
        val firstDone = block.copy(workouts = block.workouts.mapIndexed { i, w -> w.copy(doneThisWeek = i == 0) })
        assertEquals("w2", PlanRules.upNext(firstDone)?.id)
        assertNull(PlanRules.upNext(block.copy(workouts = block.workouts.map { it.copy(doneThisWeek = true) })))
    }

    @Test
    fun completionAndCounts() {
        val block = clientBlock()
        assertEquals(0 to 2, PlanRules.completion(block))
        assertEquals(50, PlanRules.percent(1, 2))
        assertEquals(0, PlanRules.percent(0, 0))
        assertEquals("45 min · 7 exercises", PlanTexts.counts(block.workouts[0]))
        assertEquals("4 exercises", PlanTexts.counts(block.workouts[1]))
        assertEquals("1 superset", PlanTexts.supersets(1))
        assertEquals("2 supersets", PlanTexts.supersets(2))
        assertEquals("45 min · 7 exercises · 2 supersets", BlockTexts.counts(45, 7, 2))
    }

    @Test
    fun pastWeeksLatestFirstAndNoneInTheFirstWeek() {
        assertEquals(listOf(2, 1), PlanRules.pastWeeks(clientBlock(week = 3)).map { it.number })
        assertEquals(emptyList(), PlanRules.pastWeeks(clientBlock(week = 1)))
    }

    @Test
    fun dateRangesAndChips() {
        assertEquals("Nov 16 – 22", PlanTexts.range(LocalDate(2026, 11, 16), LocalDate(2026, 11, 22)))
        assertEquals("Nov 30 – Dec 6", PlanTexts.range(LocalDate(2026, 11, 30), LocalDate(2026, 12, 6)))
        assertEquals("Week 2 · not done yet", PlanTexts.previewChip(supersetWorkout.block))
        assertEquals("Starts Dec 14", PlanTexts.previewChip(supersetWorkout.block.copy(status = BlockStatus.UPCOMING, startDate = LocalDate(2026, 12, 14), currentWeek = null)))
        assertEquals("Starts Dec 14 · 4 weeks", PlanTexts.startsWithLength(LocalDate(2026, 12, 14), 4))
    }

    @Test
    fun previewGroupsSupersetsAndFormatsTheirValues() {
        val groups = PlanRules.previewGroups(supersetWorkout)
        assertEquals(listOf(4, null, null), groups.map { it.rounds })
        assertEquals(listOf(listOf("1a", "1b", "1c"), listOf("2"), listOf("3")), groups.map { g -> g.exercises.map { it.label } })
        val squat = groups[0].exercises[0].prescription
        assertEquals("4 × 6", PlanTexts.amount(squat))
        assertEquals("Goal 80 kg", BlockTexts.weight(squat))
        assertEquals("RPE 7–8", BlockTexts.rpe(squat))
        assertEquals("Brace", squat.note)
        val deadlift = groups[1].exercises[0].prescription
        assertEquals("3 × 1–3", PlanTexts.amount(deadlift))
        assertEquals("Cap 180 kg", BlockTexts.weight(deadlift))
        assertEquals("RPE 7–9", BlockTexts.rpe(deadlift))
        val plank = groups[2].exercises[0].prescription
        assertEquals("3 × 45 s", PlanTexts.amount(plank))
        assertNull(BlockTexts.weight(plank))
        assertNull(BlockTexts.rpe(plank))
    }
}
