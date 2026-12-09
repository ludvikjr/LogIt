package com.logit.app.progress

import com.logit.app.designsystem.components.LoadingIndicator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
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
import com.logit.app.resources.ic_dumbbell_16
import com.logit.app.resources.ic_trending_up_14
import com.logit.app.resources.ic_trending_up_16
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

private const val PROGRESS_FAILED = "Can't load the progress. Check your connection and try again."

/** The exercise card of an exercise sheet: the label badge, the name and a caption (Figma 278:13051, 425:17615). */
@Composable
fun ExerciseHeaderCard(label: String, name: String, caption: String) {
    val colors = LogItTheme.colors
    LogItCard(horizontalPadding = 14.dp, verticalPadding = 14.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(colors.accentPrimary), contentAlignment = Alignment.Center) {
                LogItText(label, LogItTheme.typography.captionStrong, colors.textOnAccent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(name, LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText(caption, LogItTheme.typography.caption, colors.textSecondary)
            }
        }
    }
}

/** A section title of an exercise sheet with an icon tile (Figma 278:13208, 425:17698). */
@Composable
fun IconSectionTitle(icon: org.jetbrains.compose.resources.DrawableResource, title: String) {
    val colors = LogItTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, 28.dp, 16.dp, 8.dp)
        LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary)
    }
}

/**
 * "Progress" of an exercise (Figma 278:13038, 384:15914, 384:16056; 008 FR-009 – FR-012): the
 * exercise, the period, the top set of the selected session, the chart with the goal and block
 * starts, the 1RM, the sessions, "To goal" or "Over goal" and the recent sessions with records.
 */
@Composable
fun ExerciseProgressSheet(viewModel: ExerciseProgressViewModel, label: String, prescription: String, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    LogItSheet(title = "Progress", onClose = onClose) {
        val p = state.progress
        ExerciseHeaderCard(label, p?.exerciseName.orEmpty(), "$label · $prescription")
        if (p == null) {
            if (state.failed) LoadError(PROGRESS_FAILED, viewModel::refresh) else LoadingIndicator()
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
        val charted = HistoryRules.charted(sessions)
        val withWeight = charted.any { it.topSet.weightKg != null }
        val selected = charted.firstOrNull { it.logId == state.selectedLogId } ?: charted.lastOrNull()
        LogItCard(verticalPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LogItText(if (withWeight) "Top set weight" else "Top set", LogItTheme.typography.caption, colors.textSecondary)
                        val (number, unit) = selected?.let { HistoryRules.valueParts(it.topSet, p.unit) } ?: ("–" to "")
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                            LogItText(number, LogItTheme.typography.numberM, colors.textPrimary)
                            LogItText(unit, LogItTheme.typography.bodyStrong, colors.textSecondary, Modifier.padding(bottom = 2.dp))
                        }
                        selected?.let { LogItText("${HistoryRules.day(it.date)} · ${HistoryRules.sets(it)}", LogItTheme.typography.caption, colors.textTertiary) }
                    }
                    HistoryRules.change(charted, p.unit)?.let { StatusChip(it, colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_trending_up_14) }
                }
                TopSetChart(charted, p, selected?.logId, viewModel::select)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Legend(colors.accentPrimary, "Top set", LegendMark.LINE)
                    p.goal?.takeIf { withWeight }?.let { Legend(colors.accentSecondary, "${if (it.mode == WeightMode.CAP) "Cap" else "Goal"} ${BlockTexts.number(it.kg)} kg", LegendMark.DASHED) }
                    if (p.blockStarts.any { d -> charted.isNotEmpty() && d > charted.first().date && d <= charted.last().date }) {
                        Legend(colors.accentSecondary, "New block", LegendMark.VERTICAL)
                    }
                }
            }
        }
        val oneRm = HistoryRules.oneRepMax(sessions)
        val toGoal = HistoryRules.toGoal(p, charted)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            oneRm?.let { Stat("$it", "kg", "Est. 1RM", Modifier.weight(1f)) }
            Stat("${sessions.size}", null, "Sessions", Modifier.weight(1f))
            toGoal?.let { Stat(BlockTexts.number(abs(it)), "kg", if (it < 0) "Over goal" else "To goal", Modifier.weight(1f)) }
        }
        IconSectionTitle(Res.drawable.ic_dumbbell_16, "Recent sessions")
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

private const val RECENT = 3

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

private enum class LegendMark { LINE, DASHED, VERTICAL }

@Composable
private fun Legend(color: Color, text: String, mark: LegendMark) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        when (mark) {
            LegendMark.LINE -> Box(Modifier.size(width = 14.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(color))
            LegendMark.DASHED -> Canvas(Modifier.size(width = 14.dp, height = 2.dp)) {
                drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())))
            }
            LegendMark.VERTICAL -> Canvas(Modifier.size(width = 2.dp, height = 12.dp)) {
                drawLine(color, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())))
            }
        }
        LogItText(text, LogItTheme.typography.caption, LogItTheme.colors.textSecondary)
    }
}

/**
 * The top set of each session (Figma 278:13145): the value axis with grid lines, the line with its
 * area and points, the goal or cap as a dashed line, the block starts as dashed verticals with their
 * dates; tapping a point selects its session (FR-012).
 */
@Composable
private fun TopSetChart(sessions: List<Session>, p: ExerciseProgress, selected: String?, onSelect: (String) -> Unit) {
    val colors = LogItTheme.colors
    if (sessions.isEmpty()) {
        LogItText("No sessions in this period.", LogItTheme.typography.caption, colors.textSecondary)
        return
    }
    val values = sessions.map { HistoryRules.score(it.topSet) }
    val goal = p.goal?.takeIf { sessions.any { s -> s.topSet.weightKg != null } }
    val axis = ChartAxis.of(listOfNotNull(values.min(), goal?.kg).min(), listOfNotNull(values.max(), goal?.kg).max())
    val start = sessions.first().date.toEpochDays()
    val end = sessions.last().date.toEpochDays()
    val span = (end - start).coerceAtLeast(1)
    val starts = p.blockStarts.filter { it.toEpochDays() in (start + 1)..end }
    BoxWithConstraints(Modifier.fillMaxWidth().height(CHART_HEIGHT + 22.dp)) {
        val density = LocalDensity.current
        val width = with(density) { maxWidth.toPx() }
        val plotLeft = with(density) { (GUTTER + INSET).toPx() }
        val plotRight = width - with(density) { INSET.toPx() }
        val top = with(density) { 10.dp.toPx() }
        val bottom = with(density) { (CHART_HEIGHT - 35.dp).toPx() }
        fun x(day: Long) = if (end == start) (plotLeft + plotRight) / 2 else plotLeft + (plotRight - plotLeft) * (day - start).toFloat() / span.toFloat()
        fun y(v: Double) = (bottom - (bottom - top) * (v - axis.min) / (axis.max - axis.min)).toFloat()
        val points = sessions.map { Offset(x(it.date.toEpochDays()), y(HistoryRules.score(it.topSet))) }
        Canvas(
            Modifier.fillMaxWidth().height(CHART_HEIGHT).pointerInput(sessions) {
                detectTapGestures { tap -> points.indices.minByOrNull { abs(points[it].x - tap.x) }?.let { onSelect(sessions[it].logId) } }
            },
        ) {
            val gutter = GUTTER.toPx()
            axis.ticks.forEach { t -> drawLine(colors.borderSubtle, Offset(gutter, y(t)), Offset(size.width, y(t)), strokeWidth = 1.dp.toPx()) }
            val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            starts.forEach { d ->
                val sx = x(d.toEpochDays())
                drawLine(colors.accentSecondary, Offset(sx, 2.dp.toPx()), Offset(sx, size.height), strokeWidth = 1.5.dp.toPx(), pathEffect = dash)
            }
            val line = Path().apply { points.forEachIndexed { i, pt -> if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y) } }
            val area = Path().apply {
                addPath(line)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(colors.accentPrimary.copy(alpha = 0.16f), colors.accentPrimary.copy(alpha = 0f))))
            goal?.let { g -> drawLine(colors.accentSecondary, Offset(gutter, y(g.kg)), Offset(size.width, y(g.kg)), strokeWidth = 1.5.dp.toPx(), pathEffect = dash) }
            drawPath(line, colors.accentPrimary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            sessions.forEachIndexed { i, s ->
                if (s.logId == selected) {
                    drawCircle(colors.accentPrimary.copy(alpha = 0.18f), radius = 11.dp.toPx(), center = points[i])
                    drawCircle(colors.bgSurface, radius = 6.dp.toPx(), center = points[i])
                    drawCircle(colors.accentPrimary, radius = 4.5.dp.toPx(), center = points[i])
                } else {
                    drawCircle(colors.bgSurface, radius = 4.dp.toPx(), center = points[i])
                    drawCircle(colors.accentPrimary, radius = 3.dp.toPx(), center = points[i], style = Stroke(width = 2.dp.toPx()))
                }
            }
        }
        axis.ticks.forEach { t ->
            AxisLabel(BlockTexts.number(t), colors.textTertiary, 0f, y(t), centered = false, vertical = true)
        }
        goal?.let { g -> AxisLabel(if (g.mode == WeightMode.CAP) "Cap" else "Goal", colors.accentSecondary, plotLeft - with(density) { INSET.toPx() }, y(g.kg) - with(density) { 16.dp.toPx() }, centered = false) }
        val labelY = with(density) { (CHART_HEIGHT + 6.dp).toPx() }
        val blockXs = starts.map { x(it.toEpochDays()) }
        val minGap = with(density) { 44.dp.toPx() }
        listOf(points.first().x to start, points.last().x to end).distinctBy { it.second }.forEach { (lx, day) ->
            if (blockXs.none { abs(it - lx) < minGap }) AxisLabel(BlockTexts.shortDate(LocalDate.fromEpochDays(day)), colors.textTertiary, lx, labelY, centered = true)
        }
        starts.forEachIndexed { i, d -> AxisLabel(BlockTexts.shortDate(d), colors.accentSecondary, blockXs[i], labelY, centered = true) }
    }
}

/** A text of the chart placed at [x] (its center when [centered]) and [y] (its middle when [vertical]). */
@Composable
private fun AxisLabel(text: String, color: Color, x: Float, y: Float, centered: Boolean, vertical: Boolean = false) {
    Layout({ LogItText(text, LogItTheme.typography.micro, color) }) { measurables, constraints ->
        val placeable = measurables.single().measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(0, 0) {
            val px = if (centered) x - placeable.width / 2f else x
            val py = if (vertical) y - placeable.height / 2f else y
            placeable.place(px.roundToInt().coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0)), py.roundToInt())
        }
    }
}

/** The value axis: round bounds and up to five ticks (Figma: 60, 70, 80, 90). */
internal data class ChartAxis(val min: Double, val max: Double, val ticks: List<Double>) {
    companion object {
        private val STEPS = listOf(0.5, 1.0, 2.0, 2.5, 5.0, 10.0, 20.0, 25.0, 50.0, 100.0, 200.0, 250.0, 500.0, 1000.0)

        fun of(low: Double, high: Double): ChartAxis {
            val step = STEPS.firstOrNull { st -> floor(low / st) * st + 4 * st >= high && high > floor(low / st) * st } ?: STEPS.last()
            val min = floor(low / step) * step
            val max = (ceil(high / step) * step).let { if (it <= min) min + step else it }
            val ticks = generateSequence(min) { it + step }.takeWhile { it <= max + step / 1000 }.toList()
            return ChartAxis(min, max, ticks)
        }
    }
}

private val CHART_HEIGHT = 150.dp
private val GUTTER = 30.dp
private val INSET = 10.dp
