package com.logit.app.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.designsystem.components.ActionChip
import com.logit.app.designsystem.components.DividedItems
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.PersonRow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_mail_22
import com.logit.app.resources.ic_send_14

/**
 * Invite requests on the coach home (FR-020): the request rows of Figma 148:10660 ("Karel
 * Svoboda · Invite expired · asked for a new link · Resend"). The other rows of that card and
 * the attention hero belong to UC05/UC06 and are not shown. Nothing is shown without requests.
 */
@Composable
fun InviteRequests(viewModel: ClientsViewModel, onResend: (InvitedClient) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LogItTheme.colors
    LaunchedEffect(Unit) { viewModel.refresh() }
    val requests = state.requests
    if (requests.isEmpty()) return

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LogItCard {
            DividedItems(requests) { invite ->
                PersonRow(
                    name = "${invite.firstName} ${invite.lastName}",
                    caption = CoachMessages.REQUEST_CAPTION,
                    avatar = { IconTile(Res.drawable.ic_mail_22, colors.statusDanger, colors.statusDangerSoft, 44.dp, 22.dp, 14.dp) },
                    onClick = { onResend(invite) },
                ) {
                    ActionChip("Resend", Res.drawable.ic_send_14, onClick = { onResend(invite) }, primary = true)
                }
            }
        }
        LogItText(
            CoachMessages.REQUESTS_FOOTNOTE,
            LogItTheme.typography.caption,
            colors.textTertiary,
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        )
    }
}
