package com.logit.backend.video.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.video.domain.VideoService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.util.UUID

/** The client's videos before and while they are uploaded (010 contracts/videos-api.yaml). */
@RestController
class MyVideoController(private val videos: VideoService) {

    @PostMapping("/api/v1/me/videos")
    fun create(@AuthenticationPrincipal session: AuthenticatedSession, @RequestBody input: VideoInput): ResponseEntity<VideoDto> =
        ResponseEntity.status(HttpStatus.CREATED).body(videos.create(session.user, input))

    @PutMapping("/api/v1/me/videos/{videoId}/content", consumes = ["multipart/form-data"])
    fun upload(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable videoId: UUID,
        @RequestPart("video") video: MultipartFile,
        @RequestPart("thumbnail") thumbnail: MultipartFile,
    ): VideoDto = videos.upload(session.user, videoId, video, thumbnail)

    @DeleteMapping("/api/v1/me/videos/{videoId}")
    fun delete(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable videoId: UUID): ResponseEntity<Unit> {
        videos.delete(session.user, videoId)
        return ResponseEntity.noContent().build()
    }
}
