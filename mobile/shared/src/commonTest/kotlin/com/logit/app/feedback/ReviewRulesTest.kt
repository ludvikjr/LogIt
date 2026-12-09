package com.logit.app.feedback

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
    fun theHomeCardCountsWorkoutsAndCommentsAndNamesTheOldestDay() {
        val item = ReviewListItem("l1", "c1", "Ludvik", "Novák", "Full body", savedAt, 2)
        val later = item.copy(logId = "l2", savedAt = savedAt + 1.days, commentCount = 1)
        assertEquals("0 workouts to review", ReviewRules.workoutsToReview(0))
        assertEquals("1 workout to review", ReviewRules.workoutsToReview(1))
        assertEquals("Nothing is waiting for your feedback", ReviewRules.cardCaption(emptyList(), savedAt, TimeZone.UTC))
        // savedAt is Monday, Nov 16; three days later the oldest is named by its weekday.
        assertEquals("3 comments · oldest since Monday", ReviewRules.cardCaption(listOf(later, item), savedAt + 3.days, TimeZone.UTC))
        assertEquals("2 comments · oldest since Nov 16", ReviewRules.cardCaption(listOf(item), savedAt + 9.days, TimeZone.UTC))
    }

    @Test
    fun textsOfTheLists() {
        assertEquals("1 comment", ReviewRules.comments(1))
        assertEquals("1 change request", ReviewRules.changeRequests(1))
        assertEquals("2 change requests", ReviewRules.changeRequests(2))
        assertEquals("RPE 9 · Very hard", ReviewRules.rpe(9))
        assertEquals("6:52 PM", ReviewRules.time(kotlin.time.Instant.parse("2026-11-16T18:52:00Z"), TimeZone.UTC))
        assertEquals("Nov 2", ReviewRules.day(kotlin.time.Instant.parse("2026-11-02T10:00:00Z"), savedAt, TimeZone.UTC))
        assertEquals("yesterday", ReviewRules.day(savedAt - 1.days, savedAt, TimeZone.UTC))
    }

    @Test
    fun aChangeRequestIsPendingUntilTheCoachAnswersIt() {
        assertTrue(ReviewRules.hasPendingRequest(review()))
        assertFalse(ReviewRules.hasPendingRequest(review(request = "ANSWERED")))
        // A comment just sent answers the request before the refreshed review says so.
        assertFalse(ReviewRules.hasPendingRequest(review(requestComment = CoachComment("c", "x4", "Ok", savedAt))))
    }

    @Test
    fun afterTheReviewOnlyAPendingRequestCanBeAnswered() {
        val waiting = review()
        assertTrue(ReviewRules.canReply(waiting, "x2"))
        val reviewed = review(state = "REVIEWED")
        assertFalse(ReviewRules.canReply(reviewed, "x2"))
        assertTrue(ReviewRules.canReply(reviewed, "x4"))
        assertFalse(ReviewRules.canReply(review(state = "REVIEWED", request = "ANSWERED"), "x4"))
        assertFalse(ReviewRules.canReply(waiting, "unknown"))
    }
}
