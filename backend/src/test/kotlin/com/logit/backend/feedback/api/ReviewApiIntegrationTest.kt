package com.logit.backend.feedback.api

import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals

/** 007 FR-001 – FR-009, research R1, R6, R7: the coach's lists and the workout review. */
class ReviewApiIntegrationTest : FeedbackTestSupport() {

    private fun waiting(token: String) = get("/api/v1/coach/reviews?state=WAITING", token)

    @Test
    fun `only client logs with a comment or a request wait, the longest waiting first`() {
        val f = fixture()
        val first = commentedLog(f)
        val second = commentedLog(f, workoutId = f.secondWorkoutId, comment = "Could only do 6 reps")
        jdbc.sql("UPDATE workout_log SET created_at = created_at - interval '2 days' WHERE id = ?").param(first).update()
        // A log with only an actual RPE does not wait.
        postLog(f.clientToken, f.workoutId, logJson(exercises = listOf(LoggedEx(f.planned[0], extra = ""","actualRpe":8""")), date = TODAY.minusDays(7)))

        waiting(f.coachToken).andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
            jsonPath("$[0].logId") { value(first.toString()) }
            jsonPath("$[0].clientFirstName") { value(f.client.firstName) }
            jsonPath("$[0].workoutName") { value("Full body") }
            jsonPath("$[0].commentCount") { value(1) }
            jsonPath("$[0].firstComment") { value("Last set was a grind") }
            jsonPath("$[0].firstCommentRpe") { value(8) }
            jsonPath("$[1].logId") { value(second.toString()) }
        }
    }

    @Test
    fun `logs by the coach and of own training never wait`() {
        val f = fixture()
        postCoachLog(f.coachToken, f.client.id, f.workoutId, logJson(exercises = listOf(LoggedEx(f.planned[0], extra = ""","feedbackComment":"Coach note"""")))).andExpect { status { isCreated() } }
        waiting(f.coachToken).andExpect { jsonPath("$.length()") { value(0) } }
    }

    @Test
    fun `reviewed logs are listed for 30 days, the newest first`() {
        val f = fixture()
        val older = commentedLog(f)
        val newer = commentedLog(f, workoutId = f.secondWorkoutId)
        sendFeedback(f.coachToken, older).andExpect { status { isCreated() } }
        sendFeedback(f.coachToken, newer).andExpect { status { isCreated() } }
        jdbc.sql("UPDATE workout_feedback SET sent_at = sent_at - interval '1 hour' WHERE log_id = ?").param(older).update()
        get("/api/v1/coach/reviews?state=REVIEWED", f.coachToken).andExpect {
            jsonPath("$.length()") { value(2) }
            jsonPath("$[0].logId") { value(newer.toString()) }
            jsonPath("$[0].reviewedAt") { exists() }
        }
        waiting(f.coachToken).andExpect { jsonPath("$.length()") { value(0) } }
        jdbc.sql("UPDATE workout_feedback SET sent_at = sent_at - interval '31 days' WHERE log_id = ?").param(older).update()
        get("/api/v1/coach/reviews?state=REVIEWED", f.coachToken).andExpect { jsonPath("$.length()") { value(1) } }
    }

    @Test
    fun `a client who is no longer active disappears from the lists and the review is refused`() {
        val f = fixture()
        val log = commentedLog(f)
        jdbc.sql("UPDATE user_account SET status = 'INVITED' WHERE id = ?").param(f.client.id).update()
        waiting(f.coachToken).andExpect { jsonPath("$.length()") { value(0) } }
        get("/api/v1/coach/logs/$log/review", f.coachToken).andExpect { status { isNotFound() } }
    }

    @Test
    fun `the review shows the log, the feedback parts of each exercise and the state`() {
        val f = fixture()
        val log = commentedLog(f, request = true)
        get("/api/v1/coach/logs/$log/review", f.coachToken).andExpect {
            status { isOk() }
            jsonPath("$.state") { value("WAITING") }
            jsonPath("$.log.id") { value(log.toString()) }
            jsonPath("$.log.checkIn.pain") { value("Lower back is tight") }
            jsonPath("$.clientLastName") { value(f.client.lastName) }
            jsonPath("$.exercises[0].awaitingFeedback") { value(true) }
            jsonPath("$.exercises[0].clientComment") { value("Last set was a grind") }
            jsonPath("$.exercises[0].actualRpe") { value(8) }
            jsonPath("$.exercises[0].changeRequest.proposedExerciseName") { value("Front squat") }
            jsonPath("$.exercises[0].changeRequest.status") { value("PENDING") }
            jsonPath("$.feedback") { doesNotExist() }
        }
        get("/api/v1/coach/logs/${UUID.randomUUID()}/review", f.coachToken).andExpect { status { isNotFound() } }
        assertEquals(1, jdbc.sql("SELECT count(*) FROM change_request").query(Int::class.java).single())
    }
}
