package com.logit.app.video

import com.logit.app.designsystem.components.LoadingIndicator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.logit.app.core.network.ApiResult
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.TextArea
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.feedback.CommentBubble
import com.logit.app.feedback.FeedbackApi
import com.logit.app.feedback.ReviewRules
import com.logit.app.feedback.WorkoutReview
import com.logit.app.plan.LoadError
import com.logit.app.resources.Res
import com.logit.app.resources.ic_play_28
import com.logit.app.resources.ic_send_18
import com.logit.app.resources.ic_video_18
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

/**
 * The player of Figma 190:12263: the picture of the platform player, the label chip, the round play
 * button, the scrubber with the time and the length, and "Reviewed" once reviewed (395:16161).
 */
@Composable
fun VideoPlayerCard(url: String, label: String, reviewed: Boolean, modifier: Modifier = Modifier) {
    val colors = LogItTheme.colors
    val state = rememberVideoPlayerState(url)
    Box(modifier.fillMaxWidth().height(470.dp).clip(RoundedCornerShape(28.dp)).background(colors.bgHero)) {
        VideoSurface(state, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(colors.bgHero.copy(alpha = 0.55f))
                        .border(1.dp, colors.textOnHero.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                        .padding(start = 12.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LogItIcon(Res.drawable.ic_video_18, colors.textOnHero, Modifier.size(18.dp))
                    LogItText(label, LogItTheme.typography.bodyStrong, colors.textOnHero)
                }
                if (reviewed) StatusChip("Reviewed", colors.accentSecondary, colors.textOnSecondary)
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(68.dp).clip(CircleShape).background(colors.bgSurface).clickable(role = Role.Button) { state.toggle() }
                        .semantics { contentDescription = if (state.playing) "Pause" else "Play" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.playing) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(2) { Box(Modifier.width(6.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(colors.textPrimary)) }
                        }
                    } else {
                        LogItIcon(Res.drawable.ic_play_28, colors.textPrimary, Modifier.size(28.dp))
                    }
                }
            }
            Scrubber(state)
        }
    }
}

@Composable
private fun Scrubber(state: VideoPlayerState) {
    val colors = LogItTheme.colors
    val fraction = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(14.dp).pointerInput(state.durationMs) {
                detectTapGestures { offset -> state.seekTo((offset.x / size.width * state.durationMs).toLong()) }
            },
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).align(Alignment.CenterStart).clip(RoundedCornerShape(2.dp)).background(colors.textOnHero.copy(alpha = 0.25f)))
            Box(Modifier.fillMaxWidth(fraction).height(4.dp).align(Alignment.CenterStart).clip(RoundedCornerShape(2.dp)).background(colors.textOnHero))
            Box(Modifier.offset(x = (maxWidth - 14.dp) * fraction).size(14.dp).clip(CircleShape).background(colors.textOnHero))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            LogItText(VideoRules.duration((state.positionMs / 1000).toInt()), LogItTheme.typography.captionStrong, colors.textOnHero)
            LogItText(VideoRules.duration((state.durationMs / 1000).toInt()), LogItTheme.typography.caption, colors.textOnHeroMuted)
        }
    }
}

/** Plays a video full width with its label (the client's own videos and reviewed ones, FR-015). */
@Composable
fun WatchVideoScreen(url: String, label: String, onClose: () -> Unit) {
    LogItScreen(spacing = 16.dp) {
        LogItTopBar(label, onClose)
        VideoPlayerCard(url, label, reviewed = false)
    }
}

data class VideoReviewState(
    val review: WorkoutReview? = null,
    val failed: Boolean = false,
    val text: String = "",
    val sending: Boolean = false,
    val sendFailed: Boolean = false,
    /** The review id is kept across retries, so a repeated send is idempotent (research R6). */
    val reviewId: String = Uuid.random().toString(),
)

/** The coach's review of one video (UC05 5–6; 010 FR-012 – FR-014). */
class VideoReviewViewModel(
    private val feedback: FeedbackApi,
    private val videos: VideoApi,
    private val logId: String,
    val videoId: String,
) : ViewModel() {
    private val _state = MutableStateFlow(VideoReviewState())
    val state: StateFlow<VideoReviewState> = _state.asStateFlow()

    fun refresh() {
        _state.update { it.copy(failed = false) }
        viewModelScope.launch {
            when (val r = feedback.review(logId)) {
                is ApiResult.Success -> _state.update { it.copy(review = r.value) }
                else -> _state.update { it.copy(failed = true) }
            }
        }
    }

    fun setText(text: String) = _state.update { it.copy(text = text.take(ReviewRules.TEXT_MAX), sendFailed = false) }

    fun send() {
        val s = _state.value
        if (s.sending || s.text.isBlank()) return
        _state.update { it.copy(sending = true, sendFailed = false) }
        viewModelScope.launch {
            when (videos.review(videoId, s.reviewId, s.text.trim())) {
                is ApiResult.Success -> { _state.update { it.copy(sending = false, text = "") }; refresh() }
                else -> _state.update { it.copy(sending = false, sendFailed = true) }
            }
        }
    }
}

/**
 * Coach – Video feedback (Figma 190:12239, 395:16161): the player, the client's comment, the review
 * field and "Send review"; after sending, "Reviewed" and the sent comment.
 */
@Composable
fun VideoReviewScreen(viewModel: VideoReviewViewModel, api: VideoApi, coachInitial: String, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    val review = state.review
    val exercise = review?.log?.exercises?.firstOrNull { e -> e.videos.any { it.id == viewModel.videoId } }
    val video = exercise?.videos?.firstOrNull { it.id == viewModel.videoId }
    val sent = video?.review
    val footer: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? =
        if (review == null || video == null || sent != null) null else ({
            TextArea(state.text, viewModel::setText, "What should ${review.clientFirstName} change?", "Review", maxLength = ReviewRules.TEXT_MAX)
            if (state.sendFailed) FieldMessage("Your review wasn't sent. Check your connection and try again.", isError = true)
            LogItButton("Send review", viewModel::send, enabled = state.text.isNotBlank(), loading = state.sending, icon = Res.drawable.ic_send_18)
            LogItText(
                "${review.clientFirstName} gets your comment and the video is marked as reviewed.",
                LogItTheme.typography.caption, colors.textTertiary, Modifier.fillMaxWidth(), androidx.compose.ui.text.style.TextAlign.Center,
            )
        })
    LogItScreen(spacing = 16.dp, footer = footer) {
        LogItTopBar(exercise?.exerciseName.orEmpty(), onBack)
        if (review == null || exercise == null || video == null) {
            if (state.failed) LoadError("Can't load the video. Check your connection and try again.", viewModel::refresh) else LoadingIndicator()
            return@LogItScreen
        }
        val set = exercise.sets.firstOrNull { it.number == video.setNumber }
        val label = VideoRules.playerLabel(video.setNumber, set?.amount, set?.weightKg)
        video.streamUrl?.let { VideoPlayerCard(api.absolute(it), label, reviewed = sent != null) } ?: UnavailableVideo()
        exercise.feedbackComment?.takeIf { it.isNotBlank() }?.let { CommentBubble(review.clientFirstName.take(1), "“$it”", coach = false) }
        sent?.let { CommentBubble(coachInitial, it.text, coach = true, meta = "Sent · ${ReviewRules.time(it.sentAt)}") }
    }
}
