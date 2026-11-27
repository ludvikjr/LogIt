package com.logit.app.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.logit.app.block.BlockTexts
import com.logit.app.block.WeekStatus
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.CompletionRing
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.SegmentedProgress
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.drawHeroGlow
import com.logit.app.designsystem.theme.LogItEffects.glowShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_message_15
import com.logit.app.resources.ic_calendar_14
import com.logit.app.resources.ic_calendar_20
import com.logit.app.resources.ic_check_14
import com.logit.app.resources.ic_check_16
import com.logit.app.resources.ic_check_18
import com.logit.app.resources.ic_chevron_down_20
import com.logit.app.resources.ic_chevron_right_17
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_dumbbell_16
import com.logit.app.resources.ic_dumbbell_22
import com.logit.app.resources.ic_flame_14
import com.logit.app.resources.ic_heart_22
import com.logit.app.resources.ic_lock_18
import com.logit.app.resources.ic_play_14
import com.logit.app.resources.ic_play_20
import com.logit.app.resources.ic_weight_22
import com.logit.app.resources.ic_x_14
import com.logit.app.resources.ic_zap_22
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.DrawableResource

/** Icon of a workout by its position in the block (005 research R8; Figma 132:9538). */
fun workoutIcon(position: Int): DrawableResource =
    listOf(Res.drawable.ic_dumbbell_22, Res.drawable.ic_weight_22, Res.drawable.ic_zap_22, Res.drawable.ic_heart_22)[position.mod(4)]

/** Error text with "Try again" (Figma 345:13764, 345:15102; FR-024, FR-025). */
@Composable
fun LoadError(text: String, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FieldMessage(text, isError = true)
        LogItButton(PlanTexts.TRY_AGAIN, onRetry, style = ButtonStyle.Secondary)
    }
}

/**
 * "This week" hero card of the home screen (Figma 128:9310, FR-003 – FR-006): week and completion,
 * the ring, the seven days of the current block week and "Up next".
 */
@Composable
fun ThisWeekCard(block: ClientBlock, today: LocalDate, onOpenWorkout: (String) -> Unit) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(28.dp)
    val (done, planned) = PlanRules.completion(block)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgHero)
            .drawBehind { drawHeroGlow(colors.accentPrimary, Offset(size.width - 61.dp.toPx(), 20.dp.toPx()), 170.dp.toPx()) }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LogItText("This week · ${PlanTexts.weekOf(block.currentWeek ?: 1, block.weeks)}".uppercase(), LogItTheme.typography.overline, colors.accentSecondary)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LogItText(done.toString(), LogItTheme.typography.displayNumber, colors.textOnHero)
                    LogItText("of ${BlockTexts.workouts(planned)}", LogItTheme.typography.bodyStrong, colors.textOnHeroMuted, Modifier.padding(bottom = 3.dp))
                }
                LogItText(block.name, LogItTheme.typography.caption, colors.textOnHeroMuted)
            }
            CompletionRing(
                fraction = if (planned == 0) 0f else done.toFloat() / planned,
                label = "${PlanRules.percent(done, planned)}%",
                track = colors.textOnHero.copy(alpha = 0.12f),
                progress = colors.accentSecondary,
                labelColor = colors.textOnHero,
                size = 64.dp,
                strokeWidth = 8.dp,
            )
        }
        Row(Modifier.fillMaxWidth().padding(2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            val doneDays = PlanRules.currentWeek(block)?.logs.orEmpty().map { it.date }.toSet()
            PlanRules.weekDays(block, today).forEach { day ->
                val done = day.date in doneDays
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LogItText(day.initial, LogItTheme.typography.micro, colors.textOnHeroMuted)
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (done) colors.accentSecondary else colors.textOnHero.copy(alpha = 0.08f))
                            .then(if (day.isToday) Modifier.border(2.dp, colors.textOnHero, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) {
                            LogItIcon(Res.drawable.ic_check_18, colors.textOnSecondary, Modifier.size(18.dp))
                        } else {
                            LogItText(day.date.day.toString(), LogItTheme.typography.captionStrong, if (day.isToday) colors.textOnHero else colors.textOnHeroMuted)
                        }
                    }
                }
            }
        }
        val next = PlanRules.upNext(block)
        if (next == null && block.workouts.isNotEmpty()) {
            // Every workout of the week is done (Figma 354:14989).
            val nextWeek = PlanRules.currentWeek(block)?.endDate?.plus(kotlinx.datetime.DatePeriod(days = 1))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.textOnHero.copy(alpha = 0.08f)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconTile(Res.drawable.ic_check_18, colors.textOnSecondary, colors.accentSecondary, 44.dp, 22.dp, 14.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LogItText("This week", LogItTheme.typography.micro, colors.textOnHeroMuted)
                    LogItText("All workouts done", LogItTheme.typography.bodyStrong, colors.textOnHero)
                    nextWeek?.takeIf { it <= block.endDate }?.let {
                        LogItText("Next week starts ${BlockTexts.shortDate(it)}", LogItTheme.typography.caption, colors.textOnHeroMuted)
                    }
                }
            }
        }
        next?.let { next ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.textOnHero.copy(alpha = 0.08f))
                    .clickable(role = Role.Button) { onOpenWorkout(next.id) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconTile(workoutIcon(next.position), colors.textOnSecondary, colors.accentSecondary, 44.dp, 22.dp, 14.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LogItText("Up next", LogItTheme.typography.micro, colors.textOnHeroMuted)
                    LogItText(next.name, LogItTheme.typography.bodyStrong, colors.textOnHero)
                    LogItText(PlanTexts.counts(next), LogItTheme.typography.caption, colors.textOnHeroMuted)
                }
                Box(Modifier.size(44.dp).clip(CircleShape).background(colors.accentSecondary), contentAlignment = Alignment.Center) {
                    LogItIcon(Res.drawable.ic_play_20, colors.textOnSecondary, Modifier.size(20.dp))
                }
            }
        }
    }
}

/** "Current block" card of the Workouts tab (Figma 131:9550, FR-009). */
@Composable
fun CurrentBlockCard(block: ClientBlock, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(28.dp)
    val current = block.currentWeek ?: 1
    val (done, planned) = PlanRules.completion(block)
    val week = PlanRules.currentWeek(block)
    Column(
        Modifier
            .fillMaxWidth()
            .glowShadow(shape)
            .clip(shape)
            .background(colors.accentPrimary)
            .drawBehind { drawHeroGlow(colors.accentSecondary, Offset(size.width - 51.dp.toPx(), 10.dp.toPx()), 160.dp.toPx()) }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip("Current block", colors.accentSecondary, colors.textOnSecondary, Res.drawable.ic_flame_14)
            Box(Modifier.weight(1f))
            Box(Modifier.size(36.dp).clip(CircleShape).background(colors.textOnAccent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                LogItIcon(Res.drawable.ic_chevron_right_17, colors.textOnAccent, Modifier.size(17.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LogItText(block.name, LogItTheme.typography.numberM, colors.textOnAccent)
            LogItText(
                "${PlanTexts.weekOf(current, block.weeks)} · ${BlockTexts.dateRange(block.startDate, block.endDate)}",
                LogItTheme.typography.body,
                colors.textOnAccent.copy(alpha = 0.8f),
            )
        }
        SegmentedProgress(List(block.weeks) { if (it + 1 <= current) colors.accentSecondary else colors.textOnAccent.copy(alpha = 0.25f) }, height = 8.dp)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.textOnAccent.copy(alpha = 0.14f)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconTile(Res.drawable.ic_calendar_20, colors.textOnAccent, colors.textOnAccent.copy(alpha = 0.16f), 40.dp, 20.dp, 12.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText("This week", LogItTheme.typography.micro, colors.textOnAccent.copy(alpha = 0.8f))
                LogItText(week?.let { PlanTexts.range(it.startDate, it.endDate) }.orEmpty(), LogItTheme.typography.bodyStrong, colors.textOnAccent)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(planned) { i ->
                    Box(Modifier.size(10.dp).clip(CircleShape).background(if (i < done) colors.accentSecondary else colors.textOnAccent.copy(alpha = 0.4f)))
                }
            }
            LogItText("$done of $planned", LogItTheme.typography.bodyStrong, colors.textOnAccent)
        }
    }
}

/** Header of the block detail (Figma 132:9550): overline, title, chips and optionally the weeks progress. */
@Composable
fun BlockHeader(block: ClientBlock, title: String, showProgress: Boolean) {
    val colors = LogItTheme.colors
    Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LogItText(block.name.uppercase(), LogItTheme.typography.overline, colors.accentPrimary)
        LogItText(title, LogItTheme.typography.displayL, colors.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusChip(BlockTexts.dateRange(block.startDate, block.endDate), colors.bgInset, colors.textSecondary, Res.drawable.ic_calendar_14)
            StatusChip("${BlockTexts.workouts(block.workouts.size)} / week", colors.bgInset, colors.textSecondary, Res.drawable.ic_dumbbell_16)
        }
        if (showProgress) {
            val current = block.currentWeek ?: 0
            SegmentedProgress(
                List(block.weeks) {
                    when {
                        it + 1 < current -> colors.accentPrimary
                        it + 1 == current -> colors.accentPrimary.copy(alpha = 0.45f)
                        else -> colors.bgInset
                    }
                },
                Modifier.padding(top = 6.dp),
                height = 8.dp,
            )
        }
    }
}

/** Card of a week with its workouts (Figma 132:9577): overline, title, optionally the ring and progress. */
@Composable
fun WeekCard(overline: String, title: String, completion: Pair<Int, Int>?, rows: @Composable ColumnScope.() -> Unit) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 0.dp, modifier = Modifier) {
        Column(Modifier.padding(top = 16.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LogItText(overline.uppercase(), LogItTheme.typography.overline, colors.accentPrimary)
                    LogItText(title, LogItTheme.typography.title2, colors.textPrimary)
                }
                completion?.let { (done, planned) ->
                    CompletionRing(
                        fraction = if (planned == 0) 0f else done.toFloat() / planned,
                        label = "$done/$planned",
                        track = colors.accentPrimarySoft,
                        progress = colors.accentPrimary,
                        labelColor = colors.accentPrimary,
                        size = 52.dp,
                        strokeWidth = 7.dp,
                    )
                }
            }
            completion?.let { (done, planned) ->
                SegmentedProgress(List(planned) { if (it < done) colors.accentPrimary else colors.bgInset }, Modifier.padding(bottom = 6.dp))
            }
            rows()
        }
    }
}

/** Trailing part of a workout row. */
enum class RowTrailing { Start, Done, Missed, Chevron }

/** A workout in a week (Figma 132:9601 – 132:9634, 132:9880): icon tile, name, caption and the trailing state. */
@Composable
fun WorkoutRow(workout: WorkoutSummary, caption: String, captionColor: Color, trailing: RowTrailing, actionText: String = "Start", feedback: Boolean = false, onClick: (() -> Unit)?) {
    val colors = LogItTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(workoutIcon(workout.position), colors.accentPrimary, colors.accentPrimarySoft, 44.dp, 22.dp, 14.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(workout.name, LogItTheme.typography.bodyStrong, colors.textPrimary)
            LogItText(caption, LogItTheme.typography.caption, captionColor)
        }
        // 007 FR-037: a completed workout with coach feedback (Figma 376:17275).
        if (feedback) StatusChip("Feedback", colors.accentSecondarySoft, colors.accentSecondary, Res.drawable.ic_message_15)
        when (trailing) {
            RowTrailing.Start -> Row(
                Modifier.clip(RoundedCornerShape(999.dp)).background(colors.accentPrimarySoft).padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LogItIcon(Res.drawable.ic_play_14, colors.accentPrimary, Modifier.size(14.dp))
                LogItText(actionText, LogItTheme.typography.captionStrong, colors.accentPrimary)
            }
            RowTrailing.Done -> Box(Modifier.size(28.dp).clip(CircleShape).background(colors.accentPrimary), contentAlignment = Alignment.Center) {
                LogItIcon(Res.drawable.ic_check_16, colors.textOnAccent, Modifier.size(16.dp))
            }
            RowTrailing.Missed -> Box(Modifier.size(28.dp).clip(CircleShape).background(colors.statusDangerSoft), contentAlignment = Alignment.Center) {
                LogItIcon(Res.drawable.ic_x_14, colors.statusDanger, Modifier.size(14.dp))
            }
            RowTrailing.Chevron -> LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(20.dp))
        }
    }
}

/** A past week, collapsible to its workouts (Figma 132:9641, 132:9822; FR-013). */
@Composable
fun PastWeekCard(week: WeekStatus, workouts: List<WorkoutSummary>, expanded: Boolean, onToggle: () -> Unit, onOpenLog: (String) -> Unit = {}) {
    val colors = LogItTheme.colors
    val complete = week.planned > 0 && week.done >= week.planned
    LogItCard(verticalPadding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(colors.bgInset), contentAlignment = Alignment.Center) {
                    LogItText("W${week.number}", LogItTheme.typography.captionStrong, colors.textSecondary)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LogItText("Week ${week.number}", LogItTheme.typography.bodyStrong, colors.textPrimary)
                    LogItText(PlanTexts.range(week.startDate, week.endDate), LogItTheme.typography.caption, colors.textSecondary)
                }
                if (complete) {
                    StatusChip("${week.done} of ${week.planned}", colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_check_14)
                } else {
                    StatusChip("${week.done} of ${week.planned}", colors.bgInset, colors.textSecondary)
                }
                LogItIcon(Res.drawable.ic_chevron_down_20, colors.textTertiary, Modifier.size(20.dp).rotate(if (expanded) 0f else -90f))
            }
            SegmentedProgress(List(week.planned) { if (it < week.done) colors.accentPrimary else colors.bgInset })
            if (expanded) {
                Column {
                    // Completed workouts by date, then the ones not completed (Figma 384:15619).
                    val ordered = workouts.sortedWith(compareBy(nullsLast()) { w -> week.logs.firstOrNull { it.workoutId == w.id }?.date })
                    ordered.forEach { w ->
                        val log = week.logs.firstOrNull { it.workoutId == w.id }
                        if (log != null) {
                            WorkoutRow(w, PlanTexts.dayAndDate(log.date), colors.textSecondary, RowTrailing.Done, feedback = log.hasFeedback) { onOpenLog(log.logId) }
                        } else {
                            WorkoutRow(w, "Not completed", colors.statusDanger, RowTrailing.Missed, onClick = null)
                        }
                    }
                }
            }
        }
    }
}

/** Grey note with a lock (Figma 132:9675). */
@Composable
fun ClosedNote(text: String) {
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.bgInset).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogItIcon(Res.drawable.ic_lock_18, colors.textSecondary, Modifier.size(18.dp))
        LogItText(text, LogItTheme.typography.caption, colors.textSecondary, Modifier.weight(1f))
    }
}
