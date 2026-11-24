package com.logit.app.invite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.theme.LogItEffects.floatShadow
import com.logit.app.designsystem.theme.LogItTheme

/** First screen of an opened invite link: shows the screen that matches the link state (FR-017). */
@Composable
fun InviteEntryScreen(
    viewModel: ActivationViewModel,
    onAccept: () -> Unit,
    onLogIn: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when {
        state.verifying -> Box(Modifier.fillMaxSize().background(LogItTheme.colors.bgCanvas))
        state.verifyFailed -> InviteCheckFailedScreen(onRetry = viewModel::verify)
        state.link == LinkState.VALID -> AcceptInviteScreen(state.coachFirstName, onAccept, onOpenTerms, onOpenPrivacy)
        state.link == LinkState.EXPIRED && state.newInviteRequested -> NewInviteRequestedScreen(state.coachFirstName)
        state.link == LinkState.EXPIRED -> InviteExpiredScreen(
            state.coachFirstName,
            requesting = state.requestingNew,
            networkError = state.networkError,
            generalError = state.generalError,
            onRequest = viewModel::requestNewInvite,
        )
        else -> InviteLinkStateScreen(state.link.orEmpty(), onLogIn)
    }
}

/**
 * "Log out to accept this invite?" (research R10), a dialog in the style of the Figma confirmation
 * dialogs: surface card with `Redesign/Float`, title, text and two buttons.
 */
@Composable
fun LogoutForInviteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().floatShadow(shape).clip(shape).background(colors.bgSurface).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LogItText("Log out to accept this invite?", LogItTheme.typography.title2, colors.textPrimary, Modifier.fillMaxWidth(), TextAlign.Center)
            LogItText(
                "You're logged in to another account on this device. Log out to continue with the invite.",
                LogItTheme.typography.body,
                colors.textSecondary,
                Modifier.fillMaxWidth(),
                TextAlign.Center,
            )
            LogItButton("Log out and continue", onConfirm, Modifier.padding(top = 4.dp), style = ButtonStyle.Destructive)
            LogItButton("Cancel", onDismiss, style = ButtonStyle.Secondary)
        }
    }
}
