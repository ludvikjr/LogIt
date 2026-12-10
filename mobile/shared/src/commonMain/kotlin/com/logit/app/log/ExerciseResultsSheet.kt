package com.logit.app.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.block.BlockTexts
import com.logit.app.block.exerciseLabels
import com.logit.app.designsystem.components.LoadingIndicator
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItSheet
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.feedback.ChangeRequestCard
import com.logit.app.feedback.CommentBubble
import com.logit.app.feedback.FeedbackEntryCard
import com.logit.app.feedback.RpeChip
import com.logit.app.feedback.quoted
import com.logit.app.plan.CoachNote
import com.logit.app.plan.LoadError
import com.logit.app.progress.ExerciseHeaderCard
import com.logit.app.progress.IconSectionTitle
import com.logit.app.progress.ProgressTarget
import com.logit.app.resources.Res
import com.logit.app.resources.ic_clipboard_14
import com.logit.app.resources.ic_dumbbell_16
import com.logit.app.resources.ic_gauge_14
import com.logit.app.resources.ic_message_16
import com.logit.app.resources.ic_trending_up_16
import com.logit.app.resources.ic_weight_14

/**
 * "Exercise results" (Figma 425:17603, 425:17870; 013 FR-001 – FR-007, FR-009): the plan of a
 * logged exercise, every set and the feedback sent with it, read-only. The sheet loads the saved
 * log itself (research R2); "Exercise progress" continues to the progress of the exercise.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseResultsSheet(
    viewModel: LogSummaryViewModel,
    logExerciseId: String,
    coach: Boolean,
    onClose: () -> Unit,
    onProgress: (ProgressTarget) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    LogItSheet(title = "Exercise results", onClose = onClose) {
        val log = state.value
        val index = log?.exercises?.indexOfFirst { it.id == logExerciseId } ?: -1
        if (log == null || index < 0) {
            if (state.failed || (log != null && index < 0)) LoadError(LogTexts.LOG_FAILED, viewModel::refresh) else LoadingIndicator()
            return@LogItSheet
        }
        val e = log.exercises[index]
        val label = exerciseLabels(log.exercises.map { it.supersetKey })[index]
        ExerciseHeaderCard(label, e.exerciseName, ExerciseResultsRules.caption(log, e))

        IconSectionTitle(Res.drawable.ic_clipboard_14, "Plan")
        LogItCard(verticalPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                        LogItText(ExerciseResultsRules.plan(e), LogItTheme.typography.bodyStrong, colors.accentPrimary)
                        ExerciseResultsRules.weight(e)?.let { StatusChip(it, colors.bgInset, colors.textSecondary, Res.drawable.ic_weight_14) }
                    }
                    ExerciseResultsRules.rpe(e)?.let { StatusChip(it, colors.bgInset, colors.textSecondary, Res.drawable.ic_gauge_14) }
                }
                e.prescription.note?.takeIf { it.isNotBlank() }?.let { CoachNote(log.coachFirstName.take(1), it) }
            }
        }

        IconSectionTitle(Res.drawable.ic_dumbbell_16, ExerciseResultsRules.setsTitle(e))
        LogItCard {
            val rows = ExerciseResultsRules.sets(e)
            rows.forEachIndexed { i, row ->
                if (i > 0) LogItDivider()
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LogItText("Set ${row.number}", LogItTheme.typography.bodyStrong, colors.textPrimary, Modifier.weight(1f))
                    if (row.top) StatusChip("Top set", colors.accentSecondarySoft, colors.accentSecondary)
                    LogItText(row.value ?: "Not logged", LogItTheme.typography.bodyStrong, if (row.value == null) colors.textSecondary else colors.textPrimary)
                }
            }
        }

        if (ExerciseResultsRules.hasFeedback(e)) {
            IconSectionTitle(Res.drawable.ic_message_16, "Feedback")
            LogItCard(verticalPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    e.actualRpe?.let { RpeChip(it) }
                    e.feedbackComment?.takeIf { it.isNotBlank() }?.let { CommentBubble(log.loggedByName.take(1), quoted(it), coach = log.loggedByCoach) }
                    e.changeRequest?.let { ChangeRequestCard(it.proposedExerciseName, it.reason, it.answered) }
                }
            }
        }

        FeedbackEntryCard("Exercise progress", "Top set over time and records", onClick = {
            // The goal belongs to the planned exercise, so a swapped exercise shows none (008 FR-009).
            onProgress(
                ProgressTarget(
                    e.exerciseId, label, BlockTexts.summary(e.prescription.toPrescription()),
                    e.plannedExerciseId.takeUnless { e.swapped }, log.clientId.takeIf { coach },
                ),
            )
        }, icon = Res.drawable.ic_trending_up_16)
    }
}
