package com.logit.app.invite

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.auth.AuthMessages
import com.logit.app.designsystem.components.HealthDataConsentCheckbox
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import com.logit.app.core.format.Dates
import com.logit.app.designsystem.components.DetailsPickerRow
import com.logit.app.designsystem.components.DetailsReadOnlyRow
import com.logit.app.designsystem.components.DetailsTextRow
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.InfoBanner
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.PlatformDatePicker
import com.logit.app.designsystem.components.ScreenHeading
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_cake_18
import com.logit.app.resources.ic_lock_18
import com.logit.app.resources.ic_mail_18
import com.logit.app.resources.ic_phone_18
import com.logit.app.resources.ic_ruler_18
import com.logit.app.resources.ic_user_18
import com.logit.app.resources.ic_weight_18
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * Your details, Figma 144:9862 (UC01 5, FR-010 – FR-012, FR-013a); "Activate account" sends everything
 * at once, including the explicit consent to the processing of health data.
 */
@Composable
fun InviteDetailsScreen(viewModel: ActivationViewModel, onBack: () -> Unit, onActivated: () -> Unit, onPasswordRejected: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LogItTheme.colors
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.activated) { if (state.activated) onActivated() }
    LaunchedEffect(state.returnToPassword) { if (state.returnToPassword) onPasswordRejected() }

    LogItScreen(
        spacing = 16.dp,
        footer = {
            if (state.networkError) FieldMessage(AuthMessages.NETWORK_ERROR, isError = true)
            state.generalError?.let { FieldMessage(it, isError = true) }
            LogItButton(if (state.networkError) "Try again" else "Activate account", viewModel::activate, loading = state.submitting)
        },
    ) {
        LogItTopBar("Your details", onBack)
        ScreenHeading(overline = "Almost there", title = "Check your details")
        InfoBanner("Only you and ${state.coachFirstName} can see these details.", Res.drawable.ic_lock_18)
        LogItCard {
            DetailsTextRow(
                "First name", Res.drawable.ic_user_18, state.firstName, viewModel::onFirstNameChange,
                error = state.firstNameError, capitalization = KeyboardCapitalization.Words,
            )
            LogItDivider()
            DetailsTextRow(
                "Last name", Res.drawable.ic_user_18, state.lastName, viewModel::onLastNameChange,
                error = state.lastNameError, capitalization = KeyboardCapitalization.Words,
            )
            LogItDivider()
            DetailsReadOnlyRow("Email", Res.drawable.ic_mail_18, state.email)
            LogItDivider()
            DetailsPickerRow(
                "Date of birth", Res.drawable.ic_cake_18, state.dateOfBirth?.let(Dates::long),
                onClick = { pickingDate = true }, placeholder = "Select", error = state.dateOfBirthError,
            )
            LogItDivider()
            DetailsTextRow(
                "Height", Res.drawable.ic_ruler_18, state.heightCm, viewModel::onHeightChange,
                placeholder = "cm", suffix = "cm", error = state.heightError, keyboardType = KeyboardType.Number,
            )
            LogItDivider()
            DetailsTextRow(
                "Weight", Res.drawable.ic_weight_18, state.weightKg, viewModel::onWeightChange,
                placeholder = "kg", suffix = "kg", error = state.weightError, keyboardType = KeyboardType.Decimal,
            )
            LogItDivider()
            DetailsTextRow(
                "Phone", Res.drawable.ic_phone_18, state.phone, viewModel::onPhoneChange,
                placeholder = "Optional", error = state.phoneError, keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done,
            )
        }
        LogItText(
            "Your email comes from ${state.coachFirstName}'s invite and can't be changed here.",
            LogItTheme.typography.caption,
            colors.textTertiary,
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HealthDataConsentCheckbox(
                checked = state.healthDataConsent,
                onCheckedChange = viewModel::onHealthDataConsentChange,
                data = InviteMessages.CLIENT_HEALTH_DATA,
                isError = state.healthDataConsentError != null,
                required = true,
            )
            state.healthDataConsentError?.let { FieldMessage(it, isError = true) }
        }
    }

    if (pickingDate) {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        PlatformDatePicker(
            initial = state.dateOfBirth ?: LocalDate(today.year - 25, today.month, 1),
            maxDate = today,
            onPicked = {
                pickingDate = false
                viewModel.onDateOfBirthChange(it)
            },
            onDismiss = { pickingDate = false },
        )
    }
}
