package com.logit.app.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.designsystem.components.ContentSectionTitle
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.InfoBanner
import com.logit.app.designsystem.components.BannerTone
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.NextBlockCard
import com.logit.app.designsystem.components.OwnPlanCard
import com.logit.app.designsystem.components.PlanHeroCard
import com.logit.app.designsystem.components.initialsOf
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_alert_18

/**
 * Plan content of the home screen for a client and for a coach in client mode (Figma 128:9299,
 * 184:12152, 345:13681, 345:13725, 345:13764; FR-003 – FR-008, FR-022, FR-023, FR-025). The plan is
 * reloaded every time the home screen is shown (FR-007). "Recent activity" and the bell belong to
 * other use cases.
 */
@Composable
fun PlanHome(viewModel: PlanViewModel, clientMode: Boolean, onOpenBlock: (String) -> Unit, onOpenWorkout: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val plan = state.value
    if (plan == null) {
        if (state.failed) LoadError(PlanTexts.PLAN_FAILED, viewModel::refresh)
        return
    }
    if (state.failed) FieldMessage(PlanTexts.PLAN_FAILED, isError = true)
    val current = plan.currentBlock
    val next = plan.nextBlock
    when {
        current != null -> ThisWeekCard(current, plan.today, onOpenWorkout)
        next != null -> NextBlockHero(next) { onOpenBlock(next.id) }
        clientMode -> OwnPlanCard()
        else -> PlanHeroCard("Your plan", PlanTexts.NO_BLOCK_TITLE, PlanTexts.NO_BLOCK_TEXT)
    }
}

@Composable
private fun NextBlockHero(block: ClientBlock, onClick: () -> Unit) {
    PlanHeroCard("Next block", block.name, PlanTexts.startsWithLength(block.startDate, block.weeks), onClick = onClick)
}

/**
 * The Workouts tab (Figma 131:9538, 345:13809, 345:13917, 345:14027; FR-009, FR-022, FR-023): the
 * current block and a planned next block. The calendar button and "Past blocks" belong to other
 * use cases.
 */
@Composable
fun WorkoutsTab(viewModel: PlanViewModel, clientMode: Boolean, onOpenBlock: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LogItText("Your training".uppercase(), LogItTheme.typography.overline, colors.accentPrimary)
            LogItText("Workouts", LogItTheme.typography.displayL, colors.textPrimary)
        }
        val plan = state.value
        if (plan == null) {
            if (state.failed) LoadError(PlanTexts.PLAN_FAILED, viewModel::refresh)
            return@Column
        }
        if (state.failed) FieldMessage(PlanTexts.PLAN_FAILED, isError = true)
        val current = plan.currentBlock
        val next = plan.nextBlock
        when {
            current != null -> {
                CurrentBlockCard(current) { onOpenBlock(current.id) }
                next?.let { NextBlockCard(it.name, PlanTexts.startsWithLength(it.startDate, it.weeks)) { onOpenBlock(it.id) } }
            }
            next != null -> NextBlockHero(next) { onOpenBlock(next.id) }
            clientMode -> OwnPlanCard()
            else -> PlanHeroCard("Your plan", PlanTexts.NO_BLOCK_TITLE, PlanTexts.NO_BLOCK_TEXT)
        }
    }
}

/**
 * Block detail of the current or next block (Figma 132:9538, 132:9719, 345:14691; FR-010 – FR-013,
 * FR-023a). Reloaded every time it is shown.
 */
@Composable
fun ClientBlockScreen(viewModel: ClientBlockViewModel, onBack: () -> Unit, onOpenWorkout: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val colors = LogItTheme.colors
    val expanded = remember { mutableStateMapOf<Int, Boolean>() }
    val block = state.value
    LogItScreen(spacing = 18.dp) {
        LogItTopBar(block?.name.orEmpty(), onBack)
        if (block == null) {
            if (state.failed) LoadError(PlanTexts.PLAN_FAILED, viewModel::refresh)
            return@LogItScreen
        }
        if (state.failed) FieldMessage(PlanTexts.PLAN_FAILED, isError = true)
        if (block.status == BlockStatus.UPCOMING) {
            BlockHeader(block, PlanTexts.starts(block.startDate), showProgress = false)
            val first = block.weekOverview.firstOrNull()
            WeekCard("First week", "Week 1 · ${first?.let { PlanTexts.range(it.startDate, it.endDate) }.orEmpty()}", completion = null) {
                block.workouts.forEach { w ->
                    WorkoutRow(w, PlanTexts.counts(w), colors.textSecondary, RowTrailing.Chevron) { onOpenWorkout(w.id) }
                }
            }
            return@LogItScreen
        }
        BlockHeader(block, PlanTexts.weekOf(block.currentWeek ?: 1, block.weeks), showProgress = true)
        val week = PlanRules.currentWeek(block)
        WeekCard(
            "Current week",
            "Week ${block.currentWeek ?: 1} · ${week?.let { PlanTexts.range(it.startDate, it.endDate) }.orEmpty()}",
            completion = PlanRules.completion(block),
        ) {
            block.workouts.forEach { w ->
                if (w.doneThisWeek) {
                    // The date of completion comes with UC04 (spec, Out of Scope).
                    WorkoutRow(w, "Completed", colors.accentPrimary, RowTrailing.Done, onClick = null)
                } else {
                    WorkoutRow(w, PlanTexts.counts(w), colors.textSecondary, RowTrailing.Start) { onOpenWorkout(w.id) }
                }
            }
        }
        val past = PlanRules.pastWeeks(block)
        if (past.isNotEmpty()) {
            ContentSectionTitle("Past weeks")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                past.forEach { wk ->
                    PastWeekCard(wk, block.workouts, expanded[wk.number] == true) { expanded[wk.number] = expanded[wk.number] != true }
                }
            }
            ClosedNote(PlanTexts.PAST_WEEKS_CLOSED)
        }
    }
}

/**
 * Workout preview (Figma 261:12903, 345:14855, 345:15102; FR-014 – FR-021, FR-023b, FR-024). The
 * progress icon (UC06), "Start workout" (UC04) and the "more" button are not part of UC03.
 */
@Composable
fun WorkoutPreviewScreen(viewModel: WorkoutPreviewViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val workout = state.value
    LogItScreen(spacing = 16.dp) {
        LogItTopBar(workout?.name.orEmpty(), onBack)
        if (workout == null) {
            if (state.failed) LoadError(PlanTexts.WORKOUT_FAILED, viewModel::refresh)
            return@LogItScreen
        }
        PreviewHero(workout)
        InfoBanner(PlanTexts.VIEW_ONLY, Res.drawable.ic_alert_18, tone = BannerTone.PRIMARY)
        ContentSectionTitle("Exercises")
        val initial = initialsOf(workout.coach.firstName, "")
        PlanRules.previewGroups(workout).forEach { PreviewCard(it, initial) }
    }
}
