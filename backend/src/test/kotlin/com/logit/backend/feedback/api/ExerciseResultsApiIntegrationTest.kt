package com.logit.backend.feedback.api

import org.junit.jupiter.api.Test

/** 013 FR-007, FR-010, FR-011, research R1, R4: the change request in the saved log and the overview count. */
class ExerciseResultsApiIntegrationTest : FeedbackTestSupport() {

    @Test
    fun `the saved log carries the change request of an exercise, pending and then answered, and the coach's name`() {
        val f = fixture()
        val log = commentedLog(f, request = true)
        get("/api/v1/me/logs/$log", f.clientToken).andExpect {
            status { isOk() }
            jsonPath("$.coachFirstName") { value(f.coach.firstName) }
            jsonPath("$.exercises[0].changeRequest.proposedExerciseName") { value("Front squat") }
            jsonPath("$.exercises[0].changeRequest.reason") { value("Back squats bother my back") }
            jsonPath("$.exercises[0].changeRequest.status") { value("PENDING") }
            jsonPath("$.exercises[0].changeRequest.answeredAt") { doesNotExist() }
        }
        sendComment(f.coachToken, log, firstExercise(log)).andExpect { status { isCreated() } }
        get("/api/v1/me/logs/$log", f.clientToken).andExpect {
            jsonPath("$.exercises[0].changeRequest.status") { value("ANSWERED") }
            jsonPath("$.exercises[0].changeRequest.answeredAt") { exists() }
        }
        get("/api/v1/coach/logs/$log", f.coachToken).andExpect {
            status { isOk() }
            jsonPath("$.exercises[0].changeRequest.status") { value("ANSWERED") }
        }
        val other = createSession(createUser().id)
        get("/api/v1/coach/logs/$log", other).andExpect { status { isNotFound() } }
    }

    @Test
    fun `an exercise without a request has none`() {
        val f = fixture()
        val log = commentedLog(f)
        get("/api/v1/me/logs/$log", f.clientToken).andExpect {
            jsonPath("$.exercises[0].changeRequest") { doesNotExist() }
            jsonPath("$.exercises[0].feedbackComment") { value("Last set was a grind") }
            jsonPath("$.exercises[0].actualRpe") { value(8) }
        }
    }

    @Test
    fun `a waiting row counts the change requests of the log`() {
        val f = fixture()
        val withRequest = commentedLog(f, request = true)
        val withoutRequest = commentedLog(f, workoutId = f.secondWorkoutId)
        get("/api/v1/coach/reviews?state=WAITING", f.coachToken).andExpect {
            jsonPath("$[?(@.logId == '$withRequest')].changeRequestCount") { value(1) }
            jsonPath("$[?(@.logId == '$withoutRequest')].changeRequestCount") { value(0) }
        }
    }
}
