package com.logit.backend.feedback.api

import org.junit.jupiter.api.Test
import java.util.UUID

/** 007 FR-026, research R9 (constitution III): every feedback endpoint refuses other users. */
class FeedbackAuthorizationTest : FeedbackTestSupport() {

    @Test
    fun `another coach, another client and a client calling coach endpoints are refused`() {
        val f = fixture()
        val log = commentedLog(f)
        val exercise = firstExercise(log)
        val otherCoach = createSession(createUser().id)
        val otherClient = createSession(activeClient(f.coach).id)

        get("/api/v1/coach/reviews?state=WAITING", otherCoach).andExpect { jsonPath("$.length()") { value(0) } }
        get("/api/v1/coach/reviews?state=WAITING", f.clientToken).andExpect { status { isForbidden() } }
        get("/api/v1/coach/logs/$log/review", otherCoach).andExpect { status { isNotFound() } }
        get("/api/v1/coach/logs/$log/review", f.clientToken).andExpect { status { isForbidden() } }
        sendComment(otherCoach, log, exercise).andExpect { status { isNotFound() } }
        sendComment(f.clientToken, log, exercise).andExpect { status { isForbidden() } }
        sendFeedback(otherCoach, log).andExpect { status { isNotFound() } }
        sendFeedback(f.clientToken, log).andExpect { status { isForbidden() } }
        sendComment(f.coachToken, log, UUID.randomUUID()).andExpect { status { isNotFound() } }

        sendFeedback(f.coachToken, log).andExpect { status { isCreated() } }
        get("/api/v1/me/logs/$log/feedback", otherClient).andExpect { status { isNotFound() } }
        get("/api/v1/me/logs/$log/feedback", f.coachToken).andExpect { status { isNotFound() } }
        postJson("/api/v1/me/logs/$log/feedback/seen", otherClient).andExpect { status { isNotFound() } }
        get("/api/v1/me/logs/$log/feedback", null).andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `logs without a review have no review endpoints`() {
        val f = fixture()
        val byCoach = UUID.randomUUID()
        postCoachLog(f.coachToken, f.client.id, f.workoutId, logJson(byCoach, exercises = listOf(LoggedEx(f.planned[0], extra = ""","feedbackComment":"Coach note"""")))).andExpect { status { isCreated() } }
        get("/api/v1/coach/logs/$byCoach/review", f.coachToken).andExpect { status { isNotFound() } }
        sendFeedback(f.coachToken, byCoach).andExpect { status { isNotFound() } }
    }
}
