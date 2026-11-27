package com.logit.backend.video.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.video.domain.VideoService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** The coach's review of a video (010 FR-013; contracts/videos-api.yaml). */
@RestController
class CoachVideoController(private val videos: VideoService) {
    @PostMapping("/api/v1/coach/videos/{videoId}/review")
    fun review(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable videoId: UUID,
        @RequestBody input: ReviewInput,
    ): ResponseEntity<VideoDto> = ResponseEntity.status(HttpStatus.CREATED).body(videos.review(session.user, videoId, input))
}
