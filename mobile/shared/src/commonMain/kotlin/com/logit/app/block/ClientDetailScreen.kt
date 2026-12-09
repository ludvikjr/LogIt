package com.logit.app.block

import com.logit.app.designsystem.components.LoadingIndicator
import com.logit.app.resources.ic_upload_20
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_trophy_40
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.ContentSectionTitle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.logit.app.core.network.ApiResult
import com.logit.app.designsystem.components.Avatar
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.IconTile
import com.logit.app.plan.PlanTexts
import com.logit.app.plan.RowTrailing
import com.logit.app.plan.WorkoutRow
import com.logit.app.plan.WorkoutSummary
import com.logit.app.resources.ic_calendar_20
import com.logit.app.designsystem.components.NextBlockCard
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.drawHeroGlow
import com.logit.app.designsystem.components.initialsOf
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.progress.finishedBlockIcon
import com.logit.app.resources.Res
import com.logit.app.resources.ic_calendar_14
import com.logit.app.resources.ic_chevron_right_17
import com.logit.app.resources.ic_flame_14
import com.logit.app.resources.ic_plus_20
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.logit.app.profile.ClientDetailsTexts
import com.logit.app.profile.ProfileRow
import com.logit.app.resources.ic_user_20

data class ClientDetailState(val loading: Boolean = true, val failed: Boolean = false, val detail: ClientDetail? = null)

/** Client detail (FR-001); reloaded whenever the screen is shown again, e.g. after saving a block. */
class ClientDetailViewModel(private val api: BlockApi, private val clientId: String) : ViewModel() {
    private val _state = MutableStateFlow(ClientDetailState())
    val state: StateFlow<ClientDetailState> = _state.asStateFlow()

    fun refresh() {
        _state.update { it.copy(loading = it.detail == null, failed = false) }
        viewModelScope.launch {
            when (val result = api.clientDetail(clientId)) {
                is ApiResult.Success -> _state.value = ClientDetailState(loading = false, detail = result.value)
                else -> _state.update { it.copy(loading = false, failed = true) }
            }
        }
    }
}

/**
 * Coach – Client detail (Figma 421:16312, 333:13264, 333:13415): header, the current block card
 * (or "No block planned"), "This week" with logging on behalf of the client (006 FR-037), the next
 * block card, past blocks (008), "New block" and the export button (011 FR-001), and the row
 * "Details" with the client's age, height and weight (Figma 421:16312, 012 FR-005). Messages are not
 * implemented.
 */
@Composable
fun ClientDetailScreen(
    viewModel: ClientDetailViewModel,
    onBack: () -> Unit,
    onOpenBlock: (String) -> Unit,
    onNewBlock: (ClientDetail) -> Unit,
    onLog: (ClientDetail, String) -> Unit = { _, _ -> },
    onOpenLog: (String) -> Unit = {},
    onOpenReview: (String) -> Unit = onOpenLog,
    onOpenPastBlock: (String) -> Unit = {},
    onExport: (() -> Unit)? = null,
    onOpenDetails: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LogItTheme.colors
    val detail = state.detail
    LogItScreen(spacing = 16.dp) {
        LogItTopBar("Client", onBack)
        if (state.failed) FieldMessage(BlockTexts.CLIENT_FAILED, isError = true)
        if (detail == null) {
            if (!state.failed) LoadingIndicator()
            return@LogItScreen
        }
        val plan = detail.plan
        val current = plan.currentBlock
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(colors.accentSecondary).padding(3.dp)) {
                Avatar(
                    initialsOf(detail.firstName, if (detail.self) "" else detail.lastName),
                    if (detail.self) colors.accentSecondary else colors.accentPrimary,
                    colors.textOnAccent,
                    size = 58.dp,
                    textStyle = LogItTheme.typography.title1,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(if (detail.self) "${detail.firstName} (you)" else detail.firstName, LogItTheme.typography.displayL, colors.textPrimary)
                LogItText(
                    current?.let { "${it.name} · Week ${it.currentWeek} of ${it.weeks}" } ?: "No block planned",
                    LogItTheme.typography.caption,
                    colors.textSecondary,
                )
            }
            // 011 FR-001: "Export results" for an active client with logged workouts (Figma 421:16312).
            if (onExport != null && !detail.self) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(colors.accentPrimarySoft)
                        .clickable(role = Role.Button, onClick = onExport)
                        .semantics { contentDescription = "Export results" },
                    contentAlignment = Alignment.Center,
                ) {
                    LogItIcon(Res.drawable.ic_upload_20, colors.accentPrimary, Modifier.size(20.dp))
                }
            }
        }
        // 012 FR-005: not shown for the own training, which has no details.
        detail.details?.let { details ->
            LogItCard {
                ProfileRow(Res.drawable.ic_user_20, "Details", ClientDetailsTexts.summary(details, ClientDetailsTexts.today()), onClick = onOpenDetails)
            }
        }
        if (current != null) {
            CurrentBlockCard(current) { onOpenBlock(current.id) }
            detail.thisWeek?.let { ThisWeekCard(it, detail.firstName.takeUnless { detail.self }, onLog = { w -> onLog(detail, w) }, onOpenLog = onOpenLog, onOpenReview = onOpenReview) }
        } else {
            NoBlockCard(detail.firstName)
        }
        plan.nextBlock?.let { next ->
            NextBlockCard(next.name, "Starts ${BlockTexts.shortDate(next.startDate)} · ${BlockTexts.weeks(next.weeks)}") { onOpenBlock(next.id) }
        }
        // 008 FR-018: finished blocks (Figma 421:16312).
        if (detail.pastBlocks.isNotEmpty()) {
            ContentSectionTitle("Past blocks")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                detail.pastBlocks.forEachIndexed { i, b ->
                    LogItCard(Modifier.clickable(role = Role.Button) { onOpenPastBlock(b.id) }) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconTile(finishedBlockIcon(i), colors.accentPrimary, colors.accentPrimarySoft, 40.dp, 20.dp, 12.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                LogItText(b.name, LogItTheme.typography.bodyStrong, colors.textPrimary)
                                LogItText("${BlockTexts.dateRange(b.startDate, b.endDate)} · ${b.done} of ${b.planned} workouts", LogItTheme.typography.caption, colors.textSecondary)
                            }
                            LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        LogItButton("New block", { onNewBlock(detail) }, icon = Res.drawable.ic_plus_20)
    }
}

/** "Current block" hero card on `accent/primary` with the weeks progress (Figma 150:11064). */
@Composable
private fun CurrentBlockCard(block: BlockSummary, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.accentPrimary)
            .drawBehind { drawHeroGlow(colors.textOnAccent.copy(alpha = 0.5f), Offset(size.width - 40.dp.toPx(), 0f), 160.dp.toPx()) }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip("Current block", colors.textOnAccent.copy(alpha = 0.18f), colors.textOnAccent, Res.drawable.ic_flame_14)
            Box(Modifier.weight(1f))
            Box(Modifier.size(32.dp).clip(CircleShape).background(colors.textOnAccent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                LogItIcon(Res.drawable.ic_chevron_right_17, colors.textOnAccent, Modifier.size(17.dp))
            }
        }
        LogItText(block.name, LogItTheme.typography.title1, colors.textOnAccent)
        LogItText(
            "Week ${block.currentWeek} of ${block.weeks} · ${BlockTexts.dateRange(block.startDate, block.endDate)}",
            LogItTheme.typography.caption,
            colors.textOnAccent.copy(alpha = 0.8f),
        )
        WeeksProgress(block.weeks, block.currentWeek ?: 0)
    }
}

/**
 * Weeks of a block as segments (Figma 421:16312): past weeks in `accent/secondary`, the current week
 * at 45 %, later weeks faint. The segments show the elapsed weeks; the current week's completed
 * workouts are shown in "This week", not in the segments.
 */
@Composable
fun WeeksProgress(weeks: Int, current: Int, modifier: Modifier = Modifier) {
    val colors = LogItTheme.colors
    Row(modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(weeks) { i ->
            val week = i + 1
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        when {
                            week < current -> colors.accentSecondary
                            week == current -> colors.accentSecondary.copy(alpha = 0.45f)
                            else -> colors.textOnAccent.copy(alpha = 0.25f)
                        },
                    ),
            )
        }
    }
}

/** "No block planned" (Figma 333:13264). */
@Composable
private fun NoBlockCard(firstName: String) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgHero)
            .drawBehind { drawHeroGlow(colors.accentPrimary, Offset(size.width - 61.dp.toPx(), 20.dp.toPx()), 170.dp.toPx()) }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LogItText("CURRENT BLOCK", LogItTheme.typography.overline, colors.accentSecondary)
        LogItText("No block planned", LogItTheme.typography.title1, colors.textOnHero)
        LogItText("Create a block to give $firstName a plan.", LogItTheme.typography.caption, colors.textOnHeroMuted)
    }
}

/**
 * "This week" of the client detail (Figma 421:16312; 006 FR-037): the week's workouts with "Completed
 * {date}" or "Not done yet" and "Log" to log a workout on the client's behalf (UC04 1a).
 */
@Composable
private fun ThisWeekCard(week: ThisWeek, clientName: String?, onLog: (String) -> Unit, onOpenLog: (String) -> Unit, onOpenReview: (String) -> Unit) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 8.dp) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(Res.drawable.ic_calendar_20, colors.accentPrimary, colors.accentPrimarySoft, 40.dp, 20.dp, 12.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText("This week", LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText(PlanTexts.range(week.startDate, week.endDate), LogItTheme.typography.caption, colors.textSecondary)
            }
            LogItText("${week.done} of ${week.planned}", LogItTheme.typography.bodyStrong, colors.textPrimary)
        }
        week.workouts.forEach { w ->
            val summary = WorkoutSummary(w.id, w.name, w.position, null, 0, 0)
            val logId = w.logId
            val completedOn = w.completedOn
            if (logId != null && completedOn != null) {
                // A workout awaiting review or reviewed opens its review (007 FR-029).
                WorkoutRow(summary, "Completed ${BlockTexts.shortDate(completedOn)}", colors.accentPrimary, RowTrailing.Done) {
                    if (w.hasReview) onOpenReview(logId) else onOpenLog(logId)
                }
            } else {
                WorkoutRow(summary, "Not done yet", colors.textSecondary, RowTrailing.Start, actionText = "Log") { onLog(w.id) }
            }
        }
        if (week.workouts.any { it.logId == null }) {
            LogItText(
                clientName?.let { "Tap a workout to log it for $it, e.g. when you trained together." } ?: "Tap a workout to log it.",
                LogItTheme.typography.caption,
                colors.textTertiary,
                Modifier.padding(vertical = 8.dp),
            )
        }
    }
}
