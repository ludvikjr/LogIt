package com.logit.backend.video.domain

import com.logit.backend.video.api.VideoTestSupport
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.web.servlet.get
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals

/** 010 FR-022 (research R3, R4, R7): retention of reviewed, unreviewed and unfinished videos. */
class VideoRetentionJobTest : VideoTestSupport() {
    @Autowired lateinit var job: VideoRetentionJob

    @Test
    fun `files are deleted 90 days after the review and unfinished videos after a day`() {
        val f = fixture()
        val reviewed = uploaded(f)
        val log = videoLog(f, listOf(reviewed))
        postJson("/api/v1/coach/videos/$reviewed/review", f.coachToken, """{"id":"${UUID.randomUUID()}","text":"Good"}""").andExpect { status { isCreated() } }
        val unattached = UUID.randomUUID()
        createVideo(f.clientToken, unattached)

        clock.advance(Duration.ofHours(25))
        job.run()
        assertEquals(0, count(unattached))
        assertEquals(1, count(reviewed))

        clock.advance(Duration.ofDays(90))
        job.run()
        assertEquals(1, jdbc.sql("SELECT count(*) FROM exercise_video WHERE id = ? AND deleted_at IS NOT NULL").param(reviewed).query(Int::class.java).single())
        // Sessions expire after 30 days (001), so the client logs in again.
        get("/api/v1/me/logs/$log/feedback", createSession(f.client.id)).andExpect {
            jsonPath("$.exercises[0].videos[0].available") { value(false) }
            jsonPath("$.exercises[0].videos[0].review.text") { value("Good") }
            jsonPath("$.exercises[0].videos[0].streamUrl") { doesNotExist() }
        }
        assertEquals(false, java.nio.file.Files.exists(videoDir.resolve("$reviewed-video")))
    }

    private fun count(id: UUID) = jdbc.sql("SELECT count(*) FROM exercise_video WHERE id = ?").param(id).query(Int::class.java).single()
}
