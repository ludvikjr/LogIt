package com.logit.backend.video.api

import org.hamcrest.Matchers.contains
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders
import org.springframework.test.web.servlet.get
import java.util.UUID
import kotlin.test.assertEquals

/** 010 FR-001 – FR-023 (research R3 – R6): upload, attach, play, review and the video counts. */
class VideoApiIntegrationTest : VideoTestSupport() {

    @Test
    fun `a video is created, uploaded once and refused over three minutes`() {
        val f = fixture()
        val id = UUID.randomUUID()
        createVideo(f.clientToken, id).andExpect { status { isCreated() }; jsonPath("$.status") { value("PENDING") }; jsonPath("$.available") { value(false) } }
        createVideo(f.clientToken, id).andExpect { status { isCreated() } }
        uploadVideo(f.clientToken, id).andExpect { status { isOk() }; jsonPath("$.status") { value("UPLOADED") }; jsonPath("$.streamUrl") { exists() } }
        uploadVideo(f.clientToken, id).andExpect { status { isOk() } }
        createVideo(f.clientToken, duration = 181).andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.errors[0].code") { value("VIDEO_TOO_LONG") }
        }
    }

    @Test
    fun `a removed video is gone and an attached one cannot be removed`() {
        val f = fixture()
        val removed = uploaded(f)
        deleteVideo(f.clientToken, removed).andExpect { status { isNoContent() } }
        assertEquals(0, jdbc.sql("SELECT count(*) FROM exercise_video WHERE id = ?").param(removed).query(Int::class.java).single())
        val kept = uploaded(f)
        videoLog(f, listOf(kept))
        deleteVideo(f.clientToken, kept).andExpect { status { isConflict() }; jsonPath("$.code") { value("VIDEO_ATTACHED") } }
    }

    @Test
    fun `the saved log lists its videos and a video alone makes it await review`() {
        val f = fixture()
        val video = uploaded(f, set = 2)
        val log = videoLog(f, listOf(video))
        get("/api/v1/me/logs/$log", f.clientToken).andExpect {
            jsonPath("$.exercises[0].videos[0].id") { value(video.toString()) }
            jsonPath("$.exercises[0].videos[0].setNumber") { value(2) }
        }
        get("/api/v1/coach/reviews?state=WAITING", f.coachToken).andExpect {
            jsonPath("$[0].logId") { value(log.toString()) }
            jsonPath("$[0].videoCount") { value(1) }
        }
        get("/api/v1/coach/logs/$log/review", f.coachToken).andExpect {
            jsonPath("$.exercises[0].awaitingFeedback") { value(true) }
            jsonPath("$.exercises[0].videos[0].id") { value(video.toString()) }
        }
    }

    @Test
    fun `a video uploaded after the save makes the log await review`() {
        val f = fixture()
        val pending = UUID.randomUUID()
        createVideo(f.clientToken, pending).andExpect { status { isCreated() } }
        val log = videoLog(f, listOf(pending))
        assertEquals(false, needsReview(log))
        uploadVideo(f.clientToken, pending).andExpect { status { isOk() } }
        assertEquals(true, needsReview(log))
    }

    @Test
    fun `the coach cannot attach videos when logging for a client`() {
        val f = fixture()
        val video = uploaded(f)
        val json = logJson(UUID.randomUUID(), exercises = listOf(LoggedEx(f.planned[0], extra = ""","videos":[{"id":"$video","setNumber":1}]""")))
        postCoachLog(f.coachToken, f.client.id, f.workoutId, json).andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.errors[0].code") { value("VIDEOS_NOT_ALLOWED") }
        }
    }

    @Test
    fun `a video plays with ranges and its signed token expires`() {
        val f = fixture()
        val id = UUID.randomUUID()
        createVideo(f.clientToken, id).andExpect { status { isCreated() } }
        val url = streamUrl(uploadVideo(f.clientToken, id).andReturn().response.contentAsString)
        mockMvc.get(url).andExpect { status { isOk() }; content { contentType("video/mp4") } }
        val part = mockMvc.get(url) { header(HttpHeaders.RANGE, "bytes=0-3") }.andExpect { status { isPartialContent() } }.andReturn()
        assertEquals(4, part.response.contentAsByteArray.size)
        mockMvc.get(url.replace(id.toString(), UUID.randomUUID().toString())).andExpect { status { isForbidden() } }
        clock.advance(java.time.Duration.ofHours(2))
        mockMvc.get(url).andExpect { status { isForbidden() } }
    }

    @Test
    fun `the coach reviews a video once and the client sees it`() {
        val f = fixture()
        val video = uploaded(f)
        val log = videoLog(f, listOf(video))
        val review = UUID.randomUUID()
        val body = """{"id":"$review","text":"Push the knees out"}"""
        postJson("/api/v1/coach/videos/$video/review", f.coachToken, body).andExpect {
            status { isCreated() }
            jsonPath("$.review.text") { value("Push the knees out") }
        }
        postJson("/api/v1/coach/videos/$video/review", f.coachToken, body).andExpect { status { isCreated() } }
        postJson("/api/v1/coach/videos/$video/review", f.coachToken, """{"id":"${UUID.randomUUID()}","text":"Again"}""").andExpect {
            status { isConflict() }; jsonPath("$.code") { value("ALREADY_REVIEWED") }
        }
        get("/api/v1/me/logs/$log/feedback", f.clientToken).andExpect {
            status { isOk() }
            jsonPath("$.exercises[0].videos[0].review.text") { value("Push the knees out") }
        }
        get("/api/v1/me/activity", f.clientToken).andExpect { jsonPath("$[?(@.type == 'VIDEO_REVIEWED')].isNew") { value(contains(true)) } }
        postJson("/api/v1/me/logs/$log/feedback/seen", f.clientToken)
        get("/api/v1/me/activity", f.clientToken).andExpect { jsonPath("$[?(@.type == 'VIDEO_REVIEWED')].isNew") { value(contains(false)) } }
        get("/api/v1/coach/progress", f.coachToken).andExpect { jsonPath("$.videosReviewed") { value(1) } }
        get("/api/v1/coach/activity", f.coachToken).andExpect { jsonPath("$.items[?(@.type == 'UPLOADED')].videoCount") { value(contains(1)) } }
    }

    private fun needsReview(log: UUID) =
        jdbc.sql("SELECT needs_review FROM workout_log WHERE id = ?").param(log).query(Boolean::class.java).single()
}
