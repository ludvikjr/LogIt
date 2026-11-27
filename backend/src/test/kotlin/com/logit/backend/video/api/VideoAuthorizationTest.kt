package com.logit.backend.video.api

import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import java.util.UUID

/** 010 FR-008, FR-014 (constitution III): videos only for their client and the active coach. */
class VideoAuthorizationTest : VideoTestSupport() {

    @Test
    fun `other users and former coaches cannot touch or play a video`() {
        val f = fixture()
        val video = uploaded(f)
        videoLog(f, listOf(video))
        val otherClient = createSession(activeClient(createUser()).id)
        val otherCoach = createSession(createUser().id)

        createVideo(null).andExpect { status { isUnauthorized() } }
        uploadVideo(otherClient, video).andExpect { status { isNotFound() } }
        deleteVideo(otherClient, video).andExpect { status { isNotFound() } }
        postJson("/api/v1/coach/videos/$video/review", otherCoach, """{"id":"${UUID.randomUUID()}","text":"x"}""").andExpect { status { isNotFound() } }
        postJson("/api/v1/coach/videos/$video/review", f.clientToken, """{"id":"${UUID.randomUUID()}","text":"x"}""").andExpect { status { isForbidden() } }

        // A token of the coach stops working once the collaboration ends (004 research R9).
        val coachUrl = streamUrl(get("/api/v1/coach/logs/${jdbc.sql("SELECT l.id FROM workout_log l").query(UUID::class.java).single()}/review", f.coachToken)
            .andReturn().response.contentAsString, "$.exercises[0].videos[0].streamUrl")
        mockMvc.get(coachUrl).andExpect { status { isOk() } }
        jdbc.sql("UPDATE user_account SET coach_id = NULL WHERE id = ?").param(f.client.id).update()
        mockMvc.get(coachUrl).andExpect { status { isForbidden() } }
        mockMvc.get("/api/v1/videos/$video/stream?token=forged").andExpect { status { isForbidden() } }
    }
}
