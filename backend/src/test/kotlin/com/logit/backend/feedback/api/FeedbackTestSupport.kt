package com.logit.backend.feedback.api

import com.logit.backend.log.api.LogApiTestSupport
import com.logit.backend.log.api.LogFixture
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import java.util.UUID

/** Helpers for the feedback API tests (007 contracts/feedback-api.yaml). */
abstract class FeedbackTestSupport : LogApiTestSupport() {

    /** A log of the fixture's client with a comment and RPE 8 on the first exercise, optionally a change request. */
    fun commentedLog(f: LogFixture, workoutId: UUID = f.workoutId, comment: String = "Last set was a grind", request: Boolean = false): UUID {
        val id = UUID.randomUUID()
        val requestJson = if (request) ""","changeRequest":{"proposedExerciseId":"$FRONT_SQUAT","reason":"Back squats bother my back"}""" else ""
        val planned = if (workoutId == f.workoutId) f.planned[0] else null
        val json = logJson(id, exercises = listOf(LoggedEx(planned, extra = ""","feedbackComment":"$comment","actualRpe":8$requestJson""")))
        postLog(f.clientToken, workoutId, json).andExpect { status { isCreated() } }
        return id
    }

    fun firstExercise(logId: UUID): UUID =
        jdbc.sql("SELECT id FROM workout_log_exercise WHERE log_id = ? AND position = 0").param(logId).query(UUID::class.java).single()

    fun text(id: UUID = UUID.randomUUID(), text: String = "Great session") = """{"id":"$id","text":"$text"}"""

    fun postJson(path: String, token: String, json: String = "{}"): ResultActionsDsl =
        mockMvc.post(path) { header("Authorization", "Bearer $token"); contentType = MediaType.APPLICATION_JSON; content = json }

    fun sendFeedback(token: String, logId: UUID, json: String = text()) = postJson("/api/v1/coach/logs/$logId/feedback", token, json)

    fun sendComment(token: String, logId: UUID, exerciseId: UUID, json: String = text(text = "Push the knees out")) =
        postJson("/api/v1/coach/logs/$logId/exercises/$exerciseId/comment", token, json)
}
