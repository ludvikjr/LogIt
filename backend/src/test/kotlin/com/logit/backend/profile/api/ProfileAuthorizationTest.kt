package com.logit.backend.profile.api

import com.logit.backend.feedback.api.FeedbackTestSupport
import org.junit.jupiter.api.Test

/** 009 FR-011 (constitution III): each profile is the caller's own; the coach's needs the coach role. */
class ProfileAuthorizationTest : FeedbackTestSupport() {

    @Test
    fun `profiles need a session, the coach role and show only the caller's data`() {
        val f = fixture()
        sendFeedback(f.coachToken, commentedLog(f)).andExpect { status { is2xxSuccessful() } }
        val otherCoach = createSession(createUser().id)

        get("/api/v1/me/profile", null).andExpect { status { isUnauthorized() } }
        get("/api/v1/coach/profile", null).andExpect { status { isUnauthorized() } }
        get("/api/v1/coach/profile", f.clientToken).andExpect { status { isForbidden() } }
        get("/api/v1/coach/profile", otherCoach).andExpect {
            status { isOk() }
            jsonPath("$.clients") { value(0) }
            jsonPath("$.blocksRunning") { value(0) }
            jsonPath("$.reviewed") { value(0) }
        }
    }
}
