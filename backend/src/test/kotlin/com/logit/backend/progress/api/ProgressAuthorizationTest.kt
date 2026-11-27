package com.logit.backend.progress.api

import org.junit.jupiter.api.Test

/** 008 FR-027 (constitution III): every history endpoint refuses other users. */
class ProgressAuthorizationTest : ProgressTestSupport() {

    @Test
    fun `another coach and another client see nothing of the client`() {
        val f = fixture()
        squatLog(f, "80", extra = ""","feedbackComment":"Grind"""")
        val otherCoach = createSession(createUser().id)
        val otherClient = createSession(activeClient(f.coach).id)

        get("/api/v1/coach/progress", otherCoach).andExpect { jsonPath("$.activeClients") { value(0) } }
        get("/api/v1/coach/activity", otherCoach).andExpect { jsonPath("$.total") { value(0) } }
        get("/api/v1/coach/clients/${f.client.id}/exercises/$SQUAT/progress", otherCoach).andExpect { status { isNotFound() } }
        get("/api/v1/coach/blocks/${f.blockId}/history", otherCoach).andExpect { status { isNotFound() } }
        get("/api/v1/me/blocks/${f.blockId}", otherClient).andExpect { status { isNotFound() } }
        get("/api/v1/me/exercises/$SQUAT/progress", otherClient).andExpect { jsonPath("$.sessions.length()") { value(0) } }
        get("/api/v1/me/exercises/$SQUAT/progress?plannedExerciseId=${f.planned[0]}", otherClient).andExpect { jsonPath("$.goal") { doesNotExist() } }

        get("/api/v1/coach/progress", f.clientToken).andExpect { status { isForbidden() } }
        get("/api/v1/coach/activity", f.clientToken).andExpect { status { isForbidden() } }
        get("/api/v1/coach/blocks/${f.blockId}/history", f.clientToken).andExpect { status { isForbidden() } }
        get("/api/v1/me/progress", null).andExpect { status { isUnauthorized() } }
    }
}
