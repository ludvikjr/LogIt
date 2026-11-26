package com.logit.app.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.block.Attention
import com.logit.app.block.BlockTexts
import com.logit.app.designsystem.components.ActionChip
import com.logit.app.designsystem.components.DividedItems
import com.logit.app.designsystem.components.ListSection
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.PersonRow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_plus_14

/** One row of "Needs attention" (004 FR-040, FR-040a). */
data class AttentionRow(val clientId: String, val name: String, val caption: String, val workoutsLeft: Int) {
    /** 2 or fewer workouts left are urgent (`status/danger`), 3–4 soon (`status/warning`). */
    val urgent: Boolean get() = workoutsLeft <= 2
}

/** Active clients whose block has ended or is ending without a next block; never the coach's own training. */
fun attentionRows(active: List<ActiveClient>): List<AttentionRow> = active.mapNotNull { client ->
    val plan = client.plan ?: return@mapNotNull null
    val name = "${client.firstName} ${client.lastName}"
    when (plan.attention) {
        Attention.ENDED -> AttentionRow(
            client.clientId, name,
            "Block ended ${plan.latestBlock?.let { BlockTexts.shortDate(it.endDate) }.orEmpty()} · nothing planned", 0,
        )
        Attention.ENDING -> plan.currentBlock?.let { block ->
            val ends = BlockTexts.shortDate(block.endDate)
            AttentionRow(
                client.clientId, name,
                if (block.currentWeek == block.weeks) "Last week · block ends $ends" else "Block ends $ends",
                block.workoutsLeft ?: 0,
            )
        }
        else -> null
    }
}.sortedBy { it.workoutsLeft }

/**
 * "Needs attention" on the coach home (Figma 148:10660, 004 US6): clients with 4 or fewer workouts
 * left or an ended block, the "N left" badge and "Create plan". Nothing is shown without such clients.
 */
@Composable
fun NeedsAttention(viewModel: ClientsViewModel, onCreatePlan: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LogItTheme.colors
    val rows = attentionRows(state.active)
    if (rows.isEmpty()) return
    ListSection("Needs attention", footnote = "Clients with 4 or fewer workouts left in their block.") {
        DividedItems(rows) { row ->
            PersonRow(
                name = row.name,
                caption = row.caption,
                avatar = { WorkoutsLeftBadge(row) },
                onClick = { onCreatePlan(row.clientId) },
            ) {
                ActionChip("Create plan", Res.drawable.ic_plus_14, onClick = { onCreatePlan(row.clientId) }, primary = true)
            }
        }
    }
}

@Composable
private fun WorkoutsLeftBadge(row: AttentionRow) {
    val colors = LogItTheme.colors
    val (background, content) = if (row.urgent) colors.statusDangerSoft to colors.statusDanger else colors.statusWarningSoft to colors.statusWarning
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-2).dp)) {
            LogItText(row.workoutsLeft.toString(), LogItTheme.typography.numberM, content)
            LogItText("left", LogItTheme.typography.micro, content)
        }
    }
}
