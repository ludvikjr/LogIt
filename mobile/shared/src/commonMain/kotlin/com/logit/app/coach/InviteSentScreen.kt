package com.logit.app.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.components.BadgeDecoration
import com.logit.app.designsystem.components.BadgeTone
import com.logit.app.designsystem.components.InfoBanner
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItSheet
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.StatusBadge
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_check_18
import com.logit.app.resources.ic_send_44
import com.logit.app.resources.ic_sparkle_16
import com.logit.app.resources.ic_sparkle_22
import com.logit.app.resources.ic_users_18

/** Invite sent confirmation, Figma 149:10901 (invite) and 149:11021 (resend, US3). */
@Composable
fun InviteSentScreen(invite: InvitedClient, resent: Boolean, onDone: () -> Unit, requestCleared: Boolean = false) {
    val colors = LogItTheme.colors
    LogItSheet(
        title = if (resent) "New invite sent" else "Invite client",
        onClose = onDone,
        footer = { LogItButton("Done", onDone) },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 40.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StatusBadge(
                icon = Res.drawable.ic_send_44,
                tone = BadgeTone.Primary,
                decorations = listOf(
                    BadgeDecoration(Res.drawable.ic_sparkle_22, 22.dp, 6.dp, 14.dp, colors.accentSecondary),
                    BadgeDecoration(Res.drawable.ic_sparkle_16, 16.dp, 114.dp, 104.dp, colors.accentPrimary),
                ),
            )
            LogItText("Invite sent", LogItTheme.typography.displayL, colors.textPrimary, textAlign = TextAlign.Center)
            LogItText(
                if (resent) CoachMessages.newInviteSent(invite) else CoachMessages.inviteSent(invite),
                LogItTheme.typography.body,
                colors.textSecondary,
                Modifier.fillMaxWidth(),
                TextAlign.Center,
            )
        }
        when {
            !resent -> InfoBanner(CoachMessages.underInvites(invite.firstName), Res.drawable.ic_users_18)
            requestCleared -> InfoBanner(CoachMessages.REQUEST_REMOVED, Res.drawable.ic_check_18)
        }
    }
}
