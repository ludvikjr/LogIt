package com.logit.backend.video.domain

import com.logit.backend.common.config.LogItProperties
import org.springframework.stereotype.Component
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.util.Base64
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Signed playback URLs of a video (010 research R5): an HMAC-SHA256 of the video, the viewer and the
 * expiry. Players load them without the session header; a token is valid for one hour and one video.
 */
@Component
class VideoTokens(properties: LogItProperties, private val clock: Clock) {
    private val key: ByteArray = properties.videos.secret.takeIf { it.isNotBlank() }?.toByteArray()
        ?: ByteArray(32).also { SecureRandom().nextBytes(it) }

    fun token(videoId: UUID, viewerId: UUID, validity: Duration = VALIDITY): String {
        val expires = clock.instant().plus(validity).epochSecond
        val payload = "$videoId.$viewerId.$expires"
        return "${encode(viewerId.toString().toByteArray())}.$expires.${sign(payload)}"
    }

    /** The viewer of a valid, unexpired token of [videoId]; null otherwise. */
    fun verify(videoId: UUID, token: String): UUID? {
        val parts = token.split('.')
        if (parts.size != 3) return null
        val viewer = runCatching { UUID.fromString(String(Base64.getUrlDecoder().decode(parts[0]))) }.getOrNull() ?: return null
        val expires = parts[1].toLongOrNull() ?: return null
        if (expires < clock.instant().epochSecond) return null
        val expected = sign("$videoId.$viewer.$expires")
        return viewer.takeIf { MessageDigest.isEqual(expected.toByteArray(), parts[2].toByteArray()) }
    }

    fun streamUrl(videoId: UUID, viewerId: UUID) = "/api/v1/videos/$videoId/stream?token=${token(videoId, viewerId)}"

    fun thumbnailUrl(videoId: UUID, viewerId: UUID) = "/api/v1/videos/$videoId/thumbnail?token=${token(videoId, viewerId)}"

    private fun sign(payload: String): String {
        val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(key, "HmacSHA256")) }
        return encode(mac.doFinal(payload.toByteArray()))
    }

    private fun encode(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    companion object {
        val VALIDITY: Duration = Duration.ofHours(1)
    }
}
