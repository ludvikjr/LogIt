package com.logit.app.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.auth.CurrentUser
import com.logit.app.designsystem.components.ActionChip
import com.logit.app.designsystem.components.Avatar
import com.logit.app.designsystem.components.DividedItems
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.ListSection
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.PersonRow
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.initialsOf
import com.logit.app.designsystem.theme.LogItEffects.glowShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.block.PlanStatus
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_plus_14
import com.logit.app.resources.ic_clock_14
import com.logit.app.resources.ic_plus_20
import com.logit.app.resources.ic_send_14

/**
 * Clients tab of the coach, Figma 148:11061: header with the "+" button, "Your own training"
 * (003, Figma 330:13247, 334:14425), "Invites" and "Active" sections. Active clients show their
 * current block and open the client detail (004 FR-001, FR-002). The search field, the weeks
 * progress under a row and the "Needs attention" section of this frame belong to UC05/UC06.
 *
 * [self] is the logged-in coach when they have own training; tapping the item switches to client
 * mode ([onOpenOwnTraining], UC09 1a) and "Plan" opens their own client detail ([onPlanOwn], 004
 * FR-042). The coach is never counted among their clients.
 */
@Composable
fun ClientsScreen(
    viewModel: ClientsViewModel,
    onInvite: () -> Unit,
    onResend: (InvitedClient) -> Unit,
    self: CurrentUser? = null,
    onOpenOwnTraining: () -> Unit = {},
    onOpenClient: (String) -> Unit = {},
    onPlanOwn: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LogItTheme.colors
    LaunchedEffect(Unit) { viewModel.refresh() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LogItText(CoachMessages.clientCount(state.active.size).uppercase(), LogItTheme.typography.overline, colors.accentPrimary)
                LogItText("Clients", LogItTheme.typography.displayL, colors.textPrimary)
            }
            Box(
                Modifier
                    .size(44.dp)
                    .glowShadow(CircleShape)
                    .clip(CircleShape)
                    .background(colors.accentPrimary)
                    .clickable(role = Role.Button, onClick = onInvite)
                    .semantics { contentDescription = "Invite client" },
                contentAlignment = Alignment.Center,
            ) {
                LogItIcon(Res.drawable.ic_plus_20, colors.textOnAccent, Modifier.size(20.dp))
            }
        }

        if (self != null) OwnTrainingSection(self, state.ownTraining?.plan, onOpenOwnTraining, onPlanOwn)
        if (state.loadFailed) FieldMessage(CoachMessages.LOAD_FAILED, isError = true)
        if (state.isEmpty) {
            LogItCard(verticalPadding = 16.dp) {
                LogItText(CoachMessages.NO_CLIENTS, LogItTheme.typography.body, colors.textSecondary)
            }
        }
        if (state.invites.isNotEmpty()) {
            ListSection("Invites", footnote = CoachMessages.INVITES_FOOTNOTE) {
                DividedItems(state.invites) { invite -> InviteRow(invite, onResend = { onResend(invite) }) }
            }
        }
        if (state.active.isNotEmpty()) {
            ListSection("Active") {
                DividedItems(state.active) { client ->
                    PersonRow(
                        name = "${client.firstName} ${client.lastName}",
                        caption = CoachMessages.planCaption(client.plan, "No block planned"),
                        avatar = { Avatar(initialsOf(client.firstName, client.lastName), colors.accentPrimary, colors.textOnAccent) },
                        onClick = { onOpenClient(client.clientId) },
                    ) {
                        LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/**
 * "Your own training" section (Figma 334:14425): the coach's own item with "(you)", the own block
 * or "No block scheduled" (004 FR-043), the "Self" chip and the "Plan" action (FR-042).
 */
@Composable
private fun OwnTrainingSection(self: CurrentUser, plan: PlanStatus?, onOpen: () -> Unit, onPlan: () -> Unit) {
    val colors = LogItTheme.colors
    ListSection("Your own training") {
        PersonRow(
            name = "${self.firstName} ${self.lastName} (you)",
            caption = CoachMessages.planCaption(plan, "No block scheduled"),
            // The coach's own avatar shows the first initial, as in the mode bar and the profile (Figma 330:13264).
            avatar = { Avatar(initialsOf(self.firstName, ""), colors.accentSecondary, colors.textOnSecondary) },
            onClick = onOpen,
        ) {
            StatusChip("Self", colors.accentSecondarySoft, colors.accentSecondary)
            ActionChip("Plan", Res.drawable.ic_plus_14, onPlan, primary = true)
        }
    }
}

/**
 * Invite row (Figma 148:11137 pending, 148:11142 asked for a new link): a pending invite has a
 * grey avatar and the "Pending" chip; an expired one has a secondary avatar and "Resend".
 */
@Composable
fun InviteRow(invite: InvitedClient, onResend: () -> Unit) {
    val colors = LogItTheme.colors
    val initials = initialsOf(invite.firstName, invite.lastName)
    PersonRow(
        name = "${invite.firstName} ${invite.lastName}",
        caption = CoachMessages.inviteCaption(invite),
        avatar = {
            if (invite.canResend) {
                Avatar(initials, colors.accentSecondarySoft, colors.accentSecondary)
            } else {
                Avatar(initials, colors.bgInset, colors.textSecondary)
            }
        },
        onClick = if (invite.canResend) onResend else null,
    ) {
        if (invite.canResend) {
            ActionChip("Resend", Res.drawable.ic_send_14, onResend)
        } else {
            StatusChip("Pending", colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_clock_14)
        }
    }
}
