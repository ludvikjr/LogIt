package com.logit.app.coach

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.DrawableResource
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.resources.ic_check_20
import com.logit.app.resources.ic_dumbbell_16
import com.logit.app.resources.ic_users_22
import com.logit.app.resources.ic_plus_18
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

/** Clients listed under "Needs attention" plus the invite requests; null when nothing needs attention. */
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

/** What the hero on the coach home shows (009 FR-013 – FR-014b); never the coach's own training. */
sealed interface HomeHero {
    data class NeedsAttention(val summary: AttentionSummary) : HomeHero
    data class OnTrack(val clients: Int, val blocksRunning: Int, val invitesPending: Int) : HomeHero
    data class FirstClient(val invitesPending: Int) : HomeHero
}

/** The hero for the loaded client list; none while loading or when the list cannot be loaded (FR-014b). */
fun homeHero(state: ClientsState): HomeHero? {
    if (state.loading || state.loadFailed) return null
    attentionSummary(attentionRows(state.active), state.requests.size)?.let { return HomeHero.NeedsAttention(it) }
    val pending = state.invites.count { it.status == InviteStatus.PENDING }
    return if (state.active.isEmpty()) {
        HomeHero.FirstClient(pending)
    } else {
        HomeHero.OnTrack(state.active.size, state.active.count { it.plan?.currentBlock != null }, pending)
    }
}

private fun count(n: Int, one: String, many: String = "${one}s") = "$n ${if (n == 1) one else many}"

/** The chips of "All on track"; a chip with 0 is not shown (FR-014). */
fun HomeHero.OnTrack.chips(): List<Pair<String, OnTrackChip>> = listOfNotNull(
    blocksRunning.takeIf { it > 0 }?.let { count(it, "block") + " running" to OnTrackChip.BLOCKS },
    invitesPending.takeIf { it > 0 }?.let { count(it, "invite") + " pending" to OnTrackChip.INVITES },
)

enum class OnTrackChip { BLOCKS, INVITES }

/** The text of "Invite your first client" (FR-014a). */
fun HomeHero.FirstClient.text(): String =
    if (invitesPending == 0) {
        "Send an invite by email. When your client sets up their account, you can plan their first block."
    } else {
        count(invitesPending, "invite") + " sent. When a client sets up their account, you can plan their first block."
    }

/**
 * The hero on the coach home (009 US3): "Needs attention" with the number of clients and why
 * (Figma 148:10671), "All on track" (419:16021) or "Invite your first client" (419:16202), whose
 * button is the only interactive part (FR-014a).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachHomeHero(viewModel: ClientsViewModel, onInvite: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val hero = homeHero(state) ?: return
    val colors = LogItTheme.colors
    HeroCard {
        when (hero) {
            is HomeHero.NeedsAttention -> {
                val summary = hero.summary
                HeroHeader("NEEDS ATTENTION", colors.accentSecondary, Res.drawable.ic_alert_26, colors.textOnSecondary, colors.accentSecondary) {
                    HeroCount(summary.clients)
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
            is HomeHero.OnTrack -> {
                HeroHeader("ALL ON TRACK", colors.accentPrimarySoft, Res.drawable.ic_check_20, colors.textOnAccent, colors.accentPrimary) {
                    HeroCount(hero.clients)
                }
                LogItText("Nothing needs your attention right now.", LogItTheme.typography.caption, colors.textOnHeroMuted)
                val chips = hero.chips()
                if (chips.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        chips.forEach { (text, chip) ->
                            val icon = if (chip == OnTrackChip.BLOCKS) Res.drawable.ic_dumbbell_16 else Res.drawable.ic_mail_14
                            StatusChip(text, colors.textOnHero.copy(alpha = 0.1f), colors.textOnHero, icon)
                        }
                    }
                }
            }
            is HomeHero.FirstClient -> {
                HeroHeader("GET STARTED", colors.accentPrimarySoft, Res.drawable.ic_users_22, colors.textOnAccent, colors.accentPrimary) {
                    LogItText("Invite your first client", LogItTheme.typography.title1, colors.textOnHero)
                }
                LogItText(hero.text(), LogItTheme.typography.body, colors.textOnHeroMuted)
                LogItButton("Invite client", onInvite, icon = Res.drawable.ic_plus_18)
            }
        }
    }
}

@Composable
private fun HeroCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = LogItTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.bgHero)
            .drawBehind {
                drawHeroGlow(colors.accentSecondary, Offset(300.dp.toPx(), 20.dp.toPx()), 140.dp.toPx())
                drawHeroGlow(colors.accentPrimary, Offset(40.dp.toPx(), 160.dp.toPx()), 140.dp.toPx())
            }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
private fun HeroHeader(
    overline: String,
    overlineColor: Color,
    icon: DrawableResource,
    iconColor: Color,
    tileColor: Color,
    title: @Composable () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LogItText(overline, LogItTheme.typography.overline, overlineColor)
            title()
        }
        IconTile(icon, iconColor, tileColor, 52.dp, 26.dp, 16.dp)
    }
}

@Composable
private fun HeroCount(clients: Int) {
    val colors = LogItTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        LogItText("$clients", LogItTheme.typography.displayNumber, colors.textOnHero)
        LogItText(if (clients == 1) "client" else "clients", LogItTheme.typography.bodyStrong, colors.textOnHeroMuted, Modifier.padding(bottom = 6.dp))
    }
}
