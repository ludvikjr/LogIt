package com.logit.app.auth.reset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.auth.AuthMessages
import com.logit.app.designsystem.components.BadgeDecoration
import com.logit.app.designsystem.components.BadgeTone
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTextField
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.MailChip
import com.logit.app.designsystem.components.PasswordField
import com.logit.app.designsystem.components.ScreenHeading
import com.logit.app.designsystem.components.StatusBadge
import com.logit.app.designsystem.components.TextLinkLine
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_clock_44
import com.logit.app.resources.ic_mail_18
import com.logit.app.resources.ic_send_18
import com.logit.app.resources.ic_send_44
import com.logit.app.resources.ic_sparkle_16
import com.logit.app.resources.ic_sparkle_20

/** Password reset – email entry, Figma 298:13130 (US3, UC10 3a.1 – 3a.2). */
@Composable
fun ForgotPasswordScreen(viewModel: ForgotPasswordViewModel, onBack: () -> Unit, onSent: (email: String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.sentTo) { state.sentTo?.let(onSent) }

    LogItScreen(
        spacing = 16.dp,
        footer = {
            if (state.networkError) FieldMessage(AuthMessages.NETWORK_ERROR, isError = true)
            LogItButton(if (state.networkError) "Try again" else "Send reset link", viewModel::submit, loading = state.submitting)
            TextLinkLine("Remember your password?", "Log in", onBack)
        },
    ) {
        LogItTopBar("Reset password", onBack)
        ScreenHeading(
            overline = "Can't log in?",
            title = "Forgot password?",
            subtitle = "Enter the email you use for LogIt. We'll send you a link to set a new password.",
        )
        LogItTextField(
            label = "Email",
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            leadingIcon = Res.drawable.ic_mail_18,
            error = state.emailError,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Send,
            onImeAction = viewModel::submit,
            contentType = ContentType.EmailAddress,
        )
    }
}

/** Password reset – confirmation, Figma 298:13200 (US3, UC10 3a.3, FR-021). */
@Composable
fun ResetLinkSentScreen(email: String?, onBackToLogin: () -> Unit) {
    val colors = LogItTheme.colors
    val text = if (email != null) {
        "If an account exists for $email, we've sent a link to set a new password. The link is valid for 1 hour."
    } else {
        "We've sent a new link to the email of your account. The link is valid for 1 hour."
    }
    LogItScreen(spacing = 16.dp, centerContent = true, footer = { LogItButton("Back to log in", onBackToLogin) }) {
        StatusBadge(
            icon = Res.drawable.ic_send_44,
            tone = BadgeTone.Primary,
            decorations = listOf(
                BadgeDecoration(Res.drawable.ic_sparkle_20, 20.dp, 8.dp, 16.dp, colors.accentSecondary),
                BadgeDecoration(Res.drawable.ic_sparkle_16, 16.dp, 112.dp, 104.dp, colors.accentPrimary),
            ),
        )
        LogItText("Check your email", LogItTheme.typography.displayL, colors.textPrimary, textAlign = TextAlign.Center)
        LogItText(text, LogItTheme.typography.body, colors.textSecondary, textAlign = TextAlign.Center)
        MailChip("Watch your inbox")
    }
}

/** Set new password, Figma 298:13245 (US3, UC10 3a.4 – 3a.6, 3a.5a). */
@Composable
fun SetNewPasswordScreen(
    viewModel: SetNewPasswordViewModel,
    onBack: () -> Unit,
    onLinkInvalid: () -> Unit,
    onCompleted: (email: String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.link) { if (state.link == ResetLinkStatus.Invalid) onLinkInvalid() }
    LaunchedEffect(state.completedEmail) { state.completedEmail?.let(onCompleted) }

    val link = state.link
    LogItScreen(
        spacing = 16.dp,
        footer = {
            when {
                link == ResetLinkStatus.Offline -> {
                    FieldMessage(AuthMessages.NETWORK_ERROR, isError = true)
                    LogItButton("Try again", viewModel::verify)
                }
                else -> {
                    if (state.networkError) FieldMessage(AuthMessages.NETWORK_ERROR, isError = true)
                    LogItButton(
                        text = if (state.networkError) "Try again" else "Save password",
                        onClick = viewModel::submit,
                        enabled = link is ResetLinkStatus.Valid,
                        loading = state.submitting || link == ResetLinkStatus.Checking,
                    )
                }
            }
        },
    ) {
        LogItTopBar("New password", onBack)
        ScreenHeading(
            overline = "Reset password",
            title = "Set a new password",
            subtitle = "Choose a new password for your LogIt account. You'll use it the next time you log in.",
        )
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LogItTextField(
                label = "Email",
                value = (link as? ResetLinkStatus.Valid)?.email.orEmpty(),
                onValueChange = {},
                leadingIcon = Res.drawable.ic_mail_18,
                readOnly = true,
            )
            PasswordField(
                label = "Password",
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                strength = state.passwordAssessment.strength,
                hint = AuthMessages.strengthHint(state.passwordAssessment),
                error = state.passwordError,
                newPassword = true,
                onImeAction = viewModel::submit,
            )
        }
    }
}

/** Invalid password reset link, Figma 298:13309 (US3, UC10 3a.4a, FR-022a). */
@Composable
fun ResetLinkExpiredScreen(viewModel: ResendLinkViewModel, onSent: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.sent) { if (state.sent) onSent() }
    val colors = LogItTheme.colors
    LogItScreen(
        spacing = 16.dp,
        centerContent = true,
        footer = {
            if (state.networkError) FieldMessage(AuthMessages.NETWORK_ERROR, isError = true)
            LogItButton(
                text = if (state.networkError) "Try again" else "Request new link",
                onClick = viewModel::resend,
                icon = Res.drawable.ic_send_18,
                loading = state.submitting,
            )
        },
    ) {
        StatusBadge(icon = Res.drawable.ic_clock_44, tone = BadgeTone.Secondary)
        LogItText("This link has expired", LogItTheme.typography.displayL, colors.textPrimary, textAlign = TextAlign.Center)
        LogItText(
            "Password reset links are valid for 1 hour and work only once. Request a new link to continue.",
            LogItTheme.typography.body,
            colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}
