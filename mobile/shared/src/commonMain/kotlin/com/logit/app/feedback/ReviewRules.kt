package com.logit.app.feedback

import com.logit.app.block.BlockTexts
import com.logit.app.log.LoggedExercise
import com.logit.app.log.WorkoutSummaryRules
import com.logit.app.log.rpeBand
import com.logit.app.block.exerciseLabels
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

/** An exercise of the review with what the coach needs to answer it. */
data class ReviewExercise(
    val label: String,
    val exercise: LoggedExercise,
    val feedback: ExerciseFeedback?,
    val topSet: String,
) {
    val awaiting: Boolean get() = feedback?.awaitingFeedback == true

    /** An exercise left without filled sets (007 FR-009). */
    val notPerformed: Boolean get() = exercise.sets.isEmpty()
}

/** Rules and texts of the review screens (007 FR-002 – FR-009, FR-016; research R6, R7, R11). */
object ReviewRules {

    /** The exercises awaiting feedback first, then the others, each group in workout order (FR-008, FR-009). */
    fun exercises(review: WorkoutReview): Pair<List<ReviewExercise>, List<ReviewExercise>> {
        val labels = exerciseLabels(review.log.exercises.map { it.supersetKey })
        val byId = review.exercises.associateBy { it.logExerciseId }
        val all = review.log.exercises.mapIndexed { i, e ->
            ReviewExercise(labels[i], e, byId[e.id], WorkoutSummaryRules.topSetValue(e))
        }
        return all.partition { it.awaiting }
    }

    /** The exercise has a change request that no coach comment has answered yet (FR-017, FR-031). */
    fun pendingRequest(e: ExerciseFeedback): Boolean = e.changeRequest?.answered == false && e.coachComment == null

    /** The overall feedback waits until every change request is answered (FR-017). */
    fun hasPendingRequest(review: WorkoutReview): Boolean = review.exercises.any { pendingRequest(it) }

    /**
     * The coach can reply to the exercise: before the overall feedback, or afterwards only to answer
     * a change request still pending (FR-021).
     */
    fun canReply(review: WorkoutReview, logExerciseId: String): Boolean {
        val e = review.exercises.firstOrNull { it.logExerciseId == logExerciseId } ?: return false
        if (e.coachComment != null) return false
        return !review.reviewed || pendingRequest(e)
    }

    /** "25 min", "2 hours", "3 days" since the workout was saved. */
    fun waiting(savedAt: Instant, now: Instant): String = elapsed(now - savedAt)

    private fun elapsed(d: Duration): String = when {
        d.inWholeMinutes < 60 -> "${d.inWholeMinutes.coerceAtLeast(1)} min"
        d.inWholeHours < 24 -> plural(d.inWholeHours, "hour")
        else -> plural(d.inWholeDays, "day")
    }

    private fun plural(n: Long, word: String) = "$n ${if (n == 1L) word else word + "s"}"

    fun comments(n: Int) = "$n ${if (n == 1) "comment" else "comments"}"

    /** "1 change request", "2 change requests" (013 FR-011). */
    fun changeRequests(n: Int) = "$n ${if (n == 1) "change request" else "change requests"}"

    /** "1 video", "6 videos" (010 FR-010). */
    fun videos(n: Int) = "$n ${if (n == 1) "video" else "videos"}"

    fun rpe(rpe: Int) = "RPE $rpe · ${rpeBand(rpe)}"

    /** The day of an instant: the weekday within the last six days, otherwise "Nov 13" (Figma 198:12206). */
    fun day(instant: Instant, now: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): String {
        val date = instant.toLocalDateTime(zone).date
        val today = now.toLocalDateTime(zone).date
        val days = date.daysUntil(today)
        return when {
            days == 0 -> "today"
            days == 1 -> "yesterday"
            days in 2..6 -> date.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
            else -> BlockTexts.shortDate(date)
        }
    }

    /** "6:52 PM" of the time a comment or feedback was sent. */
    fun time(instant: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): String {
        val t = instant.toLocalDateTime(zone)
        val hour = (t.hour + 11) % 12 + 1
        return "$hour:${t.minute.toString().padStart(2, '0')} ${if (t.hour < 12) "AM" else "PM"}"
    }

    /** "3 workouts to review" of the home card (FR-027). */
    fun workoutsToReview(n: Int) = "$n ${if (n == 1) "workout" else "workouts"} to review"

    /** "4 comments · oldest since Saturday", or the note with nothing waiting (FR-027). */
    fun cardCaption(waiting: List<ReviewListItem>, now: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): String {
        val oldest = waiting.minOfOrNull { it.savedAt } ?: return "Nothing is waiting for your feedback"
        val date = oldest.toLocalDateTime(zone).date
        val days = date.daysUntil(now.toLocalDateTime(zone).date)
        val since = when {
            days == 0 -> "today"
            days == 1 -> "yesterday"
            days in 2..6 -> date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
            else -> BlockTexts.shortDate(date)
        }
        val videos = waiting.sumOf { it.videoCount }
        val counts = listOfNotNull(videos.takeIf { it > 0 }?.let(::videos), waiting.sumOf { it.commentCount }.takeIf { it > 0 || videos == 0 }?.let(::comments))
        return "${counts.joinToString(" · ")} · oldest since $since"
    }

    const val TEXT_MAX = 1000
}
