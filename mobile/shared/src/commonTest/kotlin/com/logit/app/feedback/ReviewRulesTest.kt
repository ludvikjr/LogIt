package com.logit.app.feedback

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Rules of the review screens (007 FR-002, FR-008, FR-009, FR-016; research R7, R11). */
class ReviewRulesTest {

    @Test
    fun exercisesAwaitingFeedbackComeFirstInWorkoutOrder() {
        val (awaiting, others) = ReviewRules.exercises(review())
        assertEquals(listOf("1b", "3"), awaiting.map { it.label })
        assertEquals(listOf("x2", "x4"), awaiting.map { it.exercise.id })
        assertEquals(listOf("x1", "x3"), others.map { it.exercise.id })
        assertEquals(listOf("1a", "2"), others.map { it.label })
        assertTrue(awaiting[1].notPerformed) // a request on an exercise without filled sets
        assertEquals("170 kg", others[1].topSet)
    }

    @Test
    fun waitingTimeIsMinutesHoursOrDays() {
        assertEquals("25 min", ReviewRules.waiting(savedAt, savedAt + 25.minutes))
        assertEquals("1 hour", ReviewRules.waiting(savedAt, savedAt + 90.minutes))
        assertEquals("2 hours", ReviewRules.waiting(savedAt, savedAt + 2.hours))
        assertEquals("3 days", ReviewRules.waiting(savedAt, savedAt + 3.days + 4.hours))
    }

    @Test
    fun aQuickReplyIsAppendedAsASentence() {
        assertEquals("Great work.", ReviewRules.appendQuickReply("", "Great work"))
        assertEquals("Depth is better. Add weight next week.", ReviewRules.appendQuickReply("Depth is better. ", "Add weight next week"))
    }

    @Test
    fun textsOfTheLists() {
        assertEquals("1 comment", ReviewRules.comments(1))
        assertEquals("RPE 9 · Very hard", ReviewRules.rpe(9))
        assertEquals("6:52 PM", ReviewRules.time(kotlin.time.Instant.parse("2026-11-16T18:52:00Z"), TimeZone.UTC))
        assertEquals("Nov 2", ReviewRules.day(kotlin.time.Instant.parse("2026-11-02T10:00:00Z"), savedAt, TimeZone.UTC))
        assertEquals("yesterday", ReviewRules.day(savedAt - 1.days, savedAt, TimeZone.UTC))
    }
}
