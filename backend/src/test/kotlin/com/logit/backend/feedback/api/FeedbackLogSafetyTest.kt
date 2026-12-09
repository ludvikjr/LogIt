package com.logit.backend.feedback.api

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.test.context.TestPropertySource
import kotlin.test.assertFalse

/** 007 FR-010, research R10: comment and feedback texts never appear in the application log. */
@ExtendWith(OutputCaptureExtension::class)
@TestPropertySource(
    properties = [
        "logging.level.org.springframework.web=DEBUG",
        "logging.level.com.logit=DEBUG",
        "logging.level.org.hibernate.SQL=DEBUG",
        "logging.level.org.hibernate.orm.jdbc.bind=TRACE",
    ],
)
class FeedbackLogSafetyTest : FeedbackTestSupport() {

    @Test
    fun `sending and reading feedback never logs its texts`(output: CapturedOutput) {
        val f = fixture()
        val log = commentedLog(f, request = true)
        val comment = "Knee pain should ease with lighter loads"
        val feedback = "Rest the shoulder until it stops hurting"
        sendComment(f.coachToken, log, firstExercise(log), text(text = comment)).andExpect { status { isCreated() } }
        sendFeedback(f.coachToken, log, text(text = feedback)).andExpect { status { isCreated() } }
        get("/api/v1/coach/logs/$log/review", f.coachToken)
        get("/api/v1/me/logs/$log/feedback", f.clientToken)
        get("/api/v1/coach/reviews?state=REVIEWED", f.coachToken)
        // 013 research R5: the change request travels with the saved log.
        get("/api/v1/me/logs/$log", f.clientToken)
        get("/api/v1/coach/logs/$log", f.coachToken)
        listOf(comment, feedback, "Last set was a grind", "Back squats bother my back").forEach {
            assertFalse(output.all.contains(it), "A comment or feedback text appeared in the logs: ${it.take(4)}…")
        }
    }
}
