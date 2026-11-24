package com.logit.app.auth.login

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.auth.CurrentUser
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.InfoNote
import com.logit.app.designsystem.components.LabeledDivider
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTextField
import com.logit.app.designsystem.components.NavigationRow
import com.logit.app.designsystem.components.PasswordField
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_clipboard_22
import com.logit.app.resources.ic_dumbbell_28
import com.logit.app.resources.ic_mail_18

/**
 * Login, Figma 180:11781 (US2; entry to US1 and US3). Invalid credentials, lockout and network
 * errors are shown below the password field, derived per research R12.
 */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoggedIn: (CurrentUser) -> Unit,
    onCreateCoachAccount: () -> Unit,
    onForgotPassword: (email: String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.loggedIn) { state.loggedIn?.let(onLoggedIn) }

    LogItScreen {
        BrandHero()
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LogItTextField(
                label = "Email",
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                leadingIcon = Res.drawable.ic_mail_18,
                keyboardType = KeyboardType.Email,
                contentType = ContentType.Username + ContentType.EmailAddress,
            )
            PasswordField(
                label = "Password",
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                imeAction = ImeAction.Go,
                onImeAction = viewModel::submit,
            )
            state.error?.let { FieldMessage(it, isError = true) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.End) {
                LogItText(
                    "Forgot password?",
                    LogItTheme.typography.bodyStrong,
                    LogItTheme.colors.accentPrimary,
                    Modifier.clickable(role = Role.Button) { onForgotPassword(state.email) },
                )
            }
        }
        LogItButton(
            text = if (state.networkError) "Try again" else "Log in",
            onClick = viewModel::submit,
            loading = state.submitting,
        )
        LabeledDivider("New here?")
        LogItCard {
            NavigationRow(
                title = "I'm a coach",
                subtitle = "Create an account, plan blocks and invite clients",
                icon = Res.drawable.ic_clipboard_22,
                iconTint = LogItTheme.colors.accentPrimary,
                iconBackground = LogItTheme.colors.accentPrimarySoft,
                onClick = onCreateCoachAccount,
            )
        }
        InfoNote("Training with a coach? Open the invite link from your coach's email to set up your account.")
    }
}

/**
 * Dark hero with the LogIt wordmark (Figma 180:11783). The two glows are blurred circles in Figma
 * (radius 110, Gaussian blur 35, 55 % opacity); they are drawn as radial gradients with the same
 * geometry so they render identically on every Android version.
 */
@Composable
private fun BrandHero() {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(32.dp)
    Box(Modifier.fillMaxWidth().clip(shape).background(colors.bgHero)) {
        Canvas(Modifier.matchParentSize()) {
            fun glow(color: Color, center: Offset) {
                val radius = 180.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to color.copy(alpha = 0.55f),
                        0.22f to color.copy(alpha = 0.54f),
                        0.61f to color.copy(alpha = 0.27f),
                        1f to color.copy(alpha = 0f),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
            }
            // Figma positions on a 361 dp wide hero: secondary glow 61 dp from the right edge.
            glow(colors.accentSecondary, Offset(size.width - 61.dp.toPx(), 20.dp.toPx()))
            glow(colors.accentPrimary, Offset(30.dp.toPx(), 190.dp.toPx()))
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(Res.drawable.ic_dumbbell_28, colors.textOnSecondary, colors.accentSecondary, 56.dp, 28.dp, 18.dp)
                BasicText(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = colors.textOnHero)) { append("Log") }
                        withStyle(SpanStyle(color = colors.accentSecondary)) { append("It") }
                    },
                    style = LogItTheme.typography.brand,
                )
            }
            LogItText("Welcome back", LogItTheme.typography.displayL, colors.textOnHero)
            LogItText("Log in to train or to coach your clients.", LogItTheme.typography.body, colors.textOnHeroMuted)
        }
    }
}
