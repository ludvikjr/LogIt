package com.logit.app.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.auth.AuthMessages
import com.logit.app.designsystem.components.BannerTone
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.InfoBanner
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItSheet
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.TileTextField
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_clock_18
import com.logit.app.resources.ic_mail_15
import com.logit.app.resources.ic_mail_24
import com.logit.app.resources.ic_send_18
import com.logit.app.resources.ic_user_15

/**
 * Invite client sheet, Figma 149:10835 (invite) and 149:10956 (resend). The email error is a
 * derived state (001 research R12): red field border with the message below.
 */
@Composable
fun InviteClientSheet(viewModel: InviteClientViewModel, onClose: () -> Unit, onSent: (InvitedClient) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LogItTheme.colors
    LaunchedEffect(state.sent) { state.sent?.let(onSent) }

    LogItSheet(
        title = if (viewModel.isResend) "Resend invite" else "Invite client",
        onClose = onClose,
        footer = {
            if (state.networkError) FieldMessage(AuthMessages.NETWORK_ERROR, isError = true)
            state.generalError?.let { FieldMessage(it, isError = true) }
            LogItButton(
                text = when {
                    state.networkError -> "Try again"
                    viewModel.isResend -> "Send new invite"
                    else -> "Send invite"
                },
                onClick = viewModel::submit,
                icon = Res.drawable.ic_send_18,
                loading = state.submitting,
            )
        },
    ) {
        if (viewModel.isResend) {
            ResendIntro()
        } else {
            Row(
                Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(Res.drawable.ic_mail_24, colors.accentSecondary, colors.accentSecondarySoft, size = 48.dp, iconSize = 24.dp, radius = 16.dp)
                LogItText(
                    "Your client gets an email with a link to activate their account and join you in LogIt.",
                    LogItTheme.typography.body,
                    colors.textSecondary,
                    Modifier.weight(1f),
                )
            }
        }
        TileTextField(
            label = "First name",
            value = state.firstName,
            onValueChange = viewModel::onFirstNameChange,
            icon = Res.drawable.ic_user_15,
            error = state.firstNameError,
            capitalization = KeyboardCapitalization.Words,
            contentType = ContentType.PersonFirstName,
        )
        TileTextField(
            label = "Last name",
            value = state.lastName,
            onValueChange = viewModel::onLastNameChange,
            icon = Res.drawable.ic_user_15,
            error = state.lastNameError,
            capitalization = KeyboardCapitalization.Words,
            contentType = ContentType.PersonLastName,
        )
        TileTextField(
            label = "Email",
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            icon = Res.drawable.ic_mail_15,
            error = state.emailError,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Send,
            onImeAction = viewModel::submit,
            contentType = ContentType.EmailAddress,
        )
        if (!viewModel.isResend) {
            InfoBanner("The invite link is valid for 7 days. If it expires, you can send a new one.", Res.drawable.ic_clock_18)
        }
    }
}

/** Intro of the resend mode; completed from Figma 149:10956 in US3. */
@Composable
private fun ResendIntro() {
    InfoBanner(
        "The previous invite expired. Check the details and send a new link.",
        Res.drawable.ic_clock_18,
        tone = BannerTone.SECONDARY,
    )
}
