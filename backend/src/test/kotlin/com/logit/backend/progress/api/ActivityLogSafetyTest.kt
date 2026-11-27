package com.logit.backend.progress.api

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.test.context.TestPropertySource
import kotlin.test.assertFalse

/** 008 FR-030, research R5: comments in the coach's activity never appear in the application log. */
@ExtendWith(OutputCaptureExtension::class)
@TestPropertySource(properties = ["logging.level.org.springframework.web=DEBUG", "logging.level.com.logit=DEBUG", "logging.level.org.hibernate.orm.jdbc.bind=TRACE"])
class ActivityLogSafetyTest : ProgressTestSupport() {

    @Test
    fun `reading the activity never logs a comment`(output: CapturedOutput) {
        val f = fixture()
        val comment = "Sharp pain in the left knee"
        squatLog(f, "80", extra = ""","feedbackComment":"$comment"""")
        get("/api/v1/coach/activity", f.coachToken).andExpect { status { isOk() } }
        assertFalse(output.all.contains(comment), "A comment appeared in the logs")
    }
}
