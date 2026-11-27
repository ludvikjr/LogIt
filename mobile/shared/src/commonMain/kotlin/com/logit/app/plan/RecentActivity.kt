package com.logit.app.plan

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.designsystem.components.ContentSectionTitle
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.log.ActivityItem
import com.logit.app.log.LogApi
import com.logit.app.resources.Res
import com.logit.app.resources.ic_check_20
import com.logit.app.resources.ic_clock_14
import com.logit.app.resources.ic_dumbbell_16
import com.logit.app.resources.ic_zap_15

/** The client's latest logged and reviewed workouts (006 FR-024, research R10; 007 FR-022). */
class ActivityViewModel(api: LogApi) : LoadingViewModel<List<ActivityItem>>({ api.activity() })

private fun longWeekday(item: ActivityItem): String {
    val d = item.date
    val day = d.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
    val month = d.month.name.lowercase().replaceFirstChar { it.uppercase() }
    return "$day, $month ${d.day}"
}

/**
 * "Recent activity" with the client's logged workouts (Figma 128:9400; 006 FR-024) and the coach's
 * reviews and video reviews, marked as new until opened (Figma 128:9388; 007 FR-022, 010 FR-016).
 * Nothing is shown without items.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecentActivity(viewModel: ActivityViewModel, onOpenLog: (String) -> Unit, onOpenFeedback: (String) -> Unit = {}) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val items = state.value.orEmpty()
    if (items.isEmpty()) return
    val colors = LogItTheme.colors
    ContentSectionTitle("Recent activity")
    items.forEach { item ->
        if (item.reviewed) {
            ReviewedItem(item) { onOpenFeedback(item.logId) }
            return@forEach
        }
        LogItCard(verticalPadding = 16.dp, modifier = Modifier.clickable(role = Role.Button) { onOpenLog(item.logId) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Res.drawable.ic_check_20, colors.accentPrimary, colors.accentPrimarySoft, 44.dp, 22.dp, 14.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LogItText(
                            if (item.loggedByCoach) "${item.loggedByName} logged a workout for you" else "You logged a workout",
                            LogItTheme.typography.bodyStrong,
                            colors.textPrimary,
                        )
                        LogItText(longWeekday(item), LogItTheme.typography.caption, colors.textSecondary)
                    }
                }
                FlowRow(Modifier.fillMaxWidth().padding(start = 56.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChip(item.workoutName, colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_zap_15)
                    StatusChip("${item.durationSeconds / 60} min", colors.bgInset, colors.textSecondary, Res.drawable.ic_clock_14)
                    StatusChip(PlanTexts.exercises(item.exerciseCount), colors.bgInset, colors.textSecondary, Res.drawable.ic_dumbbell_16)
                }
            }
        }
    }
}

/** "{coach} reviewed your workout" with the date, the workout and the comments; "New" until opened (007 FR-022). */
@Composable
private fun ReviewedItem(item: ActivityItem, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    val comments = if (item.commentCount == 0) null else com.logit.app.feedback.ReviewRules.comments(item.commentCount)
    com.logit.app.feedback.FeedbackEntryCard(
        "${item.coachName} reviewed your ${if (item.type == ActivityItem.VIDEO_REVIEWED) "video" else "workout"}",
        listOfNotNull(longWeekday(item), item.workoutName, comments).joinToString(" · "),
        onClick,
        trailing = if (item.isNew) ({ StatusChip("New", colors.accentSecondarySoft, colors.accentSecondary) }) else null,
    )
}
