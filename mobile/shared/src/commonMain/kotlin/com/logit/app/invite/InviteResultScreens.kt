package com.logit.app.invite

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.logit.app.auth.AuthMessages
import com.logit.app.designsystem.components.BadgeDecoration
import com.logit.app.designsystem.components.BadgeTone
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.MailChip
import com.logit.app.designsystem.components.StatusBadge
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_check_44
import com.logit.app.resources.ic_clock_44
import com.logit.app.resources.ic_send_18
import com.logit.app.resources.ic_send_44
import com.logit.app.resources.ic_sparkle_16
import com.logit.app.resources.ic_sparkle_20
import com.logit.app.resources.ic_sparkle_18
import com.logit.app.resources.ic_sparkle_22
import com.logit.app.resources.ic_zap_18
import org.jetbrains.compose.resources.DrawableResource

/** Centered badge, title and text with a footer: the layout of 144:9973, 144:10011 and 144:10044. */
@Composable
private fun ResultScreen(
    icon: DrawableResource,
    tone: BadgeTone,
    title: String,
    text: String,
    decorations: List<BadgeDecoration> = emptyList(),
    extra: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val colors = LogItTheme.colors
    LogItScreen(spacing = 16.dp, centerContent = true, footer = footer?.let { f -> { f() } }) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { StatusBadge(icon, tone, decorations) }
        LogItText(title, LogItTheme.typography.displayL, colors.textPrimary, Modifier.fillMaxWidth(), TextAlign.Center)
        LogItText(text, LogItTheme.typography.body, colors.textSecondary, Modifier.fillMaxWidth(), TextAlign.Center)
        extra?.invoke()
    }
}

/** Request sent, Figma 144:10044 (UC01 3a.2): no action, the client waits for the new email. */
@Composable
fun NewInviteRequestedScreen(coachFirstName: String) {
    val colors = LogItTheme.colors
    ResultScreen(
        icon = Res.drawable.ic_send_44,
        tone = BadgeTone.Primary,
        title = "Request sent",
        text = "We let ${coachFirstName.ifBlank { "your coach" }} know. You'll get a new email with a fresh link as soon as your invite is resent.",
        decorations = listOf(
            BadgeDecoration(Res.drawable.ic_sparkle_20, 20.dp, 8.dp, 16.dp, colors.accentSecondary),
            BadgeDecoration(Res.drawable.ic_sparkle_16, 16.dp, 112.dp, 104.dp, colors.accentPrimary),
        ),
        extra = { MailChip("Watch your inbox") },
    )
}

/** Account activated, Figma 144:9973 (UC01 6). */
@Composable
fun AccountActivatedScreen(firstName: String, coachFirstName: String, onGoHome: () -> Unit) {
    val colors = LogItTheme.colors
    ResultScreen(
        icon = Res.drawable.ic_check_44,
        tone = BadgeTone.Primary,
        title = "You're all set, $firstName",
        text = "Your account is active. $coachFirstName can now plan your training, and you'll see it on your home screen.",
        decorations = listOf(
            BadgeDecoration(Res.drawable.ic_sparkle_22, 22.dp, 4.dp, 12.dp, colors.accentSecondary),
            BadgeDecoration(Res.drawable.ic_sparkle_18, 18.dp, 112.dp, 100.dp, colors.accentPrimary),
            BadgeDecoration(Res.drawable.ic_zap_18, 18.dp, 116.dp, 8.dp, colors.accentSecondary),
        ),
    ) { LogItButton("Go to home", onGoHome) }
}

/**
 * Used, replaced or unknown link (FR-017): derived from 144:10011. A used link offers login, the
 * other states point to the latest email.
 */
@Composable
fun InviteLinkStateScreen(link: String, onLogIn: () -> Unit) {
    ResultScreen(
        icon = if (link == LinkState.USED) Res.drawable.ic_check_44 else Res.drawable.ic_clock_44,
        tone = if (link == LinkState.USED) BadgeTone.Primary else BadgeTone.Secondary,
        title = InviteMessages.linkTitle(link),
        text = InviteMessages.linkText(link),
    ) {
        LogItButton(if (link == LinkState.USED) "Log in" else "Go to login", onLogIn, style = if (link == LinkState.USED) ButtonStyle.Primary else ButtonStyle.Secondary)
    }
}

/** Invite expired, Figma 144:10011 (UC01 3a.1, FR-019): only the coach's first name is known. */
@Composable
fun InviteExpiredScreen(coachFirstName: String, requesting: Boolean, networkError: Boolean, generalError: String?, onRequest: () -> Unit) {
    ResultScreen(
        icon = Res.drawable.ic_clock_44,
        tone = BadgeTone.Secondary,
        title = "This invite has expired",
        text = InviteMessages.expired(coachFirstName),
    ) {
        if (networkError) FieldMessage(AuthMessages.NETWORK_ERROR, isError = true)
        generalError?.let { FieldMessage(it, isError = true) }
        LogItButton(if (networkError) "Try again" else "Request new invite", onRequest, icon = Res.drawable.ic_send_18, loading = requesting)
    }
}

/** The link could not be checked (no connection). */
@Composable
fun InviteCheckFailedScreen(onRetry: () -> Unit) {
    ResultScreen(
        icon = Res.drawable.ic_clock_44,
        tone = BadgeTone.Secondary,
        title = "Can't open your invite",
        text = InviteMessages.LINK_CHECK_FAILED,
    ) { LogItButton("Try again", onRetry) }
}
