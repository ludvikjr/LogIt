package com.logit.app.invite

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.auth.AuthMessages
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTextField
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.PasswordField
import com.logit.app.designsystem.components.ScreenHeading
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_mail_18

/** Create password, Figma 294:13106 (UC01 4, FR-009): the 001 password rules and strength indicator. */
@Composable
fun InvitePasswordScreen(viewModel: ActivationViewModel, onBack: () -> Unit, onContinue: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.returnToPassword) { if (state.returnToPassword) viewModel.returnedToPassword() }
    val next = { if (viewModel.continueFromPassword()) onContinue() }

    LogItScreen(spacing = 16.dp, footer = { LogItButton("Continue", next) }) {
        LogItTopBar("Create password", onBack)
        ScreenHeading(
            overline = "Secure your account",
            title = "Create a password",
            subtitle = "You'll log in to LogIt with your email and this password.",
        )
        LogItTextField(label = "Email", value = state.email, onValueChange = {}, leadingIcon = Res.drawable.ic_mail_18, readOnly = true)
        PasswordField(
            label = "Password",
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            strength = state.passwordAssessment.strength,
            hint = AuthMessages.strengthHint(state.passwordAssessment),
            error = state.passwordError,
            newPassword = true,
            onImeAction = next,
        )
        LogItText(
            "Your email comes from ${state.coachFirstName}'s invite and can't be changed here.",
            LogItTheme.typography.caption,
            LogItTheme.colors.textTertiary,
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        )
    }
}
