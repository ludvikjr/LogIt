package com.logit.app.video

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.Clock
import androidx.media3.container.Mp4OrientationData
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import androidx.media3.effect.Presentation
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultAssetLoaderFactory
import androidx.media3.transformer.DefaultDecoderFactory
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.InAppMp4Muxer
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** The photo picker (videos only) and the camera limited to 3 minutes (010 research R2). */
@Composable
actual fun rememberVideoPicker(onPicked: (PickedVideo?) -> Unit): VideoPicker {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val deliver by rememberUpdatedState(onPicked)
    fun picked(uri: Uri?) {
        if (uri == null) return deliver(null)
        scope.launch {
            val seconds = withContext(Dispatchers.IO) { durationSeconds(context, uri) }
            deliver(seconds?.let { PickedVideo(uri.toString(), it) })
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked(it) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { picked(it.data?.data) }
    return remember(gallery, camera) {
        object : VideoPicker {
            override fun pickFromGallery() = gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            override fun record() = camera.launch(
                Intent(MediaStore.ACTION_VIDEO_CAPTURE).putExtra(MediaStore.EXTRA_DURATION_LIMIT, VideoRules.MAX_SECONDS),
            )
        }
    }
}

private fun durationSeconds(context: Context, uri: Uri): Int? = runCatching {
    MediaMetadataRetriever().use { r ->
        r.setDataSource(context, uri)
        val ms = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: return null
        ((ms + 999) / 1000).toInt().coerceAtLeast(1)
    }
}.getOrNull()

/**
 * Media3 Transformer to H.264/AAC MP4 with the short side at 720 px and about 2.5 Mbit/s, and a JPEG
 * thumbnail of the first frame (010 research R2). The result is kept in the app cache until upload.
 * The muxer keeps only the orientation of the input's metadata, so the recording's location never
 * leaves the device (FR-024).
 */
class AndroidVideoReducer(private val context: Context) : VideoReducer {
    override suspend fun reduce(source: String): LocalVideo {
        val uri = Uri.parse(source)
        val dir = File(context.cacheDir, "videos").apply { mkdirs() }
        val output = File(dir, "${UUID.randomUUID()}.mp4")
        // Some hardware decoders (e.g. of emulators) fail during the export; the second attempt prefers software ones.
        withContext(Dispatchers.Main) {
            runCatching { export(uri, output, preferSoftware = false) }.getOrElse { export(uri, output, preferSoftware = true) }
        }
        return withContext(Dispatchers.IO) {
            MediaMetadataRetriever().use { r ->
                r.setDataSource(output.absolutePath)
                val ms = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1000
                val frame = r.getFrameAtTime(0) ?: error("No frame")
                LocalVideo(output.absolutePath, jpeg(frame), ((ms + 999) / 1000).toInt().coerceAtLeast(1))
            }
        }
    }

    private suspend fun export(uri: Uri, output: File, preferSoftware: Boolean) = suspendCancellableCoroutine { cont ->
        val encoder = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(BITRATE).build())
            .build()
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(encoder)
            // Transformer passes the input's metadata (location, mdta keys, dates, XMP) to the muxer.
            .setMuxerFactory(InAppMp4Muxer.Factory { entries -> entries.retainAll { it is Mp4OrientationData } })
            .apply { if (preferSoftware) setAssetLoaderFactory(DefaultAssetLoaderFactory(context, softwareFirstDecoders(), Clock.DEFAULT, null)) }
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) = cont.resume(Unit)
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    output.delete()
                    cont.resumeWithException(exportException)
                }
            })
            .build()
        val item = EditedMediaItem.Builder(MediaItem.fromUri(uri))
            .setEffects(Effects(emptyList(), listOf(Presentation.createForShortSide(SHORT_SIDE))))
            .build()
        transformer.start(item, output.absolutePath)
        cont.invokeOnCancellation { transformer.cancel(); output.delete() }
    }

    private fun softwareFirstDecoders() = DefaultDecoderFactory.Builder(context)
        .setEnableDecoderFallback(true)
        .setMediaCodecSelector { mimeType, secure, tunneling ->
            MediaCodecUtil.getDecoderInfos(mimeType, secure, tunneling).sortedBy { !it.softwareOnly }
        }
        .build()

    private fun jpeg(frame: Bitmap): ByteArray {
        val scale = THUMB_WIDTH.toFloat() / frame.width
        val small = Bitmap.createScaledBitmap(frame, THUMB_WIDTH, (frame.height * scale).toInt().coerceAtLeast(1), true)
        return ByteArrayOutputStream().use { out -> small.compress(Bitmap.CompressFormat.JPEG, 75, out); out.toByteArray() }
    }

    private companion object {
        const val SHORT_SIDE = 720
        const val BITRATE = 2_500_000
        const val THUMB_WIDTH = 320
    }
}

private fun exoPlayer(context: Context, url: String, softwareFirst: Boolean): ExoPlayer {
    val renderers = DefaultRenderersFactory(context).setEnableDecoderFallback(true).apply {
        if (softwareFirst) {
            setMediaCodecSelector { mimeType, secure, tunneling ->
                MediaCodecUtil.getDecoderInfos(mimeType, secure, tunneling).sortedBy { !it.softwareOnly }
            }
        }
    }
    return ExoPlayer.Builder(context, renderers).build().apply { setMediaItem(MediaItem.fromUri(url)); prepare() }
}

private class ExoPlayerState(private val context: Context, private val url: String) : VideoPlayerState {
    var player by mutableStateOf(exoPlayer(context, url, softwareFirst = false))
    private var softwareFirst = false
    override var playing by mutableStateOf(false)
    override var positionMs by mutableLongStateOf(0L)
    override var durationMs by mutableLongStateOf(0L)

    /** Some hardware decoders (e.g. of emulators) fail while playing; the player is rebuilt preferring software ones. */
    val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
        override fun onPlayerError(error: PlaybackException) {
            if (softwareFirst) return
            softwareFirst = true
            val position = player.currentPosition
            player.removeListener(this)
            player.release()
            player = exoPlayer(context, url, softwareFirst = true).also { it.addListener(this); it.seekTo(position); it.play() }
        }
    }

    override fun toggle() {
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        if (player.isPlaying) player.pause() else player.play()
    }

    override fun seekTo(positionMs: Long) = player.seekTo(positionMs)
}

@Composable
actual fun rememberVideoPlayerState(url: String): VideoPlayerState {
    val context = LocalContext.current
    val state = remember(url) { ExoPlayerState(context, url) }
    DisposableEffect(state) {
        state.player.addListener(state.listener)
        onDispose { state.player.removeListener(state.listener); state.player.release() }
    }
    LaunchedEffect(state) {
        while (true) {
            state.positionMs = state.player.currentPosition
            state.durationMs = state.player.duration.coerceAtLeast(0)
            delay(200)
        }
    }
    return state
}

@Composable
actual fun VideoSurface(state: VideoPlayerState, modifier: Modifier) {
    val exo = state as ExoPlayerState
    AndroidView(
        factory = { PlayerView(it).apply { useController = false; player = exo.player } },
        update = { view -> if (view.player !== exo.player) view.player = exo.player },
        modifier = modifier,
    )
}
