package com.logit.app.video

import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import io.ktor.client.plugins.onUpload
import io.ktor.client.plugins.timeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import io.ktor.client.request.forms.ChannelProvider
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.writeFully
import io.ktor.utils.io.writer
import kotlinx.coroutines.GlobalScope
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.serialization.Serializable
import kotlin.time.Instant

// Models of 010 contracts/videos-api.yaml.

@Serializable
data class VideoReview(val text: String, val sentAt: Instant) {
    override fun toString() = "VideoReview(sentAt=$sentAt)"
}

@Serializable
data class Video(
    val id: String,
    val setNumber: Int,
    val durationSeconds: Int,
    val status: String,
    val available: Boolean,
    val uploadedAt: Instant? = null,
    val streamUrl: String? = null,
    val thumbnailUrl: String? = null,
    val review: VideoReview? = null,
)

@Serializable
data class LoggedVideoInput(val id: String, val setNumber: Int)

@Serializable
internal data class VideoInput(val id: String, val setNumber: Int, val durationSeconds: Int)

@Serializable
internal data class ReviewInput(val id: String, val text: String) {
    override fun toString() = "ReviewInput(id=$id)"
}

/** A reduced video on the device, ready to upload (research R2). */
data class LocalVideo(val path: String, val thumbnail: ByteArray, val durationSeconds: Int) {
    override fun equals(other: Any?) = other is LocalVideo && other.path == path
    override fun hashCode() = path.hashCode()
}

/** Endpoints of 010 contracts/videos-api.yaml, called with the current session. */
interface VideoApi {
    suspend fun create(id: String, setNumber: Int, durationSeconds: Int): ApiResult<Video>
    suspend fun upload(id: String, video: LocalVideo, onProgress: (Float) -> Unit): ApiResult<Video>
    suspend fun delete(id: String): ApiResult<Unit>
    suspend fun review(videoId: String, reviewId: String, text: String): ApiResult<Video>

    /** An absolute URL of a signed playback path (`/api/v1/videos/…`). */
    fun absolute(path: String): String

    /** The bytes of a signed thumbnail URL; null when it cannot be loaded. */
    suspend fun thumbnail(url: String): ByteArray?

    /** Who opens a video link from an exported file (011 contracts/export-api.yaml); `404` for anyone else. */
    suspend fun link(videoId: String): ApiResult<VideoLinkTarget>
}

/** A `401` ends the session on this device, which shows the login screen (001 research R11). */
class KtorVideoApi(private val client: ApiClient, private val sessions: SessionManager, private val baseUrl: String) : VideoApi {

    override suspend fun create(id: String, setNumber: Int, durationSeconds: Int) = authorized<Video> {
        client.call { method = HttpMethod.Post; url("me/videos"); bearerAuth(it); setBody(VideoInput(id, setNumber, durationSeconds)) }
    }

    override suspend fun upload(id: String, video: LocalVideo, onProgress: (Float) -> Unit) = authorized<Video> { token ->
        val path = Path(video.path)
        val size = SystemFileSystem.metadataOrNull(path)?.size ?: return@authorized ApiResult.NetworkError
        client.call {
            method = HttpMethod.Put
            url("me/videos/$id/content")
            bearerAuth(token)
            timeout { requestTimeoutMillis = UPLOAD_TIMEOUT_MS }
            contentType(ContentType.MultiPart.FormData)
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append("video", ChannelProvider(size) { fileChannel(path) }, Headers.build {
                            append(HttpHeaders.ContentType, "video/mp4")
                            append(HttpHeaders.ContentDisposition, "filename=\"video.mp4\"")
                        })
                        append("thumbnail", video.thumbnail, Headers.build {
                            append(HttpHeaders.ContentType, "image/jpeg")
                            append(HttpHeaders.ContentDisposition, "filename=\"thumbnail.jpg\"")
                        })
                    },
                ),
            )
            onUpload { sent, total -> if (total != null && total > 0) onProgress(sent.toFloat() / total) }
        }
    }

    override suspend fun delete(id: String) = authorized<Unit> {
        client.call { method = HttpMethod.Delete; url("me/videos/$id"); bearerAuth(it) }
    }

    override suspend fun link(videoId: String) = authorized<VideoLinkTarget> {
        client.call { method = HttpMethod.Get; url("videos/$videoId/link"); bearerAuth(it) }
    }

    override suspend fun review(videoId: String, reviewId: String, text: String) = authorized<Video> {
        client.call { method = HttpMethod.Post; url("coach/videos/$videoId/review"); bearerAuth(it); setBody(ReviewInput(reviewId, text)) }
    }

    override fun absolute(path: String) = if (path.startsWith("http")) path else baseUrl.trimEnd('/') + path

    override suspend fun thumbnail(url: String): ByteArray? = runCatching {
        val response = client.http.get(absolute(url))
        if (response.status.isSuccess()) response.readRawBytes() else null
    }.getOrNull()

    private suspend fun <T> authorized(block: suspend (String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.session.value?.token ?: return ApiResult.Failure(401, "UNAUTHENTICATED")
        return block(token).also { if (it is ApiResult.Failure && it.status == 401) sessions.clear() }
    }

    private companion object {
        const val UPLOAD_TIMEOUT_MS = 10 * 60 * 1000L
    }
}

/** Streams a file in chunks, so a 60 MB video is never held in memory. */
@OptIn(kotlinx.coroutines.DelicateCoroutinesApi::class)
private fun fileChannel(path: Path): ByteReadChannel = GlobalScope.writer {
    SystemFileSystem.source(path).buffered().use { source ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = source.readAtMostTo(buffer)
            if (read <= 0) break
            channel.writeFully(buffer, 0, read)
        }
    }
}.channel
