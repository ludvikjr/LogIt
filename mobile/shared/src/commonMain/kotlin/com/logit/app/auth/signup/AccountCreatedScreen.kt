package com.logit.app.auth.signup

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.components.BadgeDecoration
import com.logit.app.designsystem.components.BadgeTone
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.NavigationRow
import com.logit.app.designsystem.components.ScreenHeading
import com.logit.app.designsystem.components.StatusBadge
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_clipboard_20
import com.logit.app.resources.ic_clipboard_44
import com.logit.app.resources.ic_dumbbell_20
import com.logit.app.resources.ic_send_20
import com.logit.app.resources.ic_sparkle_18
import com.logit.app.resources.ic_sparkle_22
import com.logit.app.resources.ic_zap_18

/**
 * Signup confirmation, Figma 180:11948 (US1, FR-016). "Invite your first client" opens the invite
 * form (002 FR-001); the other two steps lead to the coach home until UC02 and UC09 are implemented.
 */
@Composable
fun AccountCreatedScreen(firstName: String, onContinue: () -> Unit, onInviteClient: () -> Unit) {
    val colors = LogItTheme.colors
    LogItScreen(
        spacing = 20.dp,
        contentTopPadding = 56.dp,
        centerContent = false,
        footer = { LogItButton("Go to dashboard", onContinue) },
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            StatusBadge(
                icon = Res.drawable.ic_clipboard_44,
                tone = BadgeTone.Primary,
                decorations = listOf(
                    BadgeDecoration(Res.drawable.ic_sparkle_22, 22.dp, 4.dp, 12.dp, colors.accentSecondary),
                    BadgeDecoration(Res.drawable.ic_sparkle_18, 18.dp, 112.dp, 100.dp, colors.accentPrimary),
                    BadgeDecoration(Res.drawable.ic_zap_18, 18.dp, 116.dp, 8.dp, colors.accentSecondary),
                ),
            )
        }
        ScreenHeading(
            overline = "Account created",
            title = "You're ready to coach, $firstName",
            subtitle = "Here's how most coaches start.",
            overlineColor = colors.accentSecondary,
            centered = true,
        )
        LogItCard {
            NavigationRow(
                "Invite your first client", "They get an email with a link to join",
                Res.drawable.ic_send_20, colors.accentPrimary, colors.accentPrimarySoft, onInviteClient,
                tileSize = 40.dp, iconSize = 20.dp, tileRadius = 12.dp,
            )
            LogItDivider()
            NavigationRow(
                "Create a training block", "Plan workouts, sets, RPE and goals",
                Res.drawable.ic_clipboard_20, colors.accentSecondary, colors.accentSecondarySoft, onContinue,
                tileSize = 40.dp, iconSize = 20.dp, tileRadius = 12.dp,
            )
            LogItDivider()
            NavigationRow(
                "Plan your own training", "Coach yourself. Switch modes in Profile",
                Res.drawable.ic_dumbbell_20, colors.accentTertiary, colors.accentTertiarySoft, onContinue,
                tileSize = 40.dp, iconSize = 20.dp, tileRadius = 12.dp,
            )
        }
    }
}
