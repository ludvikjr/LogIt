package com.logit.app.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.block.BlockTexts
import com.logit.app.block.WeightMode
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItSheet
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.SegmentedControl
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.plan.LoadError
import com.logit.app.resources.Res
import com.logit.app.resources.ic_rotate_16
import com.logit.app.resources.ic_trending_up_14
import com.logit.app.resources.ic_trending_up_16
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.math.abs
import kotlin.time.Clock

private const val PROGRESS_FAILED = "Can't load the progress. Check your connection and try again."

/**
 * "Progress" of an exercise (Figma 278:13038, 384:15914, 384:16056; 008 FR-009 – FR-012): the
 * exercise, the period, the top set of the selected session, the chart with the goal and block
 * starts, the 1RM, the sessions, "To goal" and the recent sessions with records.
 */
@Composable
fun ExerciseProgressSheet(viewModel: ExerciseProgressViewModel, label: String, prescription: String, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    LogItSheet(title = "Progress", onClose = onClose) {
        val p = state.progress
        LogItCard(horizontalPadding = 14.dp, verticalPadding = 14.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(colors.accentPrimary), contentAlignment = Alignment.Center) {
                    LogItText(label, LogItTheme.typography.captionStrong, colors.textOnAccent)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LogItText(p?.exerciseName.orEmpty(), LogItTheme.typography.bodyStrong, colors.textPrimary)
                    LogItText(prescription, LogItTheme.typography.caption, colors.textSecondary)
                }
            }
        }
        if (p == null) {
            if (state.failed) LoadError(PROGRESS_FAILED, viewModel::refresh)
            return@LogItSheet
        }
        if (p.sessions.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IconTile(Res.drawable.ic_trending_up_16, colors.accentPrimary, colors.accentPrimarySoft, 44.dp, 20.dp, 14.dp)
                LogItText("No sessions yet", LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText("The progress shows up after the first workout with this exercise.", LogItTheme.typography.caption, colors.textSecondary, Modifier.padding(horizontal = 40.dp), TextAlign.Center)
            }
            return@LogItSheet
        }
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val sessions = HistoryRules.inPeriod(p.sessions, state.period, today)
        SegmentedControl(Period.entries.map { it.label }, state.period.ordinal, { viewModel.period(Period.entries[it]) })
        val selected = sessions.firstOrNull { it.logId == state.selectedLogId } ?: sessions.lastOrNull()
        val withWeight = sessions.any { it.topSet.weightKg != null }
        LogItCard(verticalPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LogItText(if (withWeight) "Top set weight" else "Top set", LogItTheme.typography.caption, colors.textSecondary)
                        LogItText(selected?.let { HistoryRules.value(it.topSet, p.unit) } ?: "–", LogItTheme.typography.numberM, colors.textPrimary)
                        selected?.let { LogItText("${HistoryRules.day(it.date)} · ${HistoryRules.sets(it)}", LogItTheme.typography.caption, colors.textSecondary) }
                    }
                    HistoryRules.change(sessions, p.unit)?.let { StatusChip(it, colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_trending_up_14) }
                }
                TopSetChart(sessions, p, state.period, today, selected?.logId, viewModel::select)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Legend(colors.accentPrimary, "Top set", dashed = false)
                    p.goal?.let { Legend(colors.accentSecondary, "${if (it.mode == WeightMode.CAP) "Cap" else "Goal"} ${BlockTexts.number(it.kg)} kg", dashed = true) }
                    Legend(colors.statusDanger, "New block", dashed = true)
                }
            }
        }
        val oneRm = HistoryRules.oneRepMax(sessions)
        val toGoal = HistoryRules.toGoal(p, sessions)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            oneRm?.let { Stat("$it", "kg", "Est. 1RM", Modifier.weight(1f)) }
            Stat("${sessions.size}", null, "Sessions", Modifier.weight(1f))
            toGoal?.let { Stat(BlockTexts.number(it), "kg", "To goal", Modifier.weight(1f)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(Res.drawable.ic_rotate_16, colors.accentPrimary, colors.accentPrimarySoft, 24.dp, 14.dp, 8.dp)
            LogItText("Recent sessions", LogItTheme.typography.bodyStrong, colors.textPrimary)
        }
        LogItCard {
            sessions.reversed().take(RECENT).forEachIndexed { i, s ->
                if (i > 0) LogItDivider()
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LogItText(HistoryRules.day(s.date), LogItTheme.typography.bodyStrong, colors.textPrimary)
                        LogItText(listOfNotNull(HistoryRules.sets(s), s.actualRpe?.let { "RPE $it" }).joinToString(" · "), LogItTheme.typography.caption, colors.textSecondary)
                    }
                    if (s.personalRecord) StatusChip("PR", colors.accentSecondarySoft, colors.accentSecondary)
                    LogItText(HistoryRules.value(s.topSet, p.unit), LogItTheme.typography.bodyStrong, colors.textPrimary)
                }
            }
        }
        LogItText(
            "${if (withWeight) "Heaviest" else "Best"} completed set per workout. Tap a point on the chart to see that session.",
            LogItTheme.typography.caption, colors.textTertiary, Modifier.padding(horizontal = 4.dp),
        )
    }
}

private const val RECENT = 5

@Composable
private fun Stat(value: String, unit: String?, label: String, modifier: Modifier) {
    val colors = LogItTheme.colors
    LogItCard(modifier, horizontalPadding = 14.dp, verticalPadding = 14.dp) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            LogItText(value, LogItTheme.typography.numberM, colors.textPrimary)
            unit?.let { LogItText(it, LogItTheme.typography.caption, colors.textSecondary, Modifier.padding(bottom = 3.dp)) }
        }
        LogItText(label, LogItTheme.typography.caption, colors.textSecondary)
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, text: String, dashed: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(width = 12.dp, height = 2.dp)) {
            drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = size.height,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(3f, 3f)) else null)
        }
        LogItText(text, LogItTheme.typography.micro, LogItTheme.colors.textSecondary)
    }
}

/**
 * The top set of each session (Figma 278:13145): a line with points, the goal or cap as a dashed
 * line and the block starts as dashed verticals; tapping a point selects its session (FR-012).
 */
@Composable
private fun TopSetChart(
    sessions: List<Session>,
    p: ExerciseProgress,
    period: Period,
    today: LocalDate,
    selected: String?,
    onSelect: (String) -> Unit,
) {
    val colors = LogItTheme.colors
    if (sessions.isEmpty()) {
        LogItText("No sessions in this period.", LogItTheme.typography.caption, colors.textSecondary)
        return
    }
    val values = sessions.map { HistoryRules.score(it.topSet) }
    val goal = p.goal?.kg?.takeIf { sessions.any { s -> s.topSet.weightKg != null } }
    val minV = (listOfNotNull(values.min(), goal).min()) * 0.9
    val maxV = (listOfNotNull(values.max(), goal).max()) * 1.05
    val first = sessions.first().date.toEpochDays()
    val last = today.toEpochDays().coerceAtLeast(sessions.last().date.toEpochDays())
    val start = if (period == Period.ALL) first else minOf(first, HistoryRules.inPeriod(sessions, period, today).first().date.toEpochDays())
    val span = (last - start).coerceAtLeast(1)
    val starts = p.blockStarts.filter { it.toEpochDays() in start..last }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            Modifier.fillMaxWidth().height(150.dp).pointerInput(sessions) {
                detectTapGestures { tap ->
                    val nearest = sessions.minByOrNull { s -> abs(x(s.date.toEpochDays(), start, span, size.width.toFloat()) - tap.x) }
                    nearest?.let { onSelect(it.logId) }
                }
            },
        ) {
            fun y(v: Double) = (size.height * (1 - (v - minV) / (maxV - minV))).toFloat()
            for (i in 0..3) {
                val gy = size.height * i / 3f
                drawLine(colors.bgInset, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            }
            starts.forEach { d ->
                val sx = x(d.toEpochDays(), start, span, size.width)
                drawLine(colors.statusDanger, Offset(sx, 0f), Offset(sx, size.height), strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            }
            goal?.let { g ->
                drawLine(colors.accentSecondary, Offset(0f, y(g)), Offset(size.width, y(g)), strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
            }
            val points = sessions.map { Offset(x(it.date.toEpochDays(), start, span, size.width), y(HistoryRules.score(it.topSet))) }
            val path = Path().apply { points.forEachIndexed { i, pt -> if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y) } }
            drawPath(path, colors.accentPrimary, style = Stroke(width = 2.dp.toPx()))
            sessions.forEachIndexed { i, s ->
                val sel = s.logId == selected
                drawCircle(colors.bgSurface, radius = (if (sel) 6 else 4).dp.toPx(), center = points[i])
                drawCircle(colors.accentPrimary, radius = (if (sel) 6 else 4).dp.toPx(), center = points[i], style = Stroke(width = 2.dp.toPx()))
            }
        }
        Row {
            LogItText(BlockTexts.shortDate(LocalDate.fromEpochDays(start)), LogItTheme.typography.micro, colors.textTertiary, Modifier.weight(1f))
            LogItText(BlockTexts.shortDate(LocalDate.fromEpochDays(last)), LogItTheme.typography.micro, colors.textTertiary)
        }
    }
}

private fun x(day: Long, start: Long, span: Long, width: Float): Float = width * (day - start).toFloat() / span.toFloat()
