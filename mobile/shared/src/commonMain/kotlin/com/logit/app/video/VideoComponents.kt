package com.logit.app.video

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_play_12
import com.logit.app.resources.ic_video_18
import com.logit.app.resources.ic_x_13
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Texts of the video parts (010). */
object VideoTexts {
    const val UPLOADED = "uploaded"
    const val FAILED = "Upload failed"
    const val RETRY = "Retry"
    const val NOT_AVAILABLE = "Video no longer available"
    const val KEPT = "Videos are kept for 90 days after the review."
    fun uploading(progress: Float) = "uploading ${(progress * 100).toInt()}%"
}

@OptIn(ExperimentalResourceApi::class)
private fun ByteArray.bitmap(): ImageBitmap? = takeIf { it.isNotEmpty() }?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }

/** A thumbnail with the round play button (Figma 147:10496): local bytes or a signed URL. */
@Composable
fun VideoThumbnail(bytes: ByteArray?, url: String?, api: VideoApi?, size: Dp = 56.dp, dimmed: Boolean = false, onPlay: (() -> Unit)? = null) {
    val colors = LogItTheme.colors
    var image by remember(bytes, url) { mutableStateOf(bytes?.bitmap()) }
    if (image == null && url != null && api != null) {
        LaunchedEffect(url) { image = api.thumbnail(url)?.bitmap() }
    }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(14.dp)).background(colors.bgHero).alpha(if (dimmed) 0.5f else 1f)
            .then(if (onPlay != null) Modifier.clickable(role = Role.Button, onClick = onPlay).semantics { contentDescription = "Play video" } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Box(Modifier.size(26.dp).clip(CircleShape).background(colors.textOnHero), contentAlignment = Alignment.Center) {
            LogItIcon(Res.drawable.ic_play_12, colors.bgHero, Modifier.size(12.dp))
        }
    }
}

/**
 * A video of the feedback sheet (Figma 147:10504, 395:15900): the thumbnail, "Set {n} video", the
 * duration with the status and the progress, "Retry" when it failed, and the remove button.
 */
@Composable
fun VideoRow(
    setNumber: Int,
    durationSeconds: Int,
    upload: UploadState?,
    thumbnailUrl: String? = null,
    api: VideoApi? = null,
    onPlay: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val colors = LogItTheme.colors
    val failed = upload?.status == UploadStatus.FAILED
    Row(Modifier.fillMaxWidth().padding(end = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        VideoThumbnail(upload?.thumbnail, thumbnailUrl, api, dimmed = failed, onPlay = onPlay)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LogItText(VideoRules.label(setNumber), LogItTheme.typography.bodyStrong, colors.textPrimary)
            val duration = VideoRules.duration(durationSeconds)
            when (upload?.status) {
                UploadStatus.FAILED -> LogItText(VideoTexts.FAILED, LogItTheme.typography.caption, colors.statusDanger)
                UploadStatus.PREPARING, UploadStatus.UPLOADING -> {
                    LogItText("$duration · ${VideoTexts.uploading(upload.progress)}", LogItTheme.typography.caption, colors.textSecondary)
                    UploadProgress(upload.progress)
                }
                else -> LogItText("$duration · ${VideoTexts.UPLOADED}", LogItTheme.typography.caption, colors.textSecondary)
            }
        }
        if (failed && onRetry != null) {
            LogItText(
                VideoTexts.RETRY, LogItTheme.typography.captionStrong, colors.accentPrimary,
                Modifier.clip(RoundedCornerShape(999.dp)).background(colors.accentPrimarySoft).clickable(role = Role.Button, onClick = onRetry)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        onRemove?.let {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(colors.bgInset).clickable(role = Role.Button, onClick = it)
                    .semantics { contentDescription = "Remove video" },
                contentAlignment = Alignment.Center,
            ) { LogItIcon(Res.drawable.ic_x_13, colors.textSecondary, Modifier.size(13.dp)) }
        }
    }
}

/** The 4 dp upload progress (Figma 395:15900). */
@Composable
fun UploadProgress(progress: Float) {
    val colors = LogItTheme.colors
    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(colors.bgInset)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(4.dp).clip(RoundedCornerShape(2.dp)).background(colors.accentPrimary))
    }
}

/** "Add video" with the dashed border (Figma 147:10508). */
@Composable
fun AddVideoButton(onClick: () -> Unit) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(colors.accentPrimarySoft)
            .drawBehind {
                val stroke = 1.5.dp.toPx()
                drawRoundRect(
                    colors.accentPrimary.copy(alpha = 0.5f),
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(14.dp.toPx() - stroke / 2),
                    style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .clickable(role = Role.Button, onClick = onClick).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogItIcon(Res.drawable.ic_video_18, colors.accentPrimary, Modifier.size(18.dp))
        LogItText("Add video", LogItTheme.typography.bodyStrong, colors.accentPrimary)
    }
}

/** "Video no longer available" after the retention period (Figma 395:16236). */
@Composable
fun UnavailableVideo() {
    val colors = LogItTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        VideoThumbnail(null, null, null, dimmed = true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(VideoTexts.NOT_AVAILABLE, LogItTheme.typography.bodyStrong, colors.textSecondary)
            LogItText(VideoTexts.KEPT, LogItTheme.typography.caption, colors.textTertiary)
        }
    }
}

/**
 * A video of the summary, the review or the coach feedback (Figma 261:13761, 195:12278, 425:16470):
 * the thumbnail, a title and a caption; the row opens the player. A video still uploading has a
 * dimmed thumbnail and cannot be opened; a deleted video shows "Video no longer available".
 */
@Composable
fun ListedVideoRow(video: Video, title: String, caption: String, api: VideoApi, onOpen: () -> Unit) {
    val state = VideoRules.rowState(video)
    if (state == VideoRowState.UNAVAILABLE) return UnavailableVideo()
    val playable = state == VideoRowState.PLAYABLE
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.bgInset)
            .then(if (playable) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (playable) VideoThumbnail(null, video.thumbnailUrl, api) else VideoThumbnail(null, null, null, dimmed = true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary)
            LogItText(caption, LogItTheme.typography.caption, colors.textSecondary)
        }
    }
}
