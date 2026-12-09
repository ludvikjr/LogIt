package com.logit.app.progress

import com.logit.app.designsystem.components.LoadingIndicator
import com.logit.app.resources.ic_upload_20
import com.logit.app.designsystem.components.RoundIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.block.BlockTexts
import com.logit.app.designsystem.components.Avatar
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.CompletionRing
import com.logit.app.designsystem.components.ContentSectionTitle
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.SectionHeader
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.drawHeroGlow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.plan.LoadError
import com.logit.app.resources.Res
import com.logit.app.resources.ic_chart_22
import com.logit.app.resources.ic_check_16
import com.logit.app.resources.ic_check_20
import com.logit.app.resources.ic_dumbbell_16
import com.logit.app.resources.ic_flame_18
import com.logit.app.resources.ic_heart_22
import com.logit.app.resources.ic_message_20
import com.logit.app.resources.ic_sparkle_22
import com.logit.app.resources.ic_swap_20
import com.logit.app.resources.ic_target_16
import com.logit.app.resources.ic_trending_up_16
import com.logit.app.resources.ic_trophy_40
import com.logit.app.resources.ic_video_18
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.DrawableResource

/** Texts of the history screens (Figma 131:9679, 202:12288, 148:10875; 008 spec UI Reference). */
object ProgressTexts {
    const val LOAD_FAILED = "Can't load the overview. Check your connection and try again."
    const val NO_RESULTS = "No results yet"
    const val CLIENT_EMPTY = "Your progress shows up here once you finish your first block."
    const val COACH_EMPTY = "Results show up here once your clients have workouts planned this month."
    const val WEEK_IN_PROGRESS = "This week is still in progress."
}

private val BLOCK_ICONS = listOf(Res.drawable.ic_trophy_40, Res.drawable.ic_heart_22, Res.drawable.ic_sparkle_22)

/** The icon of the [index]-th finished block, alternating as in Figma (131:9679, 421:16312). */
fun finishedBlockIcon(index: Int) = BLOCK_ICONS[index % BLOCK_ICONS.size]

private fun today() = Clock.System.todayIn(TimeZone.currentSystemDefault())

/** A tab content column like the Workouts tab (005). */
@Composable
private fun TabColumn(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        content = content,
    )
}

@Composable
private fun TabHeading(overline: String, title: String) {
    val colors = LogItTheme.colors
    Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LogItText(overline.uppercase(), LogItTheme.typography.overline, colors.accentPrimary)
        LogItText(title, LogItTheme.typography.displayL, colors.textPrimary)
    }
}

/** "No results yet" (Figma 384:15337, 384:15431; 2a). */
@Composable
fun NoResults(text: String) {
    val colors = LogItTheme.colors
    Column(Modifier.fillMaxWidth().padding(top = 96.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IconTile(Res.drawable.ic_chart_22, colors.accentPrimary, colors.accentPrimarySoft, 44.dp, 20.dp, 14.dp)
        Box(Modifier.size(4.dp))
        LogItText(ProgressTexts.NO_RESULTS, LogItTheme.typography.title1, colors.textPrimary, textAlign = TextAlign.Center)
        LogItText(text, LogItTheme.typography.caption, colors.textSecondary, Modifier.padding(horizontal = 40.dp), TextAlign.Center)
    }
}

// ---------------------------------------------------------------------------------------------
// Client – Progress (Figma 131:9679, 384:15337; FR-001 – FR-004)

@Composable
fun ProgressScreen(viewModel: ClientProgressViewModel, onOpenBlock: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    val progress = state.value
    TabColumn {
        TabHeading(progress?.since?.let { HistoryRules.since(it) } ?: "Your results", "Progress")
        if (progress == null) {
            if (state.failed) LoadError(ProgressTexts.LOAD_FAILED, viewModel::refresh) else LoadingIndicator()
            return@TabColumn
        }
        if (progress.blocks.isEmpty()) {
            NoResults(ProgressTexts.CLIENT_EMPTY)
            return@TabColumn
        }
        HeroCard {
            LogItText("All completed plans".uppercase(), LogItTheme.typography.overline, colors.accentSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroTile(Res.drawable.ic_dumbbell_16, "${progress.workoutsDone}", "workouts done", Modifier.weight(1f))
                HeroTile(Res.drawable.ic_trophy_40, "${progress.blocksFinished}", "blocks finished", Modifier.weight(1f))
                HeroTile(Res.drawable.ic_target_16, "${progress.averageCompletion}%", "avg. completion", Modifier.weight(1f))
            }
        }
        ContentSectionTitle("Completed plans")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            progress.blocks.forEachIndexed { i, b -> FinishedBlockCard(b, BLOCK_ICONS[i % BLOCK_ICONS.size]) { onOpenBlock(b.id) } }
        }
    }
}

/** The dark totals card (Figma 131:9689, 202:12314). */
@Composable
private fun HeroCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val colors = LogItTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.bgHero)
            .drawBehind { drawHeroGlow(colors.accentPrimary, Offset(40.dp.toPx(), 160.dp.toPx()), 150.dp.toPx()) }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

@Composable
private fun HeroTile(icon: DrawableResource, value: String, label: String, modifier: Modifier) {
    val colors = LogItTheme.colors
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(colors.textOnHero.copy(alpha = 0.08f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IconTile(icon, colors.textOnSecondary, colors.accentSecondary, 32.dp, 16.dp, 10.dp)
        LogItText(value, LogItTheme.typography.numberM, colors.textOnHero)
        LogItText(label, LogItTheme.typography.caption, colors.textOnHeroMuted)
    }
}

/** A finished block (Figma 131:9724): icon, name, dates, percent, bar and "N of M workouts completed". */
@Composable
fun FinishedBlockCard(block: FinishedBlock, icon: DrawableResource, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    val pct = HistoryRules.percent(block.done, block.planned)
    LogItCard(verticalPadding = 16.dp, modifier = Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, 48.dp, 24.dp, 16.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LogItText(block.name, LogItTheme.typography.bodyStrong, colors.textPrimary)
                    LogItText("${BlockTexts.dateRange(block.startDate, block.endDate)} · ${BlockTexts.weeks(block.weeks)}", LogItTheme.typography.caption, colors.textSecondary)
                }
                LogItText("$pct%", LogItTheme.typography.numberM, colors.accentPrimary)
            }
            Bar(pct / 100f, colors.accentPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                LogItIcon(Res.drawable.ic_check_16, colors.accentPrimary, Modifier.size(16.dp))
                LogItText("${block.done} of ${block.planned} workouts completed", LogItTheme.typography.caption, colors.textSecondary)
            }
        }
    }
}

@Composable
private fun Bar(fraction: Float, color: Color) {
    val colors = LogItTheme.colors
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(colors.bgInset)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
    }
}

// ---------------------------------------------------------------------------------------------
// Coach – Progress (Figma 202:12288, 384:15431; FR-013 – FR-020)

@Composable
fun CoachProgressScreen(viewModel: CoachProgressViewModel, onOpenClient: (String) -> Unit, onExport: () -> Unit = {}) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    val p = state.value
    val monthName = p?.month?.let { m -> MONTHS.getOrNull((m.substringAfter('-').toIntOrNull() ?: 1) - 1) }.orEmpty()
    TabColumn {
        // 011 FR-011: the export icon next to the title (Figma 202:12288).
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { TabHeading("Your clients · $monthName".trimEnd(' ', '·'), "Progress") }
            RoundIconButton(Res.drawable.ic_upload_20, onClick = onExport)
        }
        if (p == null) {
            if (state.failed) LoadError(ProgressTexts.LOAD_FAILED, viewModel::refresh) else LoadingIndicator()
            return@TabColumn
        }
        if (p.planned == 0) {
            NoResults(ProgressTexts.COACH_EMPTY)
            return@TabColumn
        }
        val pct = HistoryRules.percent(p.done, p.planned)
        HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LogItText("Workouts done".uppercase(), LogItTheme.typography.overline, colors.accentSecondary)
                    LogItText("$pct%", LogItTheme.typography.displayNumber, colors.textOnHero)
                    LogItText("${p.done} of ${p.planned} planned workouts this month", LogItTheme.typography.caption, colors.textOnHeroMuted)
                }
                CompletionRing(pct / 100f, "", colors.textOnHero.copy(alpha = 0.12f), colors.accentSecondary, colors.textOnHero, 72.dp, 10.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroStat("${p.activeClients}", "Active clients", Modifier.weight(1f))
                HeroStat("${p.videosReviewed}", "Videos reviewed", Modifier.weight(1f))
                HeroStat("${p.newRecords}", "New PRs", Modifier.weight(1f))
            }
        }
        LogItCard(verticalPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row { LogItText("Workouts per week", LogItTheme.typography.bodyStrong, colors.textPrimary, Modifier.weight(1f)); LogItText("All clients", LogItTheme.typography.caption, colors.textTertiary) }
                WeeklyBars(p.weeks)
                if (p.weeks.lastOrNull()?.current == true) LogItText(ProgressTexts.WEEK_IN_PROGRESS, LogItTheme.typography.caption, colors.textTertiary)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Completion by client")
            LogItCard {
                p.clients.forEachIndexed { i, c ->
                    if (i > 0) LogItDivider()
                    ClientCompletionRow(c, i) { onOpenClient(c.clientId) }
                }
            }
        }
        if (p.records.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Personal records this month")
                LogItCard {
                    p.records.forEachIndexed { i, r ->
                        if (i > 0) LogItDivider()
                        RecordRow(r)
                    }
                }
            }
        }
    }
}

private val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

@Composable
private fun HeroStat(value: String, label: String, modifier: Modifier) {
    val colors = LogItTheme.colors
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(colors.textOnHero.copy(alpha = 0.08f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        LogItText(value, LogItTheme.typography.numberM, colors.textOnHero)
        LogItText(label, LogItTheme.typography.caption, colors.textOnHeroMuted)
    }
}

/** Workouts of all clients in the last six weeks (Figma 202:12335). */
@Composable
private fun WeeklyBars(weeks: List<WeekBar>) {
    val colors = LogItTheme.colors
    val max = (weeks.maxOfOrNull { it.workouts } ?: 0).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        weeks.forEach { w ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom)) {
                LogItText("${w.workouts}", LogItTheme.typography.micro, if (w.current) colors.accentPrimary else colors.textSecondary)
                // The week in progress is a light bar with a dashed outline (Figma 202:12288).
                Box(
                    Modifier.fillMaxWidth().height((80f * w.workouts / max).coerceAtLeast(4f).dp).clip(RoundedCornerShape(8.dp))
                        .background(if (w.current) colors.accentPrimarySoft else colors.accentPrimary)
                        .then(if (w.current) Modifier.drawBehind { dashedOutline(colors.accentPrimary) } else Modifier),
                )
                LogItText(BlockTexts.shortDate(w.start), LogItTheme.typography.micro, if (w.current) colors.accentPrimary else colors.textTertiary)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.dashedOutline(color: androidx.compose.ui.graphics.Color) {
    val stroke = 1.5.dp.toPx()
    drawRoundRect(
        color,
        topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
        size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx() - stroke / 2),
        style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
    )
}

/** A client of "Completion by client" (Figma 202:12431): bar colors of FR-016. */
@Composable
private fun ClientCompletionRow(c: ClientCompletion, index: Int, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    val pct = HistoryRules.percent(c.done, c.planned)
    val color = when {
        pct >= 80 -> colors.accentPrimary
        pct >= 50 -> colors.statusWarning
        else -> colors.statusDanger
    }
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(c.firstName.take(1), listOf(colors.accentPrimary, colors.accentSecondary, colors.accentTertiary)[index % 3], colors.textOnAccent, size = 36.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    LogItText("${c.firstName} ${c.lastName}", LogItTheme.typography.bodyStrong, colors.textPrimary)
                    LogItText("${c.done} of ${c.planned} workouts · ${BlockTexts.weeks(c.weeks)}", LogItTheme.typography.caption, colors.textSecondary)
                }
                LogItText("$pct%", LogItTheme.typography.bodyStrong, color)
            }
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(colors.bgInset)) {
                Box(Modifier.fillMaxWidth(pct / 100f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
            }
        }
    }
}

/** A record of the month (Figma 202:12485): client, "{exercise} · 85 kg × 5", "+5 kg". */
@Composable
private fun RecordRow(r: PersonalRecord) {
    val colors = LogItTheme.colors
    val top = r.weightKg?.let { "${BlockTexts.number(it)} kg × ${BlockTexts.number(r.amount)}" } ?: HistoryRules.amount(r.amount, r.unit)
    val gain = r.gain?.let { g -> if (r.weightKg != null) "+${BlockTexts.number(g)} kg" else "+${HistoryRules.amount(g, r.unit)}" }
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(Res.drawable.ic_trophy_40, colors.accentSecondary, colors.accentSecondarySoft, 36.dp, 18.dp, 11.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(r.clientFirstName, LogItTheme.typography.bodyStrong, colors.textPrimary)
            LogItText("${r.exerciseName} · $top", LogItTheme.typography.caption, colors.textSecondary)
        }
        gain?.let { StatusChip(it, colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_trending_up_16) }
    }
}

// ---------------------------------------------------------------------------------------------
// Coach – recent activity (Figma 148:10660, 148:10875, 384:16366; FR-021 – FR-026)

@Composable
private fun ActivityRow(e: ActivityEntry, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    val (icon, tint, bg) = when (e.type) {
        "COMMENTED" -> Triple(Res.drawable.ic_message_20, colors.accentSecondary, colors.accentSecondarySoft)
        "UPLOADED" -> Triple(Res.drawable.ic_video_18, colors.accentPrimary, colors.accentPrimarySoft)
        "RATED" -> Triple(Res.drawable.ic_flame_18, colors.accentTertiary, colors.accentTertiarySoft)
        "SWAPPED" -> Triple(Res.drawable.ic_swap_20, colors.accentTertiary, colors.accentTertiarySoft)
        else -> Triple(Res.drawable.ic_check_20, colors.accentPrimary, colors.accentPrimarySoft)
    }
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tint, bg, 36.dp, 18.dp, 11.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(HistoryRules.title(e), LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText(HistoryRules.caption(e, today()), LogItTheme.typography.caption, colors.textSecondary)
            }
        }
        e.comment?.let {
            Box(Modifier.padding(start = 48.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.bgInset).padding(horizontal = 12.dp, vertical = 10.dp)) {
                LogItText("“$it”", LogItTheme.typography.caption, colors.textPrimary)
            }
        }
    }
}

/** "Recent activity" on the coach's home with four items; hidden without activity (FR-021, FR-026). */
@Composable
fun RecentActivityCard(viewModel: ActivityFeedViewModel, onOpenAll: () -> Unit, onOpenItem: (ActivityEntry) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val activity = state.value ?: return
    if (activity.items.isEmpty()) return
    val colors = LogItTheme.colors
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        LogItText("Recent activity", LogItTheme.typography.title1, colors.textPrimary, Modifier.weight(1f))
        LogItText("See all", LogItTheme.typography.captionStrong, colors.accentPrimary, Modifier.clickable(role = Role.Button, onClick = onOpenAll))
    }
    // Each recent activity is its own card on the home screen (Figma 148:10660).
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        activity.items.forEach { e -> LogItCard { ActivityRow(e) { onOpenItem(e) } } }
    }
    if (activity.total > activity.items.size) {
        LogItButton("Show all activity (${activity.total})", onOpenAll, style = ButtonStyle.Secondary)
    }
}

/** "Activity": all activities of the last 30 days grouped by period (FR-023). */
@Composable
fun AllActivityScreen(viewModel: ActivityFeedViewModel, onBack: () -> Unit, onOpenItem: (ActivityEntry) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    LogItScreen(spacing = 12.dp) {
        LogItTopBar("Activity", onBack)
        val activity = state.value
        if (activity == null) {
            if (state.failed) LoadError(ProgressTexts.LOAD_FAILED, viewModel::refresh) else LoadingIndicator()
            return@LogItScreen
        }
        val today = today()
        activity.items.groupBy { HistoryRules.group(it.at, today) }.entries.sortedBy { it.key.ordinal }.forEach { (group, items) ->
            SectionHeader(group.title)
            LogItCard {
                items.forEachIndexed { i, e ->
                    if (i > 0) LogItDivider()
                    ActivityRow(e) { onOpenItem(e) }
                }
            }
        }
    }
}
