package com.logit.backend.video.domain

import com.logit.backend.common.config.LogItProperties
import com.logit.backend.support.MutableClock
import org.junit.jupiter.api.Test
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 010 research R5: signed playback tokens. */
class VideoTokensTest {
    private val clock = MutableClock()
    private val tokens = VideoTokens(LogItProperties(publicBaseUrl = "http://localhost", mailFrom = "x@y", legal = LogItProperties.Legal("v1"), videos = LogItProperties.Videos(secret = "s")), clock)
    private val video = UUID.randomUUID()
    private val viewer = UUID.randomUUID()

    @Test
    fun `a token is valid for its video and viewer for one hour`() {
        val token = tokens.token(video, viewer)
        assertEquals(viewer, tokens.verify(video, token))
        assertNull(tokens.verify(UUID.randomUUID(), token))
        assertNull(tokens.verify(video, token.dropLast(2) + "xx"))
        clock.advance(Duration.ofMinutes(61))
        assertNull(tokens.verify(video, token))
    }
}
