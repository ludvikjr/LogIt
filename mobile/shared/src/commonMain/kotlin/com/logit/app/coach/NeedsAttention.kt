package com.logit.app.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.block.Attention
import com.logit.app.block.BlockTexts
import com.logit.app.designsystem.components.ActionChip
import com.logit.app.designsystem.components.DividedItems
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.ListSection
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.PersonRow
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.drawHeroGlow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_alert_26
import com.logit.app.resources.ic_clock_14
import com.logit.app.resources.ic_mail_14
import com.logit.app.resources.ic_plus_14
import com.logit.app.resources.ic_trophy_14

/** Why a client needs attention (004 FR-040): the block ended, it is in its last week, or few workouts are left. */
enum class AttentionKind { ENDED, LAST_WEEK, ENDING }

/** One row of "Needs attention" (004 FR-040, FR-040a). */
data class AttentionRow(val clientId: String, val name: String, val caption: String, val workoutsLeft: Int, val kind: AttentionKind = AttentionKind.ENDING) {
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
            AttentionKind.ENDED,
        )
        Attention.ENDING -> plan.currentBlock?.let { block ->
            val ends = BlockTexts.shortDate(block.endDate)
            val lastWeek = block.currentWeek == block.weeks
            AttentionRow(
                client.clientId, name,
                if (lastWeek) "Last week · block ends $ends" else "Block ends $ends",
                block.workoutsLeft ?: 0,
                if (lastWeek) AttentionKind.LAST_WEEK else AttentionKind.ENDING,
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

/** The numbers of the "Needs attention" hero (009 FR-013). */
data class AttentionSummary(val clients: Int, val blocksEnded: Int, val endingThisWeek: Int, val invitesExpired: Int)

/** Clients listed under "Needs attention" plus the invite requests; null when nothing needs attention (FR-014). */
fun attentionSummary(rows: List<AttentionRow>, requests: Int): AttentionSummary? =
    AttentionSummary(
        clients = rows.size + requests,
        blocksEnded = rows.count { it.kind == AttentionKind.ENDED },
        endingThisWeek = rows.count { it.kind == AttentionKind.LAST_WEEK },
        invitesExpired = requests,
    ).takeIf { it.clients > 0 }

/** The chips of the hero; a chip with 0 is not shown (FR-013). */
fun AttentionSummary.chips(): List<Pair<String, AttentionChip>> = listOfNotNull(
    blocksEnded.takeIf { it > 0 }?.let { "$it ${if (it == 1) "block" else "blocks"} ended" to AttentionChip.ENDED },
    endingThisWeek.takeIf { it > 0 }?.let { "$it ending this week" to AttentionChip.THIS_WEEK },
    invitesExpired.takeIf { it > 0 }?.let { "$it ${if (it == 1) "invite" else "invites"} expired" to AttentionChip.INVITES },
)

enum class AttentionChip { ENDED, THIS_WEEK, INVITES }

/**
 * The "Needs attention" hero on the coach home (Figma 148:10671, 009 US3): the number of clients
 * that need attention and why. Not shown without such clients; not interactive (FR-014).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttentionHero(viewModel: ClientsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val summary = attentionSummary(attentionRows(state.active), state.requests.size) ?: return
    val colors = LogItTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.bgHero)
            .drawBehind {
                drawHeroGlow(colors.accentSecondary, Offset(300.dp.toPx(), 20.dp.toPx()), 140.dp.toPx())
                drawHeroGlow(colors.accentPrimary, Offset(40.dp.toPx(), 160.dp.toPx()), 140.dp.toPx())
            }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LogItText("NEEDS ATTENTION", LogItTheme.typography.overline, colors.accentSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    LogItText("${summary.clients}", LogItTheme.typography.displayNumber, colors.textOnHero)
                    LogItText(if (summary.clients == 1) "client" else "clients", LogItTheme.typography.bodyStrong, colors.textOnHeroMuted, Modifier.padding(bottom = 6.dp))
                }
            }
            IconTile(Res.drawable.ic_alert_26, colors.textOnSecondary, colors.accentSecondary, 52.dp, 26.dp, 16.dp)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            summary.chips().forEach { (text, chip) ->
                val icon = when (chip) {
                    AttentionChip.ENDED -> Res.drawable.ic_trophy_14
                    AttentionChip.THIS_WEEK -> Res.drawable.ic_clock_14
                    AttentionChip.INVITES -> Res.drawable.ic_mail_14
                }
                StatusChip(text, colors.textOnHero.copy(alpha = 0.1f), colors.textOnHero, icon)
            }
        }
    }
}
