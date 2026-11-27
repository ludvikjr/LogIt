package com.logit.app.log

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.logit.app.block.AmountUnit
import com.logit.app.block.BlockTexts
import com.logit.app.designsystem.components.Avatar
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.SetRow
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.drawHeroGlow
import com.logit.app.designsystem.components.initialsOf
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.plan.CoachNote
import com.logit.app.plan.PlanTexts
import com.logit.app.progress.TrendButton
import com.logit.app.resources.Res
import com.logit.app.resources.ic_check_12
import com.logit.app.resources.ic_check_16
import com.logit.app.resources.ic_chevron_down_16
import com.logit.app.resources.ic_chevron_right_16
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_copy_18
import com.logit.app.resources.ic_calendar_14
import com.logit.app.resources.ic_edit_15
import com.logit.app.resources.ic_gauge_14
import com.logit.app.resources.ic_link_14
import com.logit.app.resources.ic_message_15
import com.logit.app.resources.ic_message_16
import com.logit.app.resources.ic_message_18
import com.logit.app.resources.ic_swap_15
import com.logit.app.resources.ic_timer_14
import com.logit.app.resources.ic_weight_14

/** UI texts of the logging flow, as in the Figma frames of 006. English, prepared for localization. */
object LogTexts {
    const val SAVE_FAILED = "Can't save the workout. Check your connection and try again."
    const val WEEK_CLOSED = "This workout can no longer be saved. Its week has ended."
    const val ALREADY_LOGGED = "This workout has already been logged this week."
    const val LOG_FAILED = "Can't load the workout. Check your connection and try again."

    fun amountHeader(unit: AmountUnit) = when (unit) {
        AmountUnit.REPS -> "Reps"
        AmountUnit.S, AmountUnit.MIN -> "Time"
        AmountUnit.M, AmountUnit.KM -> "Distance"
        AmountUnit.KCAL -> "Calories"
    }

    /**
     * "4 sets · 4 × 6 · RPE 7–8 · Goal 80 kg" of a collapsed exercise (Figma 263:13383); without the
     * set count in the header of the feedback sheet (Figma 147:10461).
     */
    fun meta(e: ActiveExercise, withSets: Boolean = true): String {
        val p = e.prescription.toPrescription()
        val parts = listOfNotNull(
            e.originalName.takeIf { e.swapped }?.let { "Swapped from $it" },
            "${p.sets} ${if (p.sets == 1) "set" else "sets"}".takeIf { withSets },
            PlanTexts.amount(p),
            BlockTexts.rpe(p),
            BlockTexts.weight(p),
        )
        return parts.joinToString(" · ")
    }

    /** Summary of an exercise's feedback, e.g. "Comment · RPE 8" (006 FR-026). */
    fun feedbackSummary(e: ActiveExercise): String =
        listOfNotNull(
            "Comment".takeIf { e.feedbackComment.isNotBlank() },
            e.videos.size.takeIf { it > 0 }?.let { if (it == 1) "1 video" else "$it videos" },
            e.actualRpe?.let { "RPE $it" },
        ).joinToString(" · ")
}

/** Dark hero with the workout time (Figma 259:13002, 354:15237). */
@Composable
fun WorkoutTimerHero(time: String, subtitle: String, manual: Boolean, onTime: () -> Unit, onDiscard: (() -> Unit)?, date: String? = null) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgHero)
            .drawBehind {
                drawHeroGlow(colors.accentPrimary, Offset(size.width - 61.dp.toPx(), 30.dp.toPx()), 170.dp.toPx())
                drawHeroGlow(colors.accentSecondary, Offset(20.dp.toPx(), 140.dp.toPx()), 120.dp.toPx())
            }
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StatusChip("Workout time", colors.accentSecondary, colors.textOnSecondary, Res.drawable.ic_timer_14)
        LogItText(
            time,
            LogItTheme.typography.displayNumber,
            colors.textOnHero,
            Modifier.clickable(role = Role.Button, onClick = onTime).semantics { contentDescription = "Workout time $time" },
        )
        LogItText(subtitle, LogItTheme.typography.caption, colors.textOnHeroMuted)
        // 007 FR-036: an explicit action for entering the time by hand (Figma 259:12993, 354:15237).
        Row(
            Modifier.clip(RoundedCornerShape(999.dp)).background(colors.textOnHero.copy(alpha = 0.08f))
                .clickable(role = Role.Button, onClick = onTime).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogItIcon(Res.drawable.ic_edit_15, colors.textOnHero, Modifier.size(14.dp))
            LogItText(if (manual) "Change time" else "Enter time manually", LogItTheme.typography.captionStrong, colors.textOnHero)
        }
        if (date != null) {
            Row(
                Modifier.clip(RoundedCornerShape(999.dp)).background(colors.textOnHero.copy(alpha = 0.08f)).padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LogItIcon(Res.drawable.ic_calendar_14, colors.textOnHero, Modifier.size(14.dp))
                LogItText(date, LogItTheme.typography.caption, colors.textOnHero)
            }
        }
        if (onDiscard != null) {
            Row(
                Modifier.clip(RoundedCornerShape(999.dp)).background(colors.textOnHero.copy(alpha = 0.08f))
                    .clickable(role = Role.Button, onClick = onDiscard).padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LogItText("Started by mistake?", LogItTheme.typography.caption, colors.textOnHeroMuted)
                LogItText("Discard workout", LogItTheme.typography.captionStrong, colors.accentSecondary)
            }
        }
    }
}

/** "Logging for {client}" banner of the coach's logging mode (Figma 261:13325, UC04 1a). */
@Composable
fun LoggingForBanner(client: String, coach: String, week: Int) {
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.accentSecondarySoft).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(initialsOf(client, ""), colors.accentPrimary, colors.textOnAccent, size = 32.dp, textStyle = LogItTheme.typography.captionStrong)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText("Logging for $client", LogItTheme.typography.bodyStrong, colors.textPrimary)
            LogItText("Week $week · $client will see this was logged by $coach.", LogItTheme.typography.caption, colors.accentSecondary)
        }
        LogItIcon(Res.drawable.ic_edit_15, colors.accentSecondary, Modifier.size(15.dp))
    }
}

/** "n/N" chip: done with a check, in progress in `accent/primary`, to do neutral (Figma `Progress`). */
@Composable
private fun SetsChip(e: ActiveExercise, onCard: Boolean) {
    val colors = LogItTheme.colors
    val text = "${e.filledCount}/${e.sets.size}"
    when {
        e.completed -> Row(
            Modifier.clip(RoundedCornerShape(999.dp)).background(colors.accentPrimary).padding(horizontal = 9.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogItIcon(Res.drawable.ic_check_12, colors.textOnAccent, Modifier.size(12.dp))
            LogItText(text, LogItTheme.typography.captionStrong, colors.textOnAccent)
        }
        e.filledCount > 0 -> Box(Modifier.clip(RoundedCornerShape(999.dp)).background(colors.accentPrimarySoft).padding(horizontal = 9.dp, vertical = 5.dp)) {
            LogItText(text, LogItTheme.typography.captionStrong, colors.accentPrimary)
        }
        else -> Box(Modifier.clip(RoundedCornerShape(999.dp)).background(if (onCard) colors.bgInset else colors.bgSurface).padding(horizontal = 9.dp, vertical = 5.dp)) {
            LogItText(text, LogItTheme.typography.captionStrong, colors.textSecondary)
        }
    }
}

@Composable
private fun Badge(label: String, completed: Boolean, strong: Boolean) {
    val colors = LogItTheme.colors
    Box(
        Modifier.size(32.dp).clip(CircleShape).background(if (completed || strong) colors.accentPrimary else colors.accentPrimarySoft),
        contentAlignment = Alignment.Center,
    ) {
        if (completed) {
            LogItIcon(Res.drawable.ic_check_16, colors.textOnAccent, Modifier.size(16.dp))
        } else {
            LogItText(label, LogItTheme.typography.captionStrong, if (strong) colors.textOnAccent else colors.accentPrimary)
        }
    }
}

@Composable
private fun RoundButton(icon: org.jetbrains.compose.resources.DrawableResource, label: String, background: androidx.compose.ui.graphics.Color, rotation: Float = 0f, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Box(
        Modifier.size(32.dp).clip(CircleShape).background(background).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        LogItIcon(icon, colors.textSecondary, Modifier.size(15.dp).rotate(rotation))
    }
}

/** Callbacks of an exercise in the workout. */
class ExerciseActions(
    val onToggle: (String) -> Unit,
    val onAmount: (String, Int, String) -> Unit,
    val onWeight: (String, Int, String) -> Unit,
    val onClear: (String, Int) -> Unit,
    val onFillRemaining: (String) -> Unit,
    val onSwap: (String) -> Unit,
    val onFeedback: (String) -> Unit,
    /** Opens the progress of the performed exercise (008 FR-008). */
    val onProgress: (ActiveExercise, String) -> Unit = { _, _ -> },
)

/** A collapsed exercise (Figma `Exercise – collapsed` 263:13383): name, prescription, n/N and "Your feedback". */
@Composable
fun CollapsedExercise(e: ActiveExercise, label: String, actions: ExerciseActions) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(if (e.completed) colors.accentPrimarySoft else colors.bgInset)
            .clickable(role = Role.Button) { actions.onToggle(e.key) }.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Badge(label, e.completed, strong = false)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(e.exerciseName, LogItTheme.typography.title2, colors.textPrimary)
                LogItText(LogTexts.meta(e), LogItTheme.typography.caption, colors.textSecondary)
            }
            SetsChip(e, onCard = false)
            RoundButton(Res.drawable.ic_chevron_down_16, "Expand ${e.exerciseName}", colors.bgSurface) { actions.onToggle(e.key) }
        }
        if (e.hasFeedback) FeedbackRow("Your feedback") { actions.onFeedback(e.key) }
    }
}

@Composable
private fun FeedbackRow(text: String, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.bgSurface).clickable(role = Role.Button, onClick = onClick)
            .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(colors.accentSecondarySoft), contentAlignment = Alignment.Center) {
            LogItIcon(Res.drawable.ic_message_15, colors.accentSecondary, Modifier.size(15.dp))
        }
        LogItText(text, LogItTheme.typography.captionStrong, colors.textPrimary, Modifier.weight(1f))
        LogItIcon(Res.drawable.ic_chevron_right_16, colors.textTertiary, Modifier.size(16.dp))
    }
}

/** "Your feedback" with its summary in an expanded exercise (Figma 269:14062). */
@Composable
private fun FeedbackCard(summary: String, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.bgInset).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Res.drawable.ic_message_18, colors.accentSecondary, colors.accentSecondarySoft, 36.dp, 18.dp, 11.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText("Your feedback", LogItTheme.typography.bodyStrong, colors.textPrimary)
            LogItText(summary, LogItTheme.typography.caption, colors.textSecondary)
        }
        LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
    }
}

/** An expanded exercise (Figma 259:13090, 269:13789, 354:14084): prescription, coach note, set rows, fill and feedback. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpandedExercise(e: ActiveExercise, label: String, coachInitial: String, actions: ExerciseActions) {
    val colors = LogItTheme.colors
    val p = e.prescription.toPrescription()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Badge(label, e.completed, strong = true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    LogItText(e.exerciseName, LogItTheme.typography.title2, colors.textPrimary)
                    if (e.swapped) LogItText("Swapped from ${e.originalName}", LogItTheme.typography.caption, colors.textSecondary)
                }
                SetsChip(e, onCard = true)
                RoundButton(Res.drawable.ic_swap_15, "Swap ${e.exerciseName}", colors.bgInset) { actions.onSwap(e.key) }
                RoundButton(Res.drawable.ic_chevron_down_16, "Collapse ${e.exerciseName}", colors.bgInset, rotation = 180f) { actions.onToggle(e.key) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                LogItText(PlanTexts.amount(p), LogItTheme.typography.numberM, colors.textPrimary)
                BlockTexts.weight(p)?.let { StatusChip(it, colors.bgInset, colors.textSecondary, Res.drawable.ic_weight_14) }
                TrendButton(e.exerciseName) { actions.onProgress(e, label) }
                BlockTexts.rpe(p)?.let { StatusChip(it, colors.bgInset, colors.textSecondary, Res.drawable.ic_gauge_14) }
            }
            if (p.note.isNotBlank()) CoachNote(coachInitial, p.note)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) { LogItText("Set", LogItTheme.typography.micro, colors.textTertiary) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { LogItText(LogTexts.amountHeader(p.unit), LogItTheme.typography.micro, colors.textTertiary) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { LogItText("Weight", LogItTheme.typography.micro, colors.textTertiary) }
            }
            val amountHint = BlockTexts.range(p.amountMin, p.amountMax)
            val unit = if (p.unit == AmountUnit.REPS) null else BlockTexts.unitShort(p.unit)
            e.sets.forEachIndexed { i, s ->
                SetRow(
                    number = i + 1,
                    amount = s.amount,
                    weight = s.weight,
                    amountHint = amountHint,
                    weightHint = p.weightKg?.let { BlockTexts.number(it) } ?: "–",
                    amountUnit = unit,
                    filled = s.filled,
                    decimalAmount = !p.unit.wholeNumbers,
                    onAmount = { actions.onAmount(e.key, i, it) },
                    onWeight = { actions.onWeight(e.key, i, it) },
                    onClear = { actions.onClear(e.key, i) },
                )
            }
            if (e.canFillRemaining) SoftButton("Fill remaining sets", Res.drawable.ic_copy_18) { actions.onFillRemaining(e.key) }
            if (e.hasFeedback) {
                FeedbackCard(LogTexts.feedbackSummary(e)) { actions.onFeedback(e.key) }
            } else {
                SoftButton("Add feedback", Res.drawable.ic_message_16) { actions.onFeedback(e.key) }
            }
        }
    }
}

@Composable
private fun SoftButton(text: String, icon: org.jetbrains.compose.resources.DrawableResource, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.accentPrimarySoft).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogItIcon(icon, colors.accentPrimary, Modifier.size(16.dp))
        LogItText(text, LogItTheme.typography.bodyStrong, colors.accentPrimary)
    }
}

/** One card of the workout: a single exercise or a superset with its exercises (Figma 259:13015, 259:13090). */
@Composable
fun ExerciseGroupCard(group: List<Pair<String, ActiveExercise>>, coachInitial: String, actions: ExerciseActions) {
    val colors = LogItTheme.colors
    val first = group.first().second
    val rounds = first.supersetRounds
    if (first.supersetKey == null) {
        LogItCard(verticalPadding = 16.dp, modifier = Modifier.animateContentSize()) {
            val (label, e) = group.first()
            if (e.expanded) ExpandedExercise(e, label, coachInitial, actions) else CollapsedExercise(e, label, actions)
        }
        return
    }
    LogItCard(horizontalPadding = 8.dp, verticalPadding = 16.dp, modifier = Modifier.animateContentSize()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.padding(horizontal = 8.dp)) {
                StatusChip("Superset · $rounds rounds", colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_link_14)
            }
            group.forEach { (label, e) ->
                if (e.expanded) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.bgSurface).padding(8.dp)) {
                        ExpandedExercise(e, label, coachInitial, actions)
                    }
                } else {
                    CollapsedExercise(e, label, actions)
                }
            }
        }
    }
}
