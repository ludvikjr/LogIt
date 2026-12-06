package com.logit.app.auth.signup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.auth.AuthMessages
import com.logit.app.designsystem.components.ConsentCheckbox
import com.logit.app.designsystem.components.HealthDataConsentCheckbox
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTextField
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.OwnTrainingCard
import com.logit.app.designsystem.components.PasswordField
import com.logit.app.designsystem.components.ScreenHeading
import com.logit.app.designsystem.components.TextLinkLine
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_mail_18
import com.logit.app.resources.ic_user_18

/** Coach signup, Figma 180:11859 (US1). The email error state is derived per research R12. */
@Composable
fun SignupScreen(
    viewModel: SignupViewModel,
    onBack: () -> Unit,
    onLogIn: () -> Unit,
    onCreated: (firstName: String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(state.createdFirstName) { state.createdFirstName?.let(onCreated) }

    LogItScreen(
        footer = {
            if (state.networkError) {
                FieldMessage(AuthMessages.NETWORK_ERROR, isError = true)
            }
            state.generalError?.let { FieldMessage(it, isError = true) }
            LogItButton(
                text = if (state.networkError) "Try again" else "Create account",
                onClick = viewModel::submit,
                enabled = state.canSubmit,
                loading = state.submitting,
            )
            TextLinkLine("Already have an account?", "Log in", onLogIn)
        },
    ) {
        LogItTopBar("Create account", onBack)
        ScreenHeading(
            overline = "For coaches",
            title = "Start coaching",
            subtitle = "Set up your LogIt account. You can invite your first client right after.",
        )
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LogItTextField(
                label = "First name",
                value = state.firstName,
                onValueChange = viewModel::onFirstNameChange,
                leadingIcon = Res.drawable.ic_user_18,
                error = state.firstNameError,
                required = true,
                capitalization = KeyboardCapitalization.Words,
                contentType = ContentType.PersonFirstName,
            )
            LogItTextField(
                label = "Last name",
                value = state.lastName,
                onValueChange = viewModel::onLastNameChange,
                leadingIcon = Res.drawable.ic_user_18,
                error = state.lastNameError,
                required = true,
                capitalization = KeyboardCapitalization.Words,
                contentType = ContentType.PersonLastName,
            )
            LogItTextField(
                label = "Email",
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                leadingIcon = Res.drawable.ic_mail_18,
                error = state.emailError,
                required = true,
                onFocusLost = viewModel::onEmailFocusLost,
                keyboardType = KeyboardType.Email,
                contentType = ContentType.EmailAddress,
            )
            if (state.emailTaken) {
                Row(Modifier.padding(horizontal = 4.dp)) {
                    LogItText(
                        "Log in instead",
                        LogItTheme.typography.captionStrong,
                        LogItTheme.colors.accentPrimary,
                        Modifier.clickable(role = Role.Button, onClick = onLogIn),
                    )
                }
            }
            PasswordField(
                label = "Password",
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                strength = state.passwordAssessment.strength,
                hint = AuthMessages.strengthHint(state.passwordAssessment),
                error = state.passwordError,
                required = true,
                newPassword = true,
                imeAction = ImeAction.Done,
            )
        }
        OwnTrainingCard(
            title = "I also train myself",
            description = "Adds your own training mode. Be your own coach, switch anytime.",
            checked = state.ownTraining,
            onCheckedChange = viewModel::onOwnTrainingChange,
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ConsentCheckbox(
                checked = state.consent,
                onCheckedChange = viewModel::onConsentChange,
                onOpenPrivacy = { viewModel.privacyUrl?.let(uriHandler::openUri) },
                isError = state.consentError != null,
                required = true,
            )
            state.consentError?.let { FieldMessage(it, isError = true) }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HealthDataConsentCheckbox(
                checked = state.healthDataConsent,
                onCheckedChange = viewModel::onHealthDataConsentChange,
                data = AuthMessages.COACH_HEALTH_DATA,
                isError = state.healthDataConsentError != null,
                required = true,
            )
            state.healthDataConsentError?.let { FieldMessage(it, isError = true) }
        }
    }
}
