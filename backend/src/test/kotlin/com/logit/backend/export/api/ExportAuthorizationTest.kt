package com.logit.backend.export.api

import com.logit.backend.video.api.VideoTestSupport
import org.junit.jupiter.api.Test
import java.util.UUID

/** 011 FR-014, FR-015 (constitution III): exports and video links only for the right users. */
class ExportAuthorizationTest : VideoTestSupport() {

    private val query = "period=ALL_BLOCKS&content=SETS&format=CSV"

    @Test
    fun `only the coach of an active client exports it`() {
        val f = fixture()
        postLog(f.clientToken, f.workoutId, simpleLog(f)).andExpect { status { isCreated() } }
        val otherCoach = createSession(createUser().id)
        val ownTraining = createUser(ownTraining = true)
        val ownToken = createSession(ownTraining.id)

        for (path in listOf("/api/v1/coach/exports/summary?clientId=${f.client.id}", "/api/v1/coach/exports/file?clientId=${f.client.id}&$query")) {
            get(path, null).andExpect { status { isUnauthorized() } }
            get(path, otherCoach).andExpect { status { isNotFound() } }
            get(path, f.clientToken).andExpect { status { isForbidden() } }
        }
        get("/api/v1/coach/exports/file?clientId=${ownTraining.id}&$query", ownToken).andExpect { status { isNotFound() } }
        get("/api/v1/coach/exports/file?$query", f.clientToken).andExpect { status { isForbidden() } }

        // A client whose collaboration ended is no longer exported (004 research R9).
        jdbc.sql("UPDATE user_account SET coach_id = NULL WHERE id = ?").param(f.client.id).update()
        get("/api/v1/coach/exports/file?clientId=${f.client.id}&$query", f.coachToken).andExpect { status { isNotFound() } }
        get("/api/v1/coach/exports/file?clientId=${UUID.randomUUID()}&$query", f.coachToken).andExpect { status { isNotFound() } }
    }

    @Test
    fun `a video link resolves only for its client and coach`() {
        val f = fixture()
        val video = uploaded(f)
        val logId = videoLog(f, listOf(video))
        val otherCoach = createSession(createUser().id)
        val otherClient = createSession(activeClient(createUser()).id)
        val link = "/api/v1/videos/$video/link"

        get(link, f.coachToken).andExpect {
            status { isOk() }
            jsonPath("$.viewer") { value("COACH") }
            jsonPath("$.logId") { value(logId.toString()) }
            jsonPath("$.reviewed") { value(false) }
        }
        sendFeedback(f.coachToken, logId).andExpect { status { isCreated() } }
        get(link, f.clientToken).andExpect {
            status { isOk() }
            jsonPath("$.viewer") { value("CLIENT") }
            jsonPath("$.reviewed") { value(true) }
        }
        get(link, null).andExpect { status { isUnauthorized() } }
        get(link, otherCoach).andExpect { status { isNotFound() } }
        get(link, otherClient).andExpect { status { isNotFound() } }
        get("/api/v1/videos/${UUID.randomUUID()}/link", f.coachToken).andExpect { status { isNotFound() } }

        val pending = uploaded(f)
        get("/api/v1/videos/$pending/link", f.clientToken).andExpect { status { isNotFound() } } // not attached to a saved log
        jdbc.sql("UPDATE exercise_video SET deleted_at = now() WHERE id = ?").param(video).update()
        get(link, f.coachToken).andExpect { status { isNotFound() } }
    }
}
