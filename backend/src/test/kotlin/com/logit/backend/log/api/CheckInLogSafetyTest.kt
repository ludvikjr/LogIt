package com.logit.backend.log.api

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.servlet.post
import org.springframework.http.MediaType
import java.util.UUID
import kotlin.test.assertFalse

/** The check-in is health data and the free texts are personal: none of them appear in the logs (006 FR-006, constitution III). */
@ExtendWith(OutputCaptureExtension::class)
@TestPropertySource(
    properties = [
        "logging.level.org.springframework.web=DEBUG",
        "logging.level.com.logit=DEBUG",
        "logging.level.org.hibernate.SQL=DEBUG",
        "logging.level.org.hibernate.orm.jdbc.bind=TRACE",
    ],
)
class CheckInLogSafetyTest : LogApiTestSupport() {

    @Test
    fun `saving and reading a log never logs the check-in, feedback or a change request reason`(output: CapturedOutput) {
        val f = fixture()
        val id = UUID.randomUUID()
        val pain = "Left knee sore on stairs"
        val comment = "Grind on the last set"
        val reason = "Squats bother my lower back"
        val json = logJson(id, exercises = listOf(LoggedEx(f.planned[0], extra = ""","feedbackComment":"$comment","actualRpe":8""")), sleep = "6.5", pain = pain)
        postLog(f.clientToken, f.workoutId, json).andExpect { status { isCreated() } }
        get("/api/v1/me/logs/$id", f.clientToken)
        mockMvc.post("/api/v1/me/change-requests") {
            header("Authorization", "Bearer ${f.clientToken}"); contentType = MediaType.APPLICATION_JSON
            content = """{"id":"${UUID.randomUUID()}","workoutId":"${f.workoutId}","originalExerciseId":"$SQUAT","proposedExerciseId":"$FRONT_SQUAT","reason":"$reason"}"""
        }.andExpect { status { isCreated() } }
        val logs = output.all
        listOf(pain, comment, reason).forEach { assertFalse(logs.contains(it), "A health or personal value appeared in the logs: ${it.take(4)}…") }
        assertFalse(Regex("\\b6\\.5\\b").containsMatchIn(logs), "The sleep hours appeared in the logs")
    }
}
