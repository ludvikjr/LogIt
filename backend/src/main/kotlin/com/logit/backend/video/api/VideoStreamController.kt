package com.logit.backend.video.api

import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.video.domain.VideoService
import com.logit.backend.video.domain.VideoStorage
import com.logit.backend.video.domain.VideoTokens
import com.logit.backend.video.persistence.ExerciseVideo
import org.springframework.core.io.Resource
import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * Playback of videos and thumbnails with a signed token (010 research R5). Spring serves `Range`
 * requests of a `Resource` body with `206`, so players do not download the whole file. Responses
 * are private to the device.
 */
@RestController
class VideoStreamController(
    private val videos: VideoService,
    private val tokens: VideoTokens,
    private val storage: VideoStorage,
) {
    @GetMapping("/api/v1/videos/{videoId}/stream")
    fun stream(@PathVariable videoId: UUID, @RequestParam token: String): ResponseEntity<Resource> {
        val video = authorized(videoId, token)
        return file(video.storageKey, MediaType.parseMediaType("video/mp4"))
    }

    @GetMapping("/api/v1/videos/{videoId}/thumbnail")
    fun thumbnail(@PathVariable videoId: UUID, @RequestParam token: String): ResponseEntity<Resource> {
        val video = authorized(videoId, token)
        return file(video.thumbnailKey, MediaType.IMAGE_JPEG)
    }

    private fun authorized(videoId: UUID, token: String): ExerciseVideo {
        val viewer = tokens.verify(videoId, token) ?: throw ApiException(HttpStatus.FORBIDDEN, ProblemCode.FORBIDDEN)
        val video = videos.playable(videoId, viewer) ?: throw ApiException(HttpStatus.FORBIDDEN, ProblemCode.FORBIDDEN)
        if (video.deletedAt != null) throw ApiException(HttpStatus.GONE, ProblemCode.NOT_FOUND)
        return video
    }

    private fun file(key: String?, type: MediaType): ResponseEntity<Resource> {
        val resource = key?.let(storage::open) ?: throw ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)
        return ResponseEntity.ok().contentType(type).cacheControl(CacheControl.noStore()).body(resource)
    }
}
