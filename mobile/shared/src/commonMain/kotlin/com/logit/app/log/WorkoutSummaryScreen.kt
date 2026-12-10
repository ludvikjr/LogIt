package com.logit.app.log

import com.logit.app.designsystem.components.LoadingIndicator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.block.BlockTexts
import com.logit.app.designsystem.components.ContentSectionTitle
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.SegmentedProgress
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.drawHeroGlow
import com.logit.app.designsystem.theme.LogItEffects.floatShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.plan.LoadError
import com.logit.app.plan.LoadingViewModel
import com.logit.app.plan.PlanTexts
import com.logit.app.resources.Res
import com.logit.app.resources.ic_activity_18
import com.logit.app.resources.ic_calendar_20
import com.logit.app.resources.ic_check_16
import com.logit.app.resources.ic_chevron_right_16
import com.logit.app.resources.ic_dumbbell_16
import com.logit.app.resources.ic_edit_15
import com.logit.app.resources.ic_message_18
import com.logit.app.resources.ic_message_16
import com.logit.app.resources.ic_moon_18
import com.logit.app.resources.ic_send_14
import com.logit.app.resources.ic_sparkle_18
import com.logit.app.resources.ic_sparkle_22
import com.logit.app.resources.ic_timer_16
import com.logit.app.resources.ic_trophy_40
import com.logit.app.resources.ic_weight_16
import com.logit.app.resources.ic_zap_18
import com.logit.app.video.ListedVideoRow
import com.logit.app.video.VideoApi
import com.logit.app.video.VideoRules
import kotlinx.datetime.DayOfWeek

/** A saved log, read by the client or by the coach (006 FR-021, FR-023, FR-037). */
class LogSummaryViewModel(api: LogApi, logId: String, coach: Boolean) :
    LoadingViewModel<WorkoutLog>({ if (coach) api.clientLog(logId) else api.ownLog(logId) })

private fun weekday(day: DayOfWeek) = day.name.lowercase().replaceFirstChar { it.uppercase() }

/**
 * "Workout complete" (Figma 261:13140, 354:14849; 006 FR-021): duration, volume, sets and exercises,
 * the week, the check-in and the top set of each exercise; a top-set row opens the exercise results
 * (013 FR-001), marked when it has a comment or a change request (013 FR-008).
 */
@Composable
fun WorkoutSummaryScreen(
    viewModel: LogSummaryViewModel,
    onDone: () -> Unit,
    onOpenFeedback: ((String) -> Unit)? = null,
    onOpenExercise: ((String) -> Unit)? = null,
    videoApi: VideoApi? = null,
    onWatch: (String, String) -> Unit = { _, _ -> },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    val log = state.value
    LogItScreen(spacing = 16.dp, contentTopPadding = 12.dp, footer = { LogItButton("Done", onDone) }) {
        if (log == null) {
            if (state.failed) LoadError(LogTexts.LOG_FAILED, viewModel::refresh) else LoadingIndicator()
            return@LogItScreen
        }
        val s = WorkoutSummaryRules.summary(log)
        val heroShape = RoundedCornerShape(32.dp)
        Box(
            Modifier.fillMaxWidth().clip(heroShape).background(colors.bgHero)
                .drawBehind {
                    drawHeroGlow(colors.accentPrimary, Offset(size.width - 40.dp.toPx(), 30.dp.toPx()), 190.dp.toPx())
                    drawHeroGlow(colors.accentSecondary, Offset(20.dp.toPx(), 210.dp.toPx()), 130.dp.toPx())
                },
        ) {
            // Decorations around the trophy, placed from the centre as in the 361 dp wide Figma hero.
            LogItIcon(Res.drawable.ic_sparkle_22, colors.accentSecondary, Modifier.align(Alignment.TopCenter).offset((-99.5).dp, 30.dp).size(22.dp))
            LogItIcon(Res.drawable.ic_sparkle_18, colors.textOnHero, Modifier.align(Alignment.TopCenter).offset(88.5.dp, 90.dp).size(18.dp))
            LogItIcon(Res.drawable.ic_zap_18, colors.accentSecondary, Modifier.align(Alignment.TopCenter).offset(108.5.dp, 24.dp).size(18.dp))
            Column(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(84.dp).floatShadow(CircleShape).clip(CircleShape).background(colors.accentSecondary), contentAlignment = Alignment.Center) {
                    LogItIcon(Res.drawable.ic_trophy_40, colors.textOnSecondary, Modifier.size(40.dp))
                }
                LogItText("Workout complete", LogItTheme.typography.displayL, colors.textOnHero, textAlign = TextAlign.Center)
                LogItText("${log.workoutName} · ${weekday(log.date.dayOfWeek)}, ${BlockTexts.shortDate(log.date)}", LogItTheme.typography.caption, colors.textOnHeroMuted)
                if (log.loggedByCoach) StatusChip("Logged by ${log.loggedByName}", colors.textOnHero.copy(alpha = 0.1f), colors.textOnHero, Res.drawable.ic_edit_15)
            }
        }
        // The client reaches the coach feedback from the summary (Figma 361:16649, 366:15180; 007 FR-024).
        val feedback = log.feedback
        if (feedback != null && onOpenFeedback != null) {
            com.logit.app.feedback.SummaryFeedbackCard(feedback, log.date) { onOpenFeedback(log.id) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Res.drawable.ic_timer_16, s.duration, "Duration", Modifier.weight(1f))
                StatTile(Res.drawable.ic_weight_16, s.volume, "Total volume", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Res.drawable.ic_check_16, "${s.setsDone} of ${s.setsPlanned}", "Sets completed", Modifier.weight(1f))
                StatTile(Res.drawable.ic_dumbbell_16, "${s.exercisesDone} of ${s.exercisesPlanned}", "Exercises", Modifier.weight(1f))
            }
        }
        LogItCard(verticalPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Res.drawable.ic_calendar_20, colors.accentPrimary, colors.accentPrimarySoft, 40.dp, 20.dp, 12.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LogItText("This week", LogItTheme.typography.bodyStrong, colors.textPrimary)
                        LogItText("Week ${log.week.number} · ${PlanTexts.range(log.week.startDate, log.week.endDate)}", LogItTheme.typography.caption, colors.textSecondary)
                    }
                    LogItText("${log.week.done} of ${log.week.planned}", LogItTheme.typography.bodyStrong, colors.textPrimary)
                }
                SegmentedProgress(List(log.week.planned) { if (it < log.week.done) colors.accentPrimary else colors.bgInset })
            }
        }
        // Only the answers given; a skipped check-in has no section (006 FR-021).
        val checkIn = log.checkIn
        if (!checkIn.isEmpty) {
            ContentSectionTitle("Before the workout")
            CheckInCard(checkIn)
        }
        ContentSectionTitle("Exercises · top set")
        LogItCard {
            s.topSets.forEachIndexed { i, t ->
                val exercise = log.exercises[i]
                // 013 FR-001: a row opens the exercise results.
                val open = onOpenExercise?.let { { it(exercise.id) } }
                Row(
                    Modifier.fillMaxWidth().then(if (open != null) Modifier.clickable(role = Role.Button, onClick = open) else Modifier)
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(colors.accentPrimarySoft), contentAlignment = Alignment.Center) {
                        LogItText(t.label, LogItTheme.typography.captionStrong, colors.accentPrimary)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LogItText(t.name, LogItTheme.typography.bodyStrong, colors.textPrimary)
                        LogItText(listOfNotNull(t.prescription, t.swappedFrom?.let { "swapped from $it" }).joinToString(" · "), LogItTheme.typography.caption, colors.textSecondary)
                    }
                    // 013 FR-008: the client's comment and change request.
                    if (ExerciseResultsRules.hasComment(exercise)) LogItIcon(Res.drawable.ic_message_16, colors.accentSecondary, Modifier.size(16.dp))
                    if (ExerciseResultsRules.hasChangeRequest(exercise)) LogItIcon(Res.drawable.ic_send_14, colors.accentSecondary, Modifier.size(16.dp))
                    val muted = t.value == "Done" || t.value == "Skipped"
                    LogItText(t.value, LogItTheme.typography.bodyStrong, if (muted) colors.textSecondary else colors.textPrimary)
                    if (open != null) LogItIcon(Res.drawable.ic_chevron_right_16, colors.textTertiary, Modifier.size(16.dp))
                }
                if (i < s.topSets.lastIndex) LogItDivider()
            }
        }
        // 010 FR-015: the client plays their videos; "Waiting for review" until the coach reviews one.
        val videos = log.exercises.flatMap { e -> e.videos.map { e to it } }
        if (videoApi != null && videos.isNotEmpty()) {
            ContentSectionTitle("Videos")
            LogItCard(horizontalPadding = 10.dp, verticalPadding = 10.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    videos.forEach { (e, v) ->
                        val caption = when {
                            v.status != "UPLOADED" -> "${VideoRules.duration(v.durationSeconds)} · uploading"
                            v.review != null -> "${e.exerciseName} · reviewed"
                            else -> "${e.exerciseName} · Waiting for review"
                        }
                        ListedVideoRow(v, VideoRules.label(v.setNumber), caption, videoApi) {
                            v.streamUrl?.let { onWatch(videoApi.absolute(it), VideoRules.label(v.setNumber)) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The answers of the check-in (Figma "Check-in summary" 324:17227): only the answers given (006
 * FR-021), shared by the summary and the coach's review (007 FR-007).
 */
@Composable
fun CheckInCard(checkIn: CheckIn) {
    val colors = LogItTheme.colors
    LogItCard {
        checkIn.sleepHours?.let { hours ->
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(Res.drawable.ic_moon_18, colors.accentPrimary, colors.accentPrimarySoft, 36.dp, 18.dp, 11.dp)
                LogItText("Sleep last night", LogItTheme.typography.bodyStrong, colors.textPrimary, Modifier.weight(1f))
                StatusChip("${BlockTexts.number(hours)} h", colors.bgInset, colors.textPrimary)
            }
        }
        checkIn.pain?.let { CheckInRow(Res.drawable.ic_activity_18, "Pain or soreness", it, divider = checkIn.sleepHours != null) }
        checkIn.otherFactors?.let {
            CheckInRow(Res.drawable.ic_message_18, "Anything else affecting today", it, divider = checkIn.sleepHours != null || checkIn.pain != null)
        }
    }
}

@Composable
private fun CheckInRow(icon: org.jetbrains.compose.resources.DrawableResource, title: String, text: String, divider: Boolean) {
    val colors = LogItTheme.colors
    if (divider) LogItDivider()
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, 36.dp, 18.dp, 11.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(title, LogItTheme.typography.captionStrong, colors.textSecondary)
            LogItText(text, LogItTheme.typography.body, colors.textPrimary)
        }
    }
}

@Composable
private fun StatTile(icon: org.jetbrains.compose.resources.DrawableResource, value: String, label: String, modifier: Modifier) {
    val colors = LogItTheme.colors
    LogItCard(modifier, horizontalPadding = 14.dp, verticalPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, 32.dp, 16.dp, 10.dp)
            LogItText(value, LogItTheme.typography.numberM, colors.textPrimary)
            LogItText(label, LogItTheme.typography.caption, colors.textSecondary)
        }
    }
}
