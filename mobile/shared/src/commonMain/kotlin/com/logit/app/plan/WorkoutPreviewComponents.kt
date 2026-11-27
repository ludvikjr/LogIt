package com.logit.app.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.logit.app.block.BlockTexts
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.drawHeroGlow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.progress.TrendButton
import com.logit.app.resources.Res
import com.logit.app.resources.ic_calendar_14
import com.logit.app.resources.ic_clock_14
import com.logit.app.resources.ic_dumbbell_16
import com.logit.app.resources.ic_gauge_14
import com.logit.app.resources.ic_link_14
import com.logit.app.resources.ic_weight_14
import org.jetbrains.compose.resources.DrawableResource

/** Dark hero of the workout preview (Figma 261:12912, FR-014): chip, name, duration and counts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreviewHero(workout: ClientWorkout) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(28.dp)
    val supersets = workout.exercises.mapNotNull { it.supersetId }.distinct().size
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgHero)
            .drawBehind { drawHeroGlow(colors.accentPrimary, Offset(size.width - 61.dp.toPx(), 30.dp.toPx()), 170.dp.toPx()) }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatusChip(PlanTexts.previewChip(workout.block), colors.accentSecondary, colors.textOnSecondary, Res.drawable.ic_calendar_14)
        LogItText(workout.name, LogItTheme.typography.numberM, colors.textOnHero)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            workout.durationMinutes?.let { HeroChip(Res.drawable.ic_clock_14, "About $it min") }
            HeroChip(Res.drawable.ic_dumbbell_16, PlanTexts.exercises(workout.exercises.size))
            if (supersets > 0) HeroChip(Res.drawable.ic_link_14, PlanTexts.supersets(supersets))
        }
    }
}

@Composable
private fun HeroChip(icon: DrawableResource, text: String) {
    val colors = LogItTheme.colors
    StatusChip(text, colors.textOnHero.copy(alpha = 0.1f), colors.textOnHero, icon)
}

/** A preview card: one exercise, or a superset with its rounds and rail (Figma 261:12933, 261:12966; FR-018, FR-019). */
@Composable
fun PreviewCard(group: PreviewGroup, coachInitial: String, onProgress: ((PreviewExercise) -> Unit)? = null) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            group.rounds?.let { StatusChip("Superset · $it rounds", colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_link_14) }
            group.exercises.forEachIndexed { i, e ->
                PreviewExerciseRow(e, coachInitial, rail = group.rounds != null && i < group.exercises.lastIndex, onProgress)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreviewExerciseRow(e: PreviewExercise, coachInitial: String, rail: Boolean, onProgress: ((PreviewExercise) -> Unit)?) {
    val colors = LogItTheme.colors
    val p = e.prescription
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(colors.accentPrimary), contentAlignment = Alignment.Center) {
                LogItText(e.label, LogItTheme.typography.captionStrong, colors.textOnAccent)
            }
            if (rail) Box(Modifier.width(3.dp).weight(1f).background(colors.accentPrimary.copy(alpha = 0.3f)))
        }
        Column(Modifier.weight(1f).padding(top = 4.dp, bottom = if (rail) 12.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LogItText(e.name, LogItTheme.typography.title2, colors.textPrimary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                LogItText(PlanTexts.amount(p), LogItTheme.typography.bodyStrong, colors.accentPrimary)
                BlockTexts.weight(p)?.let { StatusChip(it, colors.bgInset, colors.textSecondary, Res.drawable.ic_weight_14) }
                onProgress?.let { TrendButton(e.name) { it(e) } }
            }
            BlockTexts.rpe(p)?.let { StatusChip(it, colors.bgInset, colors.textSecondary, Res.drawable.ic_gauge_14) }
            if (p.note.isNotBlank()) CoachNote(coachInitial, p.note)
        }
    }
}

/** The coach's note with the coach's avatar (Figma 261:12952, FR-020). */
@Composable
fun CoachNote(initial: String, text: String) {
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.accentSecondarySoft).padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(colors.accentSecondary), contentAlignment = Alignment.Center) {
            LogItText(initial, LogItTheme.typography.micro, colors.textOnSecondary)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            LogItText("Coach note", LogItTheme.typography.micro, colors.accentSecondary)
            LogItText(text, LogItTheme.typography.caption, colors.textPrimary, Modifier.fillMaxWidth())
        }
    }
}
