package com.logit.app.feedback

import com.logit.app.designsystem.components.LoadingIndicator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.block.BlockTexts
import com.logit.app.designsystem.components.Avatar
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.InfoNote
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.SectionHeader
import com.logit.app.designsystem.components.SegmentedControl
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.TextArea
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.log.CheckInCard
import com.logit.app.log.WorkoutSummaryRules
import com.logit.app.log.rpeBand
import com.logit.app.log.toPrescription
import com.logit.app.plan.LoadError
import com.logit.app.progress.ProgressTarget
import com.logit.app.resources.Res
import com.logit.app.resources.ic_alert_14
import com.logit.app.resources.ic_alert_18
import com.logit.app.resources.ic_check_14
import com.logit.app.resources.ic_check_20
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_clock_14
import com.logit.app.resources.ic_flame_14
import com.logit.app.resources.ic_message_15
import com.logit.app.resources.ic_message_16
import com.logit.app.resources.ic_rotate_16
import com.logit.app.resources.ic_send_14
import com.logit.app.resources.ic_send_18
import com.logit.app.resources.ic_swap_14
import com.logit.app.resources.ic_trash_14
import com.logit.app.resources.ic_video_15
import com.logit.app.resources.ic_weight_14
import com.logit.app.resources.ic_x_14
import com.logit.app.video.ListedVideoRow
import com.logit.app.video.VideoApi
import com.logit.app.video.VideoRules
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Texts of the feedback screens (Figma 195:12147, 261:13761, 361:*; 007 spec UI Reference). */
object FeedbackTexts {
    const val LOAD_FAILED = "Can't load the workouts to review. Check your connection and try again."
    const val REVIEW_FAILED = "Can't load the review. Check your connection and try again."
    const val FEEDBACK_LOAD_FAILED = "Can't load the feedback. Check your connection and try again."
    const val COMMENT_FAILED = "Can't send the comment. Check your connection and try again."
    const val FEEDBACK_FAILED = "Can't send the feedback. Check your connection and try again."
    const val ALREADY_REVIEWED = "This workout has already been reviewed."
    const val UNSENT_FIRST = "Send or delete the unsent comment before you send the feedback."
    const val REQUEST_FIRST = "Answer the change request before you send the feedback."
    const val WAITING_NOTE = "A workout shows up here when the client leaves a comment, uploads a video or asks to change an exercise. Plain finished workouts don't."
    const val REVIEWED_NOTE = "Reviewed workouts stay here for 30 days. Older feedback is in each client's past blocks."

    fun weekday(date: kotlinx.datetime.LocalDate) = date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
}

// ---------------------------------------------------------------------------------------------
// Coach – Feedback inbox (Figma 195:12147, 198:12206, 361:14774; FR-002 – FR-005)

@Composable
fun FeedbackInboxScreen(viewModel: FeedbackInboxViewModel, onBack: () -> Unit, onOpenReview: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val now = Clock.System.now()
    LogItScreen(spacing = 16.dp) {
        LogItTopBar("To review", onBack)
        val waiting = state.waiting
        val reviewed = state.reviewed
        SegmentedControl(
            listOf(if (waiting.isNullOrEmpty()) "Waiting" else "Waiting · ${waiting.size}", if (reviewed.isNullOrEmpty()) "Reviewed" else "Reviewed · ${reviewed.size}"),
            state.tab,
            viewModel::select,
        )
        if (waiting == null || reviewed == null) {
            if (state.failed) LoadError(FeedbackTexts.LOAD_FAILED, viewModel::refresh) else LoadingIndicator()
            return@LogItScreen
        }
        if (state.tab == 0) {
            if (waiting.isEmpty()) {
                EmptyInbox()
            } else {
                waiting.forEach { ReviewRowCard(it, now, reviewed = false) { onOpenReview(it.logId) } }
                InfoNote(FeedbackTexts.WAITING_NOTE, icon = Res.drawable.ic_alert_18)
            }
        } else {
            reviewed.forEach { ReviewRowCard(it, now, reviewed = true) { onOpenReview(it.logId) } }
            InfoNote(FeedbackTexts.REVIEWED_NOTE, icon = Res.drawable.ic_alert_18)
        }
    }
}

/** Figma 361:14774. */
@Composable
private fun EmptyInbox() {
    val colors = LogItTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(top = 72.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconTile(Res.drawable.ic_check_20, colors.accentPrimary, colors.accentPrimarySoft, 44.dp, 20.dp, 14.dp)
        Box(Modifier.size(4.dp))
        LogItText("Nothing to review", LogItTheme.typography.title1, colors.textPrimary, textAlign = TextAlign.Center)
        LogItText(
            "Workouts show up here when a client comments on an exercise or asks to change one.",
            LogItTheme.typography.caption, colors.textSecondary, Modifier.padding(horizontal = 40.dp), TextAlign.Center,
        )
    }
}

/** A row card of the inbox (Figma 195:12175, 198:12207). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewRowCard(item: ReviewListItem, now: kotlin.time.Instant, reviewed: Boolean, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 16.dp, modifier = Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(item.clientFirstName.take(1), colors.accentPrimary, colors.textOnAccent)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LogItText(item.clientName, LogItTheme.typography.bodyStrong, colors.textPrimary)
                    LogItText(
                        "${item.workoutName} · ${ReviewRules.day(item.savedAt, now).replaceFirstChar { it.uppercase() }}, ${ReviewRules.time(item.savedAt)}",
                        LogItTheme.typography.caption, colors.textSecondary,
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (reviewed) {
                    item.reviewedAt?.let { StatusChip("Reviewed ${ReviewRules.day(it, now)}", colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_check_14) }
                } else {
                    StatusChip("Waiting ${ReviewRules.waiting(item.savedAt, now)}", colors.statusWarningSoft, colors.statusWarning, Res.drawable.ic_clock_14)
                    if (item.videoCount > 0) StatusChip(ReviewRules.videos(item.videoCount), colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_video_15)
                    if (item.commentCount > 0) StatusChip(ReviewRules.comments(item.commentCount), colors.accentSecondarySoft, colors.accentSecondary, Res.drawable.ic_message_15)
                    item.firstCommentRpe?.let { RpeChip(it) }
                }
            }
            if (!reviewed) item.firstComment?.let {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.bgInset).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    LogItText(quoted(it), LogItTheme.typography.caption, colors.textPrimary)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Coach – home card (Figma 148:10660; FR-027, FR-028)

/**
 * The review card of the coach's home below "Needs attention" (Figma 148:10660, 376:17090; FR-027,
 * FR-028): the avatars of the clients waiting longest, the number of workouts and comments and the
 * oldest day; it opens the overview, which sorts the workouts. With nothing waiting it shows 0.
 */
@Composable
fun ReviewCard(viewModel: ReviewCardViewModel, onOpenInbox: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val waiting = state.value ?: return
    val colors = LogItTheme.colors
    val now = Clock.System.now()
    val avatarColors = listOf(colors.accentPrimary, colors.accentSecondary, colors.accentTertiary)
    LogItCard(verticalPadding = 16.dp, modifier = Modifier.clickable(role = Role.Button, onClick = onOpenInbox)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (waiting.isEmpty()) {
                IconTile(Res.drawable.ic_check_20, colors.accentPrimary, colors.accentPrimarySoft, 32.dp, 18.dp, 10.dp)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                    waiting.distinctBy { it.clientId }.take(3).forEachIndexed { i, item ->
                        Box(Modifier.size(32.dp).clip(CircleShape).background(colors.bgSurface).padding(2.dp)) {
                            Avatar(item.clientFirstName.take(1), avatarColors[i], colors.textOnAccent, size = 28.dp, textStyle = LogItTheme.typography.captionStrong)
                        }
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(ReviewRules.workoutsToReview(waiting.size), LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText(ReviewRules.cardCaption(waiting, now), LogItTheme.typography.caption, colors.textSecondary)
            }
            LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Coach – Workout review (Figma 261:13761, 361:15139, 361:15409, 361:15683, 361:15951, 361:16128)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutReviewScreen(
    viewModel: WorkoutReviewViewModel,
    coachInitial: String,
    onBack: () -> Unit,
    onProgress: (ProgressTarget) -> Unit = {},
    videoApi: VideoApi? = null,
    onReviewVideo: (String) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    val review = state.review
    val footer: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? =
        if (review == null || review.reviewed) null else ({
            if (state.unsent.isNotEmpty()) FieldMessage(FeedbackTexts.UNSENT_FIRST, isError = true)
            else if (state.pendingRequest) FieldMessage(FeedbackTexts.REQUEST_FIRST, isError = true)
            else if (state.feedbackFailed) FieldMessage(FeedbackTexts.FEEDBACK_FAILED, isError = true)
            LogItButton("Send feedback", viewModel::sendFeedback, enabled = state.canSendFeedback, loading = state.sendingFeedback, icon = Res.drawable.ic_send_18)
            LogItText(
                "${review.clientFirstName} gets a notification with your feedback.", LogItTheme.typography.caption, colors.textTertiary,
                Modifier.fillMaxWidth(), TextAlign.Center,
            )
        })
    LogItScreen(spacing = 18.dp, footer = footer) {
        LogItTopBar("Workout review", onBack)
        if (review == null) {
            if (state.loadFailed) LoadError(FeedbackTexts.REVIEW_FAILED, viewModel::refresh) else LoadingIndicator()
            return@LogItScreen
        }
        if (state.alreadyReviewed) InfoNote(FeedbackTexts.ALREADY_REVIEWED, icon = Res.drawable.ic_alert_18)
        val log = review.log
        val summary = WorkoutSummaryRules.summary(log)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(review.clientFirstName.take(1), colors.accentPrimary, colors.textOnAccent)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(log.workoutName, LogItTheme.typography.title1, colors.textPrimary)
                LogItText(
                    "${review.clientFirstName} · ${FeedbackTexts.weekday(log.date)}, ${BlockTexts.shortDate(log.date)} · Week ${log.week.number}",
                    LogItTheme.typography.caption, colors.textSecondary,
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusChip("${log.durationSeconds / 60} min", colors.bgSurface, colors.textSecondary, Res.drawable.ic_clock_14)
            StatusChip("${summary.setsDone} of ${summary.setsPlanned} sets", colors.bgSurface, colors.textSecondary, Res.drawable.ic_check_14)
            StatusChip(summary.volume, colors.bgSurface, colors.textSecondary, Res.drawable.ic_weight_14)
            val swaps = log.exercises.count { it.swapped }
            if (swaps > 0) StatusChip(if (swaps == 1) "1 swap" else "$swaps swaps", colors.bgSurface, colors.textSecondary, Res.drawable.ic_swap_14)
        }
        if (!log.checkIn.isEmpty) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Before the workout")
                CheckInCard(log.checkIn)
            }
        }
        val (awaiting, others) = ReviewRules.exercises(review)
        val open = { e: ReviewExercise -> onProgress(progressTarget(e, log.clientId)) }
        if (awaiting.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val title = if (review.reviewed) "Comments on exercises · ${awaiting.size}" else "Waiting for your feedback · ${awaiting.size}"
                LogItText(title.uppercase(), LogItTheme.typography.overline, if (review.reviewed) colors.textSecondary else colors.accentSecondary, Modifier.padding(horizontal = 4.dp))
                awaiting.forEach { AwaitingExercise(it, review, state, viewModel, coachInitial, videoApi, onReviewVideo) { open(it) } }
            }
        }
        if (others.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Other exercises")
                LogItCard {
                    others.forEachIndexed { i, e ->
                        if (i > 0) LogItDivider()
                        OtherExerciseRow(e) { open(e) }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Overall feedback")
            val feedback = review.feedback
            if (feedback != null) {
                LogItCard(verticalPadding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LogItText(feedback.text, LogItTheme.typography.body, colors.textPrimary)
                        LogItText("Sent · ${FeedbackTexts.weekday(feedback.sentAt.toLocalDateTime(TimeZone.currentSystemDefault()).date)}, ${BlockTexts.shortDate(feedback.sentAt.toLocalDateTime(TimeZone.currentSystemDefault()).date)}, ${ReviewRules.time(feedback.sentAt)}", LogItTheme.typography.caption, colors.textSecondary)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextArea(state.feedbackText, viewModel::setFeedback, "How did the workout go overall?", "Overall feedback", maxLength = ReviewRules.TEXT_MAX)
                }
            }
        }
    }
}

/** An exercise awaiting feedback with its comments, change request and the reply (FR-008, FR-011 – FR-014, FR-030). */
@Composable
private fun AwaitingExercise(
    e: ReviewExercise,
    review: WorkoutReview,
    state: ReviewState,
    viewModel: WorkoutReviewViewModel,
    coachInitial: String,
    videoApi: VideoApi?,
    onReviewVideo: (String) -> Unit,
    onOpen: () -> Unit,
) {
    val colors = LogItTheme.colors
    val f = e.feedback ?: return
    ReviewExerciseCard(e.label, e.exercise.exerciseName, prescription(e), f.actualRpe, onOpen) {
        f.clientComment?.takeIf { it.isNotBlank() }?.let { CommentBubble(review.clientFirstName.take(1), quoted(it), coach = false) }
        f.changeRequest?.let { ChangeRequestCard(it.proposedExerciseName, it.reason, it.answered) }
        // 010 FR-011: each video with its upload day; a reviewed one shows the sent comment.
        if (videoApi != null) f.videos.forEach { v ->
            val caption = v.review?.let { "Reviewed" } ?: "${VideoRules.duration(v.durationSeconds)} · uploaded ${v.uploadedAt?.let { ReviewRules.day(it, viewModel.time()) }.orEmpty()}"
            ListedVideoRow(v, VideoRules.label(v.setNumber), caption, videoApi) { onReviewVideo(v.id) }
            v.review?.let { CommentBubble(coachInitial, it.text, coach = true, meta = "Sent · ${ReviewRules.time(it.sentAt)}") }
        }
        val firstUnreviewed = f.videos.firstOrNull { it.available && it.review == null }
        val sent = f.coachComment
        val unsent = state.unsent[e.exercise.id]
        when {
            sent != null -> CommentBubble(coachInitial, sent.text, coach = true, meta = "Sent · ${ReviewRules.day(sent.sentAt, viewModel.time()).replaceFirstChar { it.uppercase() }}, ${ReviewRules.time(sent.sentAt)}")
            unsent != null -> {
                CommentBubble(coachInitial, unsent.text, coach = true, meta = "Not sent", unsent = true)
                FieldMessage(FeedbackTexts.COMMENT_FAILED, isError = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillAction("Retry", Res.drawable.ic_rotate_16, { viewModel.retry(e.exercise.id) }, Modifier.weight(1f), primary = true)
                    PillAction("Delete", Res.drawable.ic_trash_14, { viewModel.delete(e.exercise.id) }, Modifier.weight(1f))
                }
            }
            state.sendingComment == e.exercise.id -> LogItText("Sending…", LogItTheme.typography.caption, colors.textSecondary)
            !ReviewRules.canReply(review, e.exercise.id) -> Unit
            state.replyTo == e.exercise.id -> {
                TextArea(state.replyText, viewModel::setReply, "Write a comment", "Comment for ${review.clientFirstName}", maxLength = ReviewRules.TEXT_MAX)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillAction("Cancel", Res.drawable.ic_x_14, viewModel::cancelReply, Modifier.weight(1f))
                    PillAction("Send", Res.drawable.ic_send_14, viewModel::sendReply, Modifier.weight(1f), primary = true, enabled = state.replyText.isNotBlank())
                }
            }
            firstUnreviewed != null && !review.reviewed -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillAction("Review video", Res.drawable.ic_video_15, { onReviewVideo(firstUnreviewed.id) }, Modifier.weight(1f), primary = true)
                PillAction("Reply", Res.drawable.ic_message_16, { viewModel.openReply(e.exercise.id) }, Modifier.weight(1f))
            }
            else -> PillAction("Reply", Res.drawable.ic_message_16, { viewModel.openReply(e.exercise.id) }, Modifier.fillMaxWidth())
        }
    }
}

/** The progress of the performed exercise; a swapped exercise has no goal of the plan (008 FR-008, FR-009). */
private fun progressTarget(e: ReviewExercise, clientId: String) = ProgressTarget(
    e.exercise.exerciseId,
    e.label,
    BlockTexts.summary(e.exercise.prescription.toPrescription()),
    e.exercise.plannedExerciseId.takeUnless { e.exercise.swapped },
    clientId,
)

private fun prescription(e: ReviewExercise): String {
    val p = e.exercise.prescription
    val base = WorkoutSummaryRules.prescription(e.exercise)
    val rpe = p.rpe?.let { "RPE ${BlockTexts.range(it.min, it.max)}" }
    val swapped = e.exercise.originalExerciseName.takeIf { e.exercise.swapped }?.let { "swapped from $it" }
    val top = if (e.notPerformed) "Not performed" else e.topSet.takeUnless { it == "Done" }
    return listOfNotNull(swapped, base, top, rpe).joinToString(" · ")
}

/**
 * A row of the other exercises (Figma 261:13940): label, name, prescription and the top set (FR-009);
 * it opens the progress of the exercise (008 FR-008).
 */
@Composable
private fun OtherExerciseRow(e: ReviewExercise, onOpen: () -> Unit) {
    val colors = LogItTheme.colors
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(colors.accentPrimarySoft), contentAlignment = Alignment.Center) {
            LogItText(e.label, LogItTheme.typography.micro, colors.accentPrimary)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(e.exercise.exerciseName, LogItTheme.typography.bodyStrong, colors.textPrimary)
            val swapped = e.exercise.originalExerciseName.takeIf { e.exercise.swapped }?.let { "swapped from $it" }
            LogItText(listOfNotNull(swapped, WorkoutSummaryRules.prescription(e.exercise)).joinToString(" · "), LogItTheme.typography.caption, colors.textSecondary)
        }
        val value = if (e.notPerformed) "Not performed" else e.topSet
        LogItText(value, LogItTheme.typography.bodyStrong, if (e.notPerformed || value == "Done") colors.textSecondary else colors.textPrimary)
        LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Client – Coach feedback (Figma 195:12278, 361:16411; FR-023 – FR-025, FR-032)

@Composable
fun CoachFeedbackScreen(
    viewModel: CoachFeedbackViewModel,
    clientInitial: String,
    onBack: () -> Unit,
    videoApi: VideoApi? = null,
    onWatch: (String, String) -> Unit = { _, _ -> },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.markSeen()
    }
    val colors = LogItTheme.colors
    LogItScreen(spacing = 16.dp) {
        LogItTopBar("Feedback", onBack)
        val data = state.value
        if (data == null) {
            if (state.failed) LoadError(FeedbackTexts.FEEDBACK_LOAD_FAILED, viewModel::refresh) else LoadingIndicator()
            return@LogItScreen
        }
        val zone = TimeZone.currentSystemDefault()
        data.feedback?.let { f ->
            val sent = f.sentAt.toLocalDateTime(zone).date
            CoachMessageCard(data.coachFirstName, "${data.workoutName} · ${FeedbackTexts.weekday(sent)}, ${BlockTexts.shortDate(sent)}, ${ReviewRules.time(f.sentAt)}", f.text)
        } ?: LogItText("${data.workoutName} · ${FeedbackTexts.weekday(data.date)}, ${BlockTexts.shortDate(data.date)}", LogItTheme.typography.caption, colors.textSecondary)
        if (data.exercises.isNotEmpty()) {
            SectionHeader("On your exercises")
            data.exercises.forEach { e ->
                val reviews = e.videos.count { it.review != null } + (if (e.coachComment != null) 1 else 0)
                val subtitle = listOfNotNull(
                    e.videos.firstOrNull()?.let { VideoRules.label(it.setNumber) },
                    e.actualRpe?.let { "RPE $it · ${rpeBand(it)}" }.takeIf { e.videos.isEmpty() },
                    reviews.takeIf { it > 0 }?.let { "$it ${if (it == 1) "comment" else "comments"} from ${data.coachFirstName}" },
                ).joinToString(" · ")
                ReviewExerciseCard(e.label, e.exerciseName, subtitle, null) {
                    e.clientComment?.takeIf { it.isNotBlank() }?.let { CommentBubble(clientInitial, quoted(it), coach = false) }
                    e.changeRequest?.let {
                        ChangeRequestCard(it.proposedExerciseName, it.reason, it.answered, subtitle = if (it.answered) "Answered by ${data.coachFirstName}" else null)
                    }
                    // 010 FR-015: each video with the coach's review.
                    if (videoApi != null) e.videos.forEach { v ->
                        ListedVideoRow(v, "Watch video", VideoRules.duration(v.durationSeconds), videoApi) {
                            v.streamUrl?.let { onWatch(videoApi.absolute(it), VideoRules.label(v.setNumber)) }
                        }
                        v.review?.let { CommentBubble(data.coachFirstName.take(1), it.text, coach = true) }
                    }
                    e.coachComment?.let { CommentBubble(data.coachFirstName.take(1), it.text, coach = true) }
                }
            }
        }
    }
}

/** The entry to the coach feedback in the workout summary (Figma 361:16649, 366:15180; FR-024). */
@Composable
fun SummaryFeedbackCard(summary: com.logit.app.log.FeedbackSummary, date: kotlinx.datetime.LocalDate, onOpen: () -> Unit) {
    val verb = if (summary.reviewed) "reviewed" else "commented on"
    FeedbackEntryCard(
        "${summary.coachFirstName} $verb your workout",
        "${FeedbackTexts.weekday(date)}, ${BlockTexts.shortDate(date)} · ${ReviewRules.comments(summary.commentCount)}",
        onOpen,
    )
}
