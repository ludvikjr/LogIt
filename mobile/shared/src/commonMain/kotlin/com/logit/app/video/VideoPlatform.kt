package com.logit.app.video

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** A video picked from the gallery or recorded, before it is reduced (010 research R2). */
data class PickedVideo(val source: String, val durationSeconds: Int)

/** Reduces a picked video to 720p MP4 with a JPEG thumbnail (research R2); platform-specific. */
interface VideoReducer {
    suspend fun reduce(source: String): LocalVideo
}

/** Used where no platform reducer is set (tests, previews). */
object UnsupportedVideoReducer : VideoReducer {
    override suspend fun reduce(source: String): LocalVideo = error("Videos are not supported here")
}

/** Opens the gallery or the camera (at most [VideoRules.MAX_SECONDS]); `null` when the user cancels. */
interface VideoPicker {
    fun pickFromGallery()
    fun record()
}

@Composable
expect fun rememberVideoPicker(onPicked: (PickedVideo?) -> Unit): VideoPicker

/** The state of the platform player (Media3 ExoPlayer, AVPlayer; research R5) for the Figma controls. */
interface VideoPlayerState {
    val playing: Boolean
    val positionMs: Long
    val durationMs: Long
    fun toggle()
    fun seekTo(positionMs: Long)
}

@Composable
expect fun rememberVideoPlayerState(url: String): VideoPlayerState

/** The picture of the player, without controls; the controls are drawn by `VideoPlayer`. */
@Composable
expect fun VideoSurface(state: VideoPlayerState, modifier: Modifier = Modifier)
